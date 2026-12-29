package net.momsplate.kmpphonenumber

import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat as GoogleFormat
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType as GoogleType
import kotlin.test.Test

/** Types the same characters into this library's as-you-type formatter and Google's, keystroke by keystroke. */
class AsYouTypeDifferentialTest {
    private val google = GoogleUtil.getInstance()
    private val util = PhoneNumberUtil.default

    @Test
    fun everyKeystrokeMatchesUpstream() {
        val differences = Differences()
        for (region in google.supportedRegions.sorted()) {
            val inputs = mutableSetOf<String>()
            for (type in GoogleType.values()) {
                val example = google.getExampleNumberForType(region, type) ?: continue
                val national = google.format(example, GoogleFormat.NATIONAL)
                inputs += national
                inputs += national.filter(Char::isDigit)
                inputs += google.format(example, GoogleFormat.INTERNATIONAL)
                inputs += google.format(example, GoogleFormat.E164)
                inputs += google.formatOutOfCountryCallingNumber(example, "US")
                inputs += national.filter(Char::isDigit) + "9999999"
                inputs += national.take(4) + "a" + national.drop(4)
            }
            for (typingRegion in setOf(region, "US", "ZZ")) {
                val expectedFormatter = google.getAsYouTypeFormatter(typingRegion)
                val formatter = util.getAsYouTypeFormatter(typingRegion)
                for (input in inputs) {
                    expectedFormatter.clear()
                    formatter.clear()
                    for ((index, c) in input.withIndex()) {
                        // Remember the position of every third character to exercise caret tracking.
                        val remember = index % 3 == 2
                        val expected = if (remember) expectedFormatter.inputDigitAndRememberPosition(c) else expectedFormatter.inputDigit(c)
                        val actual = if (remember) formatter.inputDigitAndRememberPosition(c) else formatter.inputDigit(c)
                        differences.check({ "'$input' typed in $typingRegion, after ${index + 1} characters" }, expected, actual)
                        differences.check(
                            { "'$input' typed in $typingRegion, remembered position after ${index + 1} characters" },
                            expectedFormatter.rememberedPosition, formatter.rememberedPosition,
                        )
                    }
                }
            }
        }
        differences.assertNone()
    }
}

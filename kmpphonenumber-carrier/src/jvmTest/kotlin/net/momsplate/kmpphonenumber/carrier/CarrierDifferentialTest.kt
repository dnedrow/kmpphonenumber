package net.momsplate.kmpphonenumber.carrier

import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
import com.google.i18n.phonenumbers.Phonenumber
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/** Compares carrier lookup with Google's Java carrier mapper on the real data of the pinned release. */
class CarrierDifferentialTest {
    private val googleUtil = com.google.i18n.phonenumbers.PhoneNumberUtil.getInstance()
    private val google = com.google.i18n.phonenumbers.PhoneNumberToCarrierMapper.getInstance()
    private val mapper = PhoneNumberToCarrierMapper.default

    private val languages = listOf("en", "ru", "zh", "zh-TW", "ko", "ar", "fa", "uk", "de")

    @Test
    fun carrierNamesMatchUpstream() {
        val random = Random(13)
        val mismatches = mutableListOf<String>()
        var named = 0
        for (region in googleUtil.supportedRegions.sorted()) {
            for (type in listOf(PhoneNumberType.MOBILE, PhoneNumberType.PAGER, PhoneNumberType.FIXED_LINE)) {
                val example = googleUtil.getExampleNumberForType(region, type) ?: continue
                val national = example.nationalNumber.toString()
                val candidates = mutableListOf(example.nationalNumber)
                repeat(15) {
                    val keep = random.nextInt(1, national.length)
                    candidates += (national.substring(0, keep) + String(CharArray(national.length - keep) { '0' + random.nextInt(10) })).toLong()
                }
                for (nationalNumber in candidates) {
                    val expectedNumber = Phonenumber.PhoneNumber().mergeFrom(example).setNationalNumber(nationalNumber)
                    val number = PhoneNumber(
                        example.countryCode, nationalNumber,
                        italianLeadingZero = example.isItalianLeadingZero, numberOfLeadingZeros = example.numberOfLeadingZeros,
                    )
                    for (language in languages) {
                        val locale = Locale.forLanguageTag(language)
                        val tag = LanguageTag.parse(language)
                        val cases = listOf(
                            Triple("getNameForNumber", google.getNameForNumber(expectedNumber, locale), mapper.getNameForNumber(number, tag)),
                            Triple("getNameForValidNumber", google.getNameForValidNumber(expectedNumber, locale), mapper.getNameForValidNumber(number, tag)),
                            Triple("getSafeDisplayName", google.getSafeDisplayName(expectedNumber, locale), mapper.getSafeDisplayName(number, tag)),
                        )
                        for ((what, expected, actual) in cases) {
                            if (expected.isNotEmpty()) named++
                            if (expected != actual && mismatches.size < 40) {
                                mismatches += "$what(+${number.countryCode} $nationalNumber, $language): upstream <$expected> but was <$actual>"
                            }
                        }
                    }
                }
            }
        }
        if (mismatches.isNotEmpty()) fail("Differences from upstream:\n" + mismatches.joinToString("\n"))
        assertTrue(named > 10_000, "Expected many carrier names to be compared but only saw $named")
    }
}

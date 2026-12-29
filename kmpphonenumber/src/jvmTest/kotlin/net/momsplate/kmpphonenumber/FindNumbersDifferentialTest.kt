package net.momsplate.kmpphonenumber

import com.google.i18n.phonenumbers.PhoneNumberUtil.Leniency as GoogleLeniency
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat as GoogleFormat
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType as GoogleType
import kotlin.test.Test

/** Searches the same text with this library and Google's, at every leniency. */
class FindNumbersDifferentialTest {
    private val google = GoogleUtil.getInstance()
    private val util = PhoneNumberUtil.default

    private val distractions = listOf(
        "on 2012-01-02 08:00", "at 31/8/2011", "ref 1234-5678 (90", "\u00A31234567890", "abc8005001234", "x 1.800.555.0199 x",
        "from 03/04/05 to 211-227 (2003)", "version 4.12.345.6789",
    )

    private fun texts(region: String): List<String> {
        val texts = mutableListOf<String>()
        val examples = listOf(GoogleType.FIXED_LINE, GoogleType.MOBILE, GoogleType.TOLL_FREE)
            .mapNotNull { google.getExampleNumberForType(region, it) }
        for ((index, example) in examples.withIndex()) {
            val national = google.format(example, GoogleFormat.NATIONAL)
            val international = google.format(example, GoogleFormat.INTERNATIONAL)
            val distraction = distractions[(region.hashCode() and 0x7fffffff + index) % distractions.size]
            texts += "Call $national or $international, $distraction."
            texts += "Tel:${google.format(example, GoogleFormat.E164)} ($national) ext. 12"
            texts += "$distraction $national${national.takeLast(2)} / ${national.filter(Char::isDigit)}"
            texts += national.replace(' ', '.') + " \u3001" + international.replace(' ', '-') + "\uFF0C" + national.replace(" ", "")
            texts += "\u96FB\u8A71$international\u756A\u53F7 a$national $national-b"
        }
        return texts
    }

    @Test
    fun matchesFoundInTextMatchUpstream() {
        val differences = Differences()
        for (region in google.supportedRegions.sorted()) {
            for (text in texts(region)) {
                for (defaultRegion in listOf(region, "US")) {
                    for (leniency in GoogleLeniency.values()) {
                        val expected = google.findNumbers(text, defaultRegion, leniency, Long.MAX_VALUE)
                            .map { Triple(it.start(), it.rawString(), it.number().toKotlin()) }
                        val actual = util.findNumbers(text, defaultRegion, Leniency.valueOf(leniency.name))
                            .map { Triple(it.start, it.rawString, it.number) }.toList()
                        differences.check({ "findNumbers('$text', $defaultRegion, $leniency)" }, expected, actual)
                    }
                    val expectedLimited = google.findNumbers(text, defaultRegion, GoogleLeniency.VALID, 1).map { it.rawString() }
                    val actualLimited = util.findNumbers(text, defaultRegion, Leniency.VALID, 1).map { it.rawString }.toList()
                    differences.check({ "findNumbers('$text', $defaultRegion, maxTries = 1)" }, expectedLimited, actualLimited)
                }
            }
        }
        differences.assertNone()
    }
}

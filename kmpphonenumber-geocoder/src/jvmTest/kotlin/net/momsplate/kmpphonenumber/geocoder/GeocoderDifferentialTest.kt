package net.momsplate.kmpphonenumber.geocoder

import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
import com.google.i18n.phonenumbers.Phonenumber
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Compares geocoding with Google's Java geocoder on the real data of the pinned release.
 *
 * Place descriptions must be identical. Country names are the exception: Google's come from the
 * running JVM's locale data and this library's from a pinned CLDR release, so for those the test
 * only requires that both sides fell back to a country name.
 */
class GeocoderDifferentialTest {
    private val googleUtil = com.google.i18n.phonenumbers.PhoneNumberUtil.getInstance()
    private val google = com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder.getInstance()
    private val geocoder = PhoneNumberOfflineGeocoder.default

    private val languages = listOf("en", "de", "fr", "es", "it", "ru", "ar", "zh", "zh-TW", "ja", "ko", "pt-BR", "sv", "xx")

    private fun numbers(): List<Phonenumber.PhoneNumber> {
        val random = Random(11)
        val result = mutableListOf<Phonenumber.PhoneNumber>()
        for (region in googleUtil.supportedRegions.sorted()) {
            for (type in listOf(PhoneNumberType.FIXED_LINE, PhoneNumberType.MOBILE, PhoneNumberType.TOLL_FREE)) {
                val example = googleUtil.getExampleNumberForType(region, type) ?: continue
                result += example
                // Vary the trailing digits to reach other prefixes of the same numbering plan.
                val national = example.nationalNumber.toString()
                repeat(12) {
                    val keep = random.nextInt(1, national.length)
                    val varied = national.substring(0, keep) + String(CharArray(national.length - keep) { '0' + random.nextInt(10) })
                    result += Phonenumber.PhoneNumber().mergeFrom(example).setNationalNumber(varied.toLong())
                }
            }
        }
        return result
    }

    @Test
    fun descriptionsMatchUpstream() {
        val mismatches = mutableListOf<String>()
        var comparisons = 0
        var places = 0
        for (expectedNumber in numbers()) {
            val number = PhoneNumber(
                expectedNumber.countryCode, expectedNumber.nationalNumber,
                italianLeadingZero = expectedNumber.isItalianLeadingZero, numberOfLeadingZeros = expectedNumber.numberOfLeadingZeros,
            )
            val region = googleUtil.getRegionCodeForNumber(expectedNumber)
            for (language in languages) {
                val locale = Locale.forLanguageTag(language)
                val tag = LanguageTag.parse(language)
                val cases = listOf(
                    Triple("getDescriptionForNumber", google.getDescriptionForNumber(expectedNumber, locale), geocoder.getDescriptionForNumber(number, tag)),
                    Triple(
                        "getDescriptionForNumber(US)",
                        google.getDescriptionForNumber(expectedNumber, locale, "US"), geocoder.getDescriptionForNumber(number, tag, "US"),
                    ),
                    Triple(
                        "getDescriptionForValidNumber",
                        google.getDescriptionForValidNumber(expectedNumber, locale), geocoder.getDescriptionForValidNumber(number, tag),
                    ),
                )
                for ((what, expected, actual) in cases) {
                    comparisons++
                    val upstreamCountryName = region?.let { Locale("", it).getDisplayCountry(locale) }
                    val isCountryName = expected.isNotEmpty() && expected == upstreamCountryName
                    if (expected.isNotEmpty() && !isCountryName) places++
                    val ok = actual == expected || (isCountryName && actual == CountryNames.nameOf(region!!, tag))
                    if (!ok && mismatches.size < 40) {
                        mismatches += "$what(+${number.countryCode} ${number.nationalNumber}, $language): upstream <$expected> but was <$actual>"
                    }
                }
            }
        }
        if (mismatches.isNotEmpty()) fail("Differences from upstream in $comparisons comparisons:\n" + mismatches.joinToString("\n"))
        assertTrue(places > 10_000, "Expected many place descriptions to be compared but only saw $places")
    }

    @Test
    fun englishCountryNamesAgreeWithTheJvmForWellKnownRegions() {
        // A sanity check that the bundled CLDR names are the names users expect, not a parity requirement.
        val english = LanguageTag.ENGLISH
        assertEquals("United States", CountryNames.nameOf("US", english))
        assertEquals("Switzerland", CountryNames.nameOf("CH", english))
        assertEquals("Schweiz", CountryNames.nameOf("CH", LanguageTag.parse("de")))
        assertEquals("Suisse", CountryNames.nameOf("CH", LanguageTag.parse("fr")))
        assertEquals("Switzerland", CountryNames.nameOf("CH", LanguageTag.parse("xx")))
        assertEquals("QQ", CountryNames.nameOf("QQ", english))
    }
}

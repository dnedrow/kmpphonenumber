package net.momsplate.kmpphonenumber.timezones

import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
import com.google.i18n.phonenumbers.Phonenumber
import net.momsplate.kmpphonenumber.PhoneNumber
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/** Compares time zone lookup with Google's Java mapper on the real data of the pinned release. */
class TimeZonesDifferentialTest {
    private val googleUtil = com.google.i18n.phonenumbers.PhoneNumberUtil.getInstance()
    private val google = com.google.i18n.phonenumbers.PhoneNumberToTimeZonesMapper.getInstance()
    private val mapper = PhoneNumberToTimeZonesMapper.default

    /** Upstream reports an unknown time zone as a one-element list holding this identifier. */
    private fun TimeZones.asUpstreamList(): List<String> = when (this) {
        is TimeZones.Known -> ids
        TimeZones.Unknown -> listOf(com.google.i18n.phonenumbers.PhoneNumberToTimeZonesMapper.getUnknownTimeZone())
    }

    @Test
    fun timeZonesMatchUpstream() {
        val random = Random(17)
        val mismatches = mutableListOf<String>()
        var known = 0
        for (region in googleUtil.supportedRegions.sorted()) {
            for (type in listOf(PhoneNumberType.FIXED_LINE, PhoneNumberType.MOBILE, PhoneNumberType.TOLL_FREE)) {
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
                    val cases = listOf(
                        Triple("getTimeZonesForNumber", google.getTimeZonesForNumber(expectedNumber), mapper.getTimeZonesForNumber(number)),
                        Triple(
                            "getTimeZonesForGeographicalNumber",
                            google.getTimeZonesForGeographicalNumber(expectedNumber), mapper.getTimeZonesForGeographicalNumber(number),
                        ),
                    )
                    for ((what, expected, actual) in cases) {
                        if (actual is TimeZones.Known) known++
                        if (expected.toList() != actual.asUpstreamList() && mismatches.size < 40) {
                            mismatches += "$what(+${number.countryCode} $nationalNumber): upstream <$expected> but was <$actual>"
                        }
                    }
                }
            }
        }
        if (mismatches.isNotEmpty()) fail("Differences from upstream:\n" + mismatches.joinToString("\n"))
        assertTrue(known > 10_000, "Expected many known time zones to be compared but only saw $known")
    }
}

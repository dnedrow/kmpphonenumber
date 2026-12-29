package net.momsplate.kmpphonenumber

import kotlin.test.Test

/** Compares short number information with Google's Java library on the real metadata. */
class ShortNumberDifferentialTest {
    private val google = com.google.i18n.phonenumbers.ShortNumberInfo.getInstance()
    private val googleUtil = GoogleUtil.getInstance()
    private val info = ShortNumberInfo.default

    private val commonShortNumbers = listOf(
        "000", "100", "101", "110", "112", "113", "115", "116000", "118", "119", "15", "17", "18", "190", "1901", "311", "411",
        "611", "800", "911", "9111", "999", "1234", "12345", "123456", "5", "0", "112112",
    )

    @Test
    fun shortNumberInformationMatchesUpstream() {
        val differences = Differences()
        for (region in googleUtil.supportedRegions.sorted() + "ZZ") {
            val countryCode = googleUtil.getCountryCodeForRegion(region)
            val candidates = commonShortNumbers.toMutableSet()
            info.getExampleShortNumber(region)?.let(candidates::add)
            for (cost in ShortNumberCost.entries) info.getExampleShortNumberForCost(region, cost)?.let(candidates::add)
            for (text in candidates) {
                fun check(what: String, e: Any?, a: Any?) = differences.check({ "$what of '$text' in $region" }, e, a)
                check("connectsToEmergencyNumber", google.connectsToEmergencyNumber(text, region), info.connectsToEmergencyNumber(text, region))
                check("isEmergencyNumber", google.isEmergencyNumber(text, region), info.isEmergencyNumber(text, region))
                check("isEmergencyNumber with plus", google.isEmergencyNumber("+$text", region), info.isEmergencyNumber("+$text", region))
                val leadingZeros = text.length - text.trimStart('0').length
                val expected = GoogleNumber().setCountryCode(countryCode).setNationalNumber(text.toLong())
                if (leadingZeros > 0 && text.any { it != '0' }) expected.setItalianLeadingZero(true).setNumberOfLeadingZeros(leadingZeros)
                val number = expected.toKotlin()
                check("isPossibleShortNumber", google.isPossibleShortNumber(expected), info.isPossibleShortNumber(number))
                check("isValidShortNumber", google.isValidShortNumber(expected), info.isValidShortNumber(number))
                check("getExpectedCost", google.getExpectedCost(expected).name, info.getExpectedCost(number).name)
                check("isCarrierSpecific", google.isCarrierSpecific(expected), info.isCarrierSpecific(number))
                for (dialingFrom in listOf(region, "US", "FR")) {
                    check(
                        "isPossibleShortNumberForRegion($dialingFrom)",
                        google.isPossibleShortNumberForRegion(expected, dialingFrom), info.isPossibleShortNumberForRegion(number, dialingFrom),
                    )
                    check(
                        "isValidShortNumberForRegion($dialingFrom)",
                        google.isValidShortNumberForRegion(expected, dialingFrom), info.isValidShortNumberForRegion(number, dialingFrom),
                    )
                    check(
                        "getExpectedCostForRegion($dialingFrom)",
                        google.getExpectedCostForRegion(expected, dialingFrom).name, info.getExpectedCostForRegion(number, dialingFrom).name,
                    )
                    check(
                        "isCarrierSpecificForRegion($dialingFrom)",
                        google.isCarrierSpecificForRegion(expected, dialingFrom), info.isCarrierSpecificForRegion(number, dialingFrom),
                    )
                    check(
                        "isSmsServiceForRegion($dialingFrom)",
                        google.isSmsServiceForRegion(expected, dialingFrom), info.isSmsServiceForRegion(number, dialingFrom),
                    )
                }
            }
        }
        differences.assertNone()
    }
}

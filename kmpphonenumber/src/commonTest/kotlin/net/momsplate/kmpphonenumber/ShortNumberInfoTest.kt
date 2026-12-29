/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShortNumberInfoTest {
    // As upstream: real short number metadata, numbers parsed with the test phone metadata.
    private val shortInfo = ShortNumberInfo.default
    private val phoneUtil = PhoneNumberUtil(testMetadataSource)

    @Test
    fun testIsPossibleShortNumber() {
        val possibleNumber = PhoneNumber(33, 123456L)
        assertTrue(shortInfo.isPossibleShortNumber(possibleNumber))
        assertTrue(shortInfo.isPossibleShortNumberForRegion(parse("123456", "FR"), "FR"))

        val impossibleNumber = PhoneNumber(33, 9L)
        assertFalse(shortInfo.isPossibleShortNumber(impossibleNumber))

        // Note that GB and GG share the country calling code 44, and that this number is possible but
        // not valid.
        assertTrue(shortInfo.isPossibleShortNumber(PhoneNumber(44, 11001L)))
    }

    @Test
    fun testIsValidShortNumber() {
        assertTrue(shortInfo.isValidShortNumber(PhoneNumber(33, 1010L)))
        assertTrue(shortInfo.isValidShortNumberForRegion(parse("1010", "FR"), "FR"))
        assertFalse(shortInfo.isValidShortNumber(PhoneNumber(33, 123456L)))
        assertFalse(shortInfo.isValidShortNumberForRegion(parse("123456", "FR"), "FR"))

        // Note that GB and GG share the country calling code 44.
        assertTrue(shortInfo.isValidShortNumber(PhoneNumber(44, 18001L)))
    }

    @Test
    fun testIsCarrierSpecific() {
        val carrierSpecificNumber = PhoneNumber(1, 33669L)
        assertTrue(shortInfo.isCarrierSpecific(carrierSpecificNumber))
        assertTrue(shortInfo.isCarrierSpecificForRegion(parse("33669", "US"), "US"))

        val notCarrierSpecificNumber = PhoneNumber(1, 911L)
        assertFalse(shortInfo.isCarrierSpecific(notCarrierSpecificNumber))
        assertFalse(shortInfo.isCarrierSpecificForRegion(parse("911", "US"), "US"))

        val carrierSpecificNumberForSomeRegion = PhoneNumber(1, 211L)
        assertTrue(shortInfo.isCarrierSpecific(carrierSpecificNumberForSomeRegion))
        assertTrue(shortInfo.isCarrierSpecificForRegion(carrierSpecificNumberForSomeRegion, "US"))
        assertFalse(shortInfo.isCarrierSpecificForRegion(carrierSpecificNumberForSomeRegion, "BB"))
    }

    @Test
    fun testIsSmsService() {
        val smsServiceNumberForSomeRegion = PhoneNumber(1, 21234L)
        assertTrue(shortInfo.isSmsServiceForRegion(smsServiceNumberForSomeRegion, "US"))
        assertFalse(shortInfo.isSmsServiceForRegion(smsServiceNumberForSomeRegion, "BB"))
    }

    @Test
    fun testGetExpectedCost() {
        val premiumRateExample = assertNotNull(shortInfo.getExampleShortNumberForCost("FR", ShortNumberCost.PREMIUM_RATE))
        assertEquals(ShortNumberCost.PREMIUM_RATE, shortInfo.getExpectedCostForRegion(parse(premiumRateExample, "FR"), "FR"))
        val premiumRateNumber = PhoneNumber(33, premiumRateExample.toInt().toLong())
        assertEquals(ShortNumberCost.PREMIUM_RATE, shortInfo.getExpectedCost(premiumRateNumber))

        val standardRateExample = assertNotNull(shortInfo.getExampleShortNumberForCost("FR", ShortNumberCost.STANDARD_RATE))
        assertEquals(ShortNumberCost.STANDARD_RATE, shortInfo.getExpectedCostForRegion(parse(standardRateExample, "FR"), "FR"))
        val standardRateNumber = PhoneNumber(33, standardRateExample.toInt().toLong())
        assertEquals(ShortNumberCost.STANDARD_RATE, shortInfo.getExpectedCost(standardRateNumber))

        val tollFreeExample = assertNotNull(shortInfo.getExampleShortNumberForCost("FR", ShortNumberCost.TOLL_FREE))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse(tollFreeExample, "FR"), "FR"))
        val tollFreeNumber = PhoneNumber(33, tollFreeExample.toInt().toLong())
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCost(tollFreeNumber))

        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse("12345", "FR"), "FR"))
        var unknownCostNumber = PhoneNumber(33, 12345L)
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCost(unknownCostNumber))

        // Test that an invalid number may nevertheless have a cost other than UNKNOWN_COST.
        assertFalse(shortInfo.isValidShortNumberForRegion(parse("116123", "FR"), "FR"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse("116123", "FR"), "FR"))
        val invalidNumber = PhoneNumber(33, 116123L)
        assertFalse(shortInfo.isValidShortNumber(invalidNumber))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCost(invalidNumber))

        // Test a nonexistent country code.
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse("911", "US"), "ZZ"))
        unknownCostNumber = PhoneNumber(123, 911L)
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCost(unknownCostNumber))
    }

    @Test
    fun testGetExpectedCostForSharedCountryCallingCode() {
        // Test some numbers which have different costs in countries sharing the same country calling
        // code. In Australia, 1234 is premium-rate, 1194 is standard-rate, and 733 is toll-free. These
        // are not known to be valid numbers in the Christmas Islands.
        val ambiguousPremiumRateString = "1234"
        val ambiguousPremiumRateNumber = PhoneNumber(61, 1234L)
        val ambiguousStandardRateString = "1194"
        val ambiguousStandardRateNumber = PhoneNumber(61, 1194L)
        val ambiguousTollFreeString = "733"
        val ambiguousTollFreeNumber = PhoneNumber(61, 733L)

        assertTrue(shortInfo.isValidShortNumber(ambiguousPremiumRateNumber))
        assertTrue(shortInfo.isValidShortNumber(ambiguousStandardRateNumber))
        assertTrue(shortInfo.isValidShortNumber(ambiguousTollFreeNumber))

        assertTrue(shortInfo.isValidShortNumberForRegion(parse(ambiguousPremiumRateString, "AU"), "AU"))
        assertEquals(ShortNumberCost.PREMIUM_RATE, shortInfo.getExpectedCostForRegion(parse(ambiguousPremiumRateString, "AU"), "AU"))
        assertFalse(shortInfo.isValidShortNumberForRegion(parse(ambiguousPremiumRateString, "CX"), "CX"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse(ambiguousPremiumRateString, "CX"), "CX"))
        // PREMIUM_RATE takes precedence over UNKNOWN_COST.
        assertEquals(ShortNumberCost.PREMIUM_RATE, shortInfo.getExpectedCost(ambiguousPremiumRateNumber))

        assertTrue(shortInfo.isValidShortNumberForRegion(parse(ambiguousStandardRateString, "AU"), "AU"))
        assertEquals(ShortNumberCost.STANDARD_RATE, shortInfo.getExpectedCostForRegion(parse(ambiguousStandardRateString, "AU"), "AU"))
        assertFalse(shortInfo.isValidShortNumberForRegion(parse(ambiguousStandardRateString, "CX"), "CX"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse(ambiguousStandardRateString, "CX"), "CX"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCost(ambiguousStandardRateNumber))

        assertTrue(shortInfo.isValidShortNumberForRegion(parse(ambiguousTollFreeString, "AU"), "AU"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse(ambiguousTollFreeString, "AU"), "AU"))
        assertFalse(shortInfo.isValidShortNumberForRegion(parse(ambiguousTollFreeString, "CX"), "CX"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse(ambiguousTollFreeString, "CX"), "CX"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCost(ambiguousTollFreeNumber))
    }

    @Test
    fun testExampleShortNumberPresence() {
        assertFalse(shortInfo.getExampleShortNumber("AD").isNullOrEmpty())
        assertFalse(shortInfo.getExampleShortNumber("FR").isNullOrEmpty())
        assertNull(shortInfo.getExampleShortNumber("001"))
        assertNull(shortInfo.getExampleShortNumber(null))
    }

    @Test
    fun testConnectsToEmergencyNumber_US() {
        assertTrue(shortInfo.connectsToEmergencyNumber("911", "US"))
        assertTrue(shortInfo.connectsToEmergencyNumber("112", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("999", "US"))
    }

    @Test
    fun testConnectsToEmergencyNumberLongNumber_US() {
        assertTrue(shortInfo.connectsToEmergencyNumber("9116666666", "US"))
        assertTrue(shortInfo.connectsToEmergencyNumber("1126666666", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("9996666666", "US"))
    }

    @Test
    fun testConnectsToEmergencyNumberWithFormatting_US() {
        assertTrue(shortInfo.connectsToEmergencyNumber("9-1-1", "US"))
        assertTrue(shortInfo.connectsToEmergencyNumber("1-1-2", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("9-9-9", "US"))
    }

    @Test
    fun testConnectsToEmergencyNumberWithPlusSign_US() {
        assertFalse(shortInfo.connectsToEmergencyNumber("+911", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("\uFF0B911", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber(" +911", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("+112", "US"))
        assertFalse(shortInfo.connectsToEmergencyNumber("+999", "US"))
    }

    @Test
    fun testConnectsToEmergencyNumber_BR() {
        assertTrue(shortInfo.connectsToEmergencyNumber("911", "BR"))
        assertTrue(shortInfo.connectsToEmergencyNumber("190", "BR"))
        assertFalse(shortInfo.connectsToEmergencyNumber("999", "BR"))
    }

    @Test
    fun testConnectsToEmergencyNumberLongNumber_BR() {
        // Brazilian emergency numbers don't work when additional digits are appended.
        assertFalse(shortInfo.connectsToEmergencyNumber("9111", "BR"))
        assertFalse(shortInfo.connectsToEmergencyNumber("1900", "BR"))
        assertFalse(shortInfo.connectsToEmergencyNumber("9996", "BR"))
    }

    @Test
    fun testConnectsToEmergencyNumber_CL() {
        assertTrue(shortInfo.connectsToEmergencyNumber("131", "CL"))
        assertTrue(shortInfo.connectsToEmergencyNumber("133", "CL"))
    }

    @Test
    fun testConnectsToEmergencyNumberLongNumber_CL() {
        // Chilean emergency numbers don't work when additional digits are appended.
        assertFalse(shortInfo.connectsToEmergencyNumber("1313", "CL"))
        assertFalse(shortInfo.connectsToEmergencyNumber("1330", "CL"))
    }

    @Test
    fun testConnectsToEmergencyNumber_AO() {
        // Angola doesn't have any metadata for emergency numbers in the test metadata.
        assertFalse(shortInfo.connectsToEmergencyNumber("911", "AO"))
        assertFalse(shortInfo.connectsToEmergencyNumber("222123456", "AO"))
        assertFalse(shortInfo.connectsToEmergencyNumber("923123456", "AO"))
    }

    @Test
    fun testConnectsToEmergencyNumber_ZW() {
        // Zimbabwe doesn't have any metadata in the test metadata.
        assertFalse(shortInfo.connectsToEmergencyNumber("911", "ZW"))
        assertFalse(shortInfo.connectsToEmergencyNumber("01312345", "ZW"))
        assertFalse(shortInfo.connectsToEmergencyNumber("0711234567", "ZW"))
    }

    @Test
    fun testIsEmergencyNumber_US() {
        assertTrue(shortInfo.isEmergencyNumber("911", "US"))
        assertTrue(shortInfo.isEmergencyNumber("112", "US"))
        assertFalse(shortInfo.isEmergencyNumber("999", "US"))
    }

    @Test
    fun testIsEmergencyNumberLongNumber_US() {
        assertFalse(shortInfo.isEmergencyNumber("9116666666", "US"))
        assertFalse(shortInfo.isEmergencyNumber("1126666666", "US"))
        assertFalse(shortInfo.isEmergencyNumber("9996666666", "US"))
    }

    @Test
    fun testIsEmergencyNumberWithFormatting_US() {
        assertTrue(shortInfo.isEmergencyNumber("9-1-1", "US"))
        assertTrue(shortInfo.isEmergencyNumber("*911", "US"))
        assertTrue(shortInfo.isEmergencyNumber("1-1-2", "US"))
        assertTrue(shortInfo.isEmergencyNumber("*112", "US"))
        assertFalse(shortInfo.isEmergencyNumber("9-9-9", "US"))
        assertFalse(shortInfo.isEmergencyNumber("*999", "US"))
    }

    @Test
    fun testIsEmergencyNumberWithPlusSign_US() {
        assertFalse(shortInfo.isEmergencyNumber("+911", "US"))
        assertFalse(shortInfo.isEmergencyNumber("\uFF0B911", "US"))
        assertFalse(shortInfo.isEmergencyNumber(" +911", "US"))
        assertFalse(shortInfo.isEmergencyNumber("+112", "US"))
        assertFalse(shortInfo.isEmergencyNumber("+999", "US"))
    }

    @Test
    fun testIsEmergencyNumber_BR() {
        assertTrue(shortInfo.isEmergencyNumber("911", "BR"))
        assertTrue(shortInfo.isEmergencyNumber("190", "BR"))
        assertFalse(shortInfo.isEmergencyNumber("999", "BR"))
    }

    @Test
    fun testIsEmergencyNumberLongNumber_BR() {
        assertFalse(shortInfo.isEmergencyNumber("9111", "BR"))
        assertFalse(shortInfo.isEmergencyNumber("1900", "BR"))
        assertFalse(shortInfo.isEmergencyNumber("9996", "BR"))
    }

    @Test
    fun testIsEmergencyNumber_AO() {
        // Angola doesn't have any metadata for emergency numbers in the test metadata.
        assertFalse(shortInfo.isEmergencyNumber("911", "AO"))
        assertFalse(shortInfo.isEmergencyNumber("222123456", "AO"))
        assertFalse(shortInfo.isEmergencyNumber("923123456", "AO"))
    }

    @Test
    fun testIsEmergencyNumber_ZW() {
        // Zimbabwe doesn't have any metadata in the test metadata.
        assertFalse(shortInfo.isEmergencyNumber("911", "ZW"))
        assertFalse(shortInfo.isEmergencyNumber("01312345", "ZW"))
        assertFalse(shortInfo.isEmergencyNumber("0711234567", "ZW"))
    }

    @Test
    fun testEmergencyNumberForSharedCountryCallingCode() {
        // Test the emergency number 112, which is valid in both Australia and the Christmas Islands.
        assertTrue(shortInfo.isEmergencyNumber("112", "AU"))
        assertTrue(shortInfo.isValidShortNumberForRegion(parse("112", "AU"), "AU"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse("112", "AU"), "AU"))
        assertTrue(shortInfo.isEmergencyNumber("112", "CX"))
        assertTrue(shortInfo.isValidShortNumberForRegion(parse("112", "CX"), "CX"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse("112", "CX"), "CX"))
        val sharedEmergencyNumber = PhoneNumber(61, 112L)
        assertTrue(shortInfo.isValidShortNumber(sharedEmergencyNumber))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCost(sharedEmergencyNumber))
    }

    @Test
    fun testOverlappingNANPANumber() {
        // 211 is an emergency number in Barbados, while it is a toll-free information line in Canada
        // and the USA.
        assertTrue(shortInfo.isEmergencyNumber("211", "BB"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse("211", "BB"), "BB"))
        assertFalse(shortInfo.isEmergencyNumber("211", "US"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse("211", "US"), "US"))
        assertFalse(shortInfo.isEmergencyNumber("211", "CA"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(parse("211", "CA"), "CA"))
    }

    @Test
    fun testCountryCallingCodeIsNotIgnored() {
        // +46 is the country calling code for Sweden (SE), and 40404 is a valid short number in the US.
        assertFalse(shortInfo.isPossibleShortNumberForRegion(parse("+4640404", "SE"), "US"))
        assertFalse(shortInfo.isValidShortNumberForRegion(parse("+4640404", "SE"), "US"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(parse("+4640404", "SE"), "US"))
    }

    @Test
    fun testOutOfRangeNumberOfLeadingZeros() {
        // The field has no bounds, so these values can come straight from the input.
        val negative = PhoneNumber(33, 1010L, italianLeadingZero = true, numberOfLeadingZeros = -1)
        assertTrue(shortInfo.isPossibleShortNumber(negative))
        assertTrue(shortInfo.isValidShortNumber(negative))

        val huge = PhoneNumber(33, 1010L, italianLeadingZero = true, numberOfLeadingZeros = Int.MAX_VALUE)
        assertFalse(shortInfo.isPossibleShortNumber(huge))
        assertFalse(shortInfo.isValidShortNumber(huge))
    }

    private fun parse(number: String, regionCode: String): PhoneNumber =
        try {
            phoneUtil.parse(number, regionCode)
        } catch (e: NumberParseException) {
            throw AssertionError("Test input data should always parse correctly: $number ($regionCode)", e)
        }
}

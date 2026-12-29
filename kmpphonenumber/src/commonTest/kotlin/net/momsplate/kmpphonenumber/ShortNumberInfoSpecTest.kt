package net.momsplate.kmpphonenumber

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** One test per scenario of the short-number-info specification, against the bundled metadata. */
class ShortNumberInfoSpecTest {
    private val shortInfo = ShortNumberInfo.default
    private val phoneUtil = PhoneNumberUtil.default

    @Test
    fun validShortNumberForARegion() {
        assertTrue(shortInfo.isValidShortNumberForRegion(phoneUtil.parse("112", "FR"), "FR"))
        assertTrue(shortInfo.isValidShortNumber(PhoneNumber(33, 112L)))
    }

    @Test
    fun regionDoesNotMatchTheNumber() {
        val number = PhoneNumber(33, 112L)
        assertFalse(shortInfo.isPossibleShortNumberForRegion(number, "US"))
        assertFalse(shortInfo.isValidShortNumberForRegion(number, "US"))
    }

    @Test
    fun tollFreeShortNumber() {
        val number = phoneUtil.parse("112", "FR")
        assertTrue(shortInfo.isEmergencyNumber("112", "FR"))
        assertTrue(shortInfo.isValidShortNumberForRegion(number, "FR"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(number, "FR"))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCost(number))
    }

    @Test
    fun invalidShortNumber() {
        val number = phoneUtil.parse("12345", "FR")
        assertFalse(shortInfo.isValidShortNumberForRegion(number, "FR"))
        assertEquals(ShortNumberCost.UNKNOWN_COST, shortInfo.getExpectedCostForRegion(number, "FR"))
    }

    @Test
    fun exactEmergencyNumber() {
        assertTrue(shortInfo.isEmergencyNumber("911", "US"))
    }

    @Test
    fun extraDigitsStillConnect() {
        assertTrue(shortInfo.connectsToEmergencyNumber("9111", "US"))
        assertFalse(shortInfo.isEmergencyNumber("9111", "US"))
    }

    @Test
    fun extraDigitsDoNotConnect() {
        assertFalse(shortInfo.connectsToEmergencyNumber("1901", "BR"))
        assertTrue(shortInfo.connectsToEmergencyNumber("190", "BR"))
    }

    @Test
    fun notCarrierSpecific() {
        val number = phoneUtil.parse("911", "US")
        assertTrue(shortInfo.isEmergencyNumber("911", "US"))
        assertFalse(shortInfo.isCarrierSpecificForRegion(number, "US"))
        assertFalse(shortInfo.isCarrierSpecific(number))
        assertFalse(shortInfo.isSmsServiceForRegion(number, "US"))
    }

    @Test
    fun exampleForARegion() {
        val example = assertNotNull(shortInfo.getExampleShortNumber("FR"))
        assertTrue(shortInfo.isValidShortNumberForRegion(phoneUtil.parse(example, "FR"), "FR"))
        val tollFree = assertNotNull(shortInfo.getExampleShortNumberForCost("FR", ShortNumberCost.TOLL_FREE))
        assertEquals(ShortNumberCost.TOLL_FREE, shortInfo.getExpectedCostForRegion(phoneUtil.parse(tollFree, "FR"), "FR"))
    }

    @Test
    fun unsupportedRegion() {
        assertFalse("ZZ" in shortInfo.supportedRegions)
        assertNull(shortInfo.getExampleShortNumber("ZZ"))
        assertNull(shortInfo.getExampleShortNumberForCost("ZZ", ShortNumberCost.TOLL_FREE))
        assertNull(shortInfo.getExampleShortNumberForCost("FR", ShortNumberCost.UNKNOWN_COST))
    }
}

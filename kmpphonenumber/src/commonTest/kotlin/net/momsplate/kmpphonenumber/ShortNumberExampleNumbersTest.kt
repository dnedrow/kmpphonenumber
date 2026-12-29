/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The short number checks of upstream's `ExampleNumbersTest`, run against the bundled metadata. */
class ShortNumberExampleNumbersTest {
    private val phoneNumberUtil = PhoneNumberUtil.default
    private val shortNumberInfo = ShortNumberInfo.default
    private val shortNumberSupportedRegions = shortNumberInfo.supportedRegions

    private fun shortNumberMetadata(regionCode: String): PhoneMetadata =
        checkNotNull(MetadataSource.default.shortNumberForRegion(regionCode))

    @Test
    fun testShortNumbersValidAndCorrectCost() {
        assertTrue(shortNumberSupportedRegions.isNotEmpty())
        val invalidStringCases = mutableListOf<String>()
        val invalidCases = mutableListOf<PhoneNumber>()
        val wrongTypeCases = mutableListOf<String>()
        for (regionCode in shortNumberSupportedRegions) {
            val exampleShortNumber = shortNumberInfo.getExampleShortNumber(regionCode).orEmpty()
            if (!shortNumberInfo.isValidShortNumberForRegion(phoneNumberUtil.parse(exampleShortNumber, regionCode), regionCode)) {
                invalidStringCases.add("region_code: $regionCode, national_number: $exampleShortNumber")
            }
            val phoneNumber = phoneNumberUtil.parse(exampleShortNumber, regionCode)
            if (!shortNumberInfo.isValidShortNumber(phoneNumber)) {
                invalidCases.add(phoneNumber)
            }

            for (cost in ShortNumberCost.entries) {
                val exampleForCost = shortNumberInfo.getExampleShortNumberForCost(regionCode, cost) ?: continue
                val numberForCost = phoneNumberUtil.parse(exampleForCost, regionCode)
                val exampleShortNumberCost = shortNumberInfo.getExpectedCostForRegion(numberForCost, regionCode)
                if (cost != exampleShortNumberCost) {
                    wrongTypeCases.add("$numberForCost: got $exampleShortNumberCost, expected: $cost")
                }
            }
        }
        assertEquals(emptyList(), invalidStringCases)
        assertEquals(emptyList(), invalidCases)
        assertEquals(emptyList(), wrongTypeCases)
    }

    @Test
    fun testEmergency() {
        val wrongTypeCases = mutableListOf<String>()
        for (regionCode in shortNumberSupportedRegions) {
            val desc = shortNumberMetadata(regionCode).emergency
            if (desc.hasExampleNumber) {
                val exampleNumber = desc.exampleNumber
                val phoneNumber = phoneNumberUtil.parse(exampleNumber, regionCode)
                if (!shortNumberInfo.isPossibleShortNumberForRegion(phoneNumber, regionCode) ||
                    !shortNumberInfo.isEmergencyNumber(exampleNumber, regionCode)
                ) {
                    wrongTypeCases.add("Emergency example number test failed for $regionCode")
                } else if (shortNumberInfo.getExpectedCostForRegion(phoneNumber, regionCode) != ShortNumberCost.TOLL_FREE) {
                    wrongTypeCases.add("Emergency example number not toll free for $regionCode")
                }
            }
        }
        assertEquals(emptyList(), wrongTypeCases)
    }

    @Test
    fun testCarrierSpecificShortNumbers() {
        val wrongTagCases = mutableListOf<String>()
        for (regionCode in shortNumberSupportedRegions) {
            val desc = shortNumberMetadata(regionCode).carrierSpecific
            if (desc.hasExampleNumber) {
                val exampleNumber = desc.exampleNumber
                val carrierSpecificNumber = phoneNumberUtil.parse(exampleNumber, regionCode)
                if (!shortNumberInfo.isPossibleShortNumberForRegion(carrierSpecificNumber, regionCode) ||
                    !shortNumberInfo.isCarrierSpecificForRegion(carrierSpecificNumber, regionCode)
                ) {
                    wrongTagCases.add("Carrier-specific test failed for $regionCode")
                }
            }
        }
        assertEquals(emptyList(), wrongTagCases)
    }

    @Test
    fun testSmsServiceShortNumbers() {
        val wrongTagCases = mutableListOf<String>()
        for (regionCode in shortNumberSupportedRegions) {
            val desc = shortNumberMetadata(regionCode).smsServices
            if (desc.hasExampleNumber) {
                val exampleNumber = desc.exampleNumber
                val smsServiceNumber = phoneNumberUtil.parse(exampleNumber, regionCode)
                if (!shortNumberInfo.isPossibleShortNumberForRegion(smsServiceNumber, regionCode) ||
                    !shortNumberInfo.isSmsServiceForRegion(smsServiceNumber, regionCode)
                ) {
                    wrongTagCases.add("SMS service test failed for $regionCode")
                }
            }
        }
        assertEquals(emptyList(), wrongTagCases)
    }
}

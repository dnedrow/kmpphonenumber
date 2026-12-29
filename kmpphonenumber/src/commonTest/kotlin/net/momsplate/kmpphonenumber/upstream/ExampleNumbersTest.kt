/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.NumberParseException
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Verifies all of the example numbers in the metadata are valid and of the correct type. If no
 * example number exists for a particular type, the test still passes since not all types are
 * relevant for all regions. Tests that check the XML schema will ensure that an exampleNumber
 * node is present for every phone number description.
 *
 * Unlike the other upstream tests, this one runs against the real metadata. Upstream logs each
 * failing number; here they are part of the assertion message instead. The short number tests of
 * upstream's `ExampleNumbersTest` are ported with the short number support.
 */
class ExampleNumbersTest {
    private val phoneNumberUtil = PhoneNumberUtil.default

    private val invalidCases = ArrayList<PhoneNumber>()
    private val wrongTypeCases = ArrayList<PhoneNumber>()

    /**
     * @param exampleNumberRequestedType  type we are requesting an example number for
     * @param possibleExpectedTypes  acceptable types that this number should match, such as
     *     FIXED_LINE and FIXED_LINE_OR_MOBILE for a fixed line example number.
     */
    private fun checkNumbersValidAndCorrectType(
        exampleNumberRequestedType: PhoneNumberType,
        possibleExpectedTypes: Set<PhoneNumberType>,
    ) {
        for (regionCode in phoneNumberUtil.supportedRegions) {
            val exampleNumber =
                phoneNumberUtil.getExampleNumberForType(regionCode, exampleNumberRequestedType)
            if (exampleNumber != null) {
                if (!phoneNumberUtil.isValidNumber(exampleNumber)) {
                    invalidCases.add(exampleNumber)
                } else {
                    // We know the number is valid, now we check the type.
                    val exampleNumberType = phoneNumberUtil.getNumberType(exampleNumber)
                    if (!possibleExpectedTypes.contains(exampleNumberType)) {
                        wrongTypeCases.add(exampleNumber)
                    }
                }
            }
        }
    }

    private fun assertNoFailures() {
        assertEquals(0, invalidCases.size, "Failed validation for $invalidCases")
        assertEquals(0, wrongTypeCases.size, "Wrong type for $wrongTypeCases")
    }

    @Test
    fun fixedLine() {
        val fixedLineTypes = setOf(PhoneNumberType.FIXED_LINE,
                                   PhoneNumberType.FIXED_LINE_OR_MOBILE)
        checkNumbersValidAndCorrectType(PhoneNumberType.FIXED_LINE, fixedLineTypes)
        assertNoFailures()
    }

    @Test
    fun mobile() {
        val mobileTypes = setOf(PhoneNumberType.MOBILE,
                                PhoneNumberType.FIXED_LINE_OR_MOBILE)
        checkNumbersValidAndCorrectType(PhoneNumberType.MOBILE, mobileTypes)
        assertNoFailures()
    }

    @Test
    fun tollFree() {
        val tollFreeTypes = setOf(PhoneNumberType.TOLL_FREE)
        checkNumbersValidAndCorrectType(PhoneNumberType.TOLL_FREE, tollFreeTypes)
        assertNoFailures()
    }

    @Test
    fun premiumRate() {
        val premiumRateTypes = setOf(PhoneNumberType.PREMIUM_RATE)
        checkNumbersValidAndCorrectType(PhoneNumberType.PREMIUM_RATE, premiumRateTypes)
        assertNoFailures()
    }

    @Test
    fun voip() {
        val voipTypes = setOf(PhoneNumberType.VOIP)
        checkNumbersValidAndCorrectType(PhoneNumberType.VOIP, voipTypes)
        assertNoFailures()
    }

    @Test
    fun pager() {
        val pagerTypes = setOf(PhoneNumberType.PAGER)
        checkNumbersValidAndCorrectType(PhoneNumberType.PAGER, pagerTypes)
        assertNoFailures()
    }

    @Test
    fun uan() {
        val uanTypes = setOf(PhoneNumberType.UAN)
        checkNumbersValidAndCorrectType(PhoneNumberType.UAN, uanTypes)
        assertNoFailures()
    }

    @Test
    fun voicemail() {
        val voicemailTypes = setOf(PhoneNumberType.VOICEMAIL)
        checkNumbersValidAndCorrectType(PhoneNumberType.VOICEMAIL, voicemailTypes)
        assertNoFailures()
    }

    @Test
    fun sharedCost() {
        val sharedCostTypes = setOf(PhoneNumberType.SHARED_COST)
        checkNumbersValidAndCorrectType(PhoneNumberType.SHARED_COST, sharedCostTypes)
        assertNoFailures()
    }

    @Test
    fun canBeInternationallyDialled() {
        for (regionCode in phoneNumberUtil.supportedRegions) {
            var exampleNumber: PhoneNumber? = null
            val desc =
                assertNotNull(phoneNumberUtil.getMetadataForRegion(regionCode)).noInternationalDialing
            try {
                if (desc.hasExampleNumber) {
                    exampleNumber = phoneNumberUtil.parse(desc.exampleNumber, regionCode)
                }
            } catch (e: NumberParseException) {
                // Upstream logs the exception and carries on.
            }
            if (exampleNumber != null && phoneNumberUtil.canBeInternationallyDialed(exampleNumber)) {
                wrongTypeCases.add(exampleNumber)
            }
        }
        assertEquals(0, wrongTypeCases.size, "Numbers $wrongTypeCases should not be internationally diallable")
    }

    @Test
    fun globalNetworkNumbers() {
        for (callingCode in phoneNumberUtil.supportedGlobalNetworkCallingCodes) {
            val exampleNumber =
                phoneNumberUtil.getExampleNumberForNonGeoEntity(callingCode)
            assertNotNull(exampleNumber, "No example phone number for calling code " + callingCode)
            if (!phoneNumberUtil.isValidNumber(exampleNumber)) {
                invalidCases.add(exampleNumber)
            }
        }
        assertEquals(0, invalidCases.size, "Failed validation for $invalidCases")
    }

    @Test
    fun everyRegionHasAnExampleNumber() {
        for (regionCode in phoneNumberUtil.supportedRegions) {
            val exampleNumber = phoneNumberUtil.getExampleNumber(regionCode)
            assertNotNull(exampleNumber, "No example number found for region " + regionCode)
        }
    }

    @Test
    fun everyRegionHasAnInvalidExampleNumber() {
        for (regionCode in phoneNumberUtil.supportedRegions) {
            val exampleNumber = phoneNumberUtil.getInvalidExampleNumber(regionCode)
            assertNotNull(exampleNumber, "No invalid example number found for region " + regionCode)
        }
    }

    @Test
    fun everyTypeHasAnExampleNumber() {
        for (type in PhoneNumberType.entries) {
            if (type == PhoneNumberType.UNKNOWN) {
                continue
            }
            val exampleNumber = phoneNumberUtil.getExampleNumberForType(type)
            assertNotNull(exampleNumber, "No example number found for type " + type)
        }
    }
}

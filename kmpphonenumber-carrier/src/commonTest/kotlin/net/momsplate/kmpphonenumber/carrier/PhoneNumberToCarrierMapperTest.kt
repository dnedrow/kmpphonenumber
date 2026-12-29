/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.carrier

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.carrier.testing.generated.GeneratedTestCarrierData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream's carrier mapper tests, run against upstream's carrier test data. */
@OptIn(InternalPhoneNumberApi::class)
class PhoneNumberToCarrierMapperTest {
    private val carrierMapper = PhoneNumberToCarrierMapper(PhoneNumberUtil.default, GeneratedTestCarrierData)

    private val english = LanguageTag.parse("en")

    @Test
    fun getNameForMobilePortableRegion() {
        assertEquals("British carrier", carrierMapper.getNameForNumber(UK_MOBILE1, english))
        assertEquals("Brittisk operat\u00F6r", carrierMapper.getNameForNumber(UK_MOBILE1, LanguageTag.parse("sv-SE")))
        assertEquals("British carrier", carrierMapper.getNameForNumber(UK_MOBILE1, LanguageTag.parse("fr")))
        // Returns an empty string because the UK implements mobile number portability.
        assertEquals("", carrierMapper.getSafeDisplayName(UK_MOBILE1, english))
    }

    @Test
    fun getNameForNonMobilePortableRegion() {
        assertEquals("Angolan carrier", carrierMapper.getNameForNumber(AO_MOBILE1, english))
        assertEquals("Angolan carrier", carrierMapper.getSafeDisplayName(AO_MOBILE1, english))
    }

    @Test
    fun getNameForFixedLineNumber() {
        assertEquals("", carrierMapper.getNameForNumber(AO_FIXED1, english))
        assertEquals("", carrierMapper.getNameForNumber(UK_FIXED1, english))
        // If the carrier information is present in the files and the method that assumes a valid
        // number is used, a carrier is returned.
        assertEquals("Angolan fixed line carrier", carrierMapper.getNameForValidNumber(AO_FIXED2, english))
        assertEquals("", carrierMapper.getNameForValidNumber(UK_FIXED2, english))
    }

    @Test
    fun getNameForFixedOrMobileNumber() {
        assertEquals("US carrier", carrierMapper.getNameForNumber(US_FIXED_OR_MOBILE, english))
    }

    @Test
    fun getNameForPagerNumber() {
        assertEquals("British pager", carrierMapper.getNameForNumber(UK_PAGER, english))
    }

    @Test
    fun getNameForNumberWithNoDataFile() {
        assertEquals("", carrierMapper.getNameForNumber(NUMBER_WITH_INVALID_COUNTRY_CODE, english))
        assertEquals("", carrierMapper.getNameForNumber(INTERNATIONAL_TOLL_FREE, english))
        assertEquals("", carrierMapper.getNameForValidNumber(NUMBER_WITH_INVALID_COUNTRY_CODE, english))
        assertEquals("", carrierMapper.getNameForValidNumber(INTERNATIONAL_TOLL_FREE, english))
    }

    @Test
    fun getNameForNumberWithMissingPrefix() {
        assertEquals("", carrierMapper.getNameForNumber(UK_MOBILE2, english))
        assertEquals("", carrierMapper.getNameForNumber(AO_MOBILE2, english))
    }

    @Test
    fun getNameForInvalidNumber() {
        assertEquals("", carrierMapper.getNameForNumber(UK_INVALID_NUMBER, english))
        assertEquals("", carrierMapper.getNameForNumber(AO_INVALID_NUMBER, english))
    }

    private companion object {
        val AO_MOBILE1 = PhoneNumber(244, 917654321)
        val AO_MOBILE2 = PhoneNumber(244, 927654321)
        val AO_FIXED1 = PhoneNumber(244, 22254321)
        val AO_FIXED2 = PhoneNumber(244, 26254321)
        val AO_INVALID_NUMBER = PhoneNumber(244, 101234)
        val UK_MOBILE1 = PhoneNumber(44, 7387654321)
        val UK_MOBILE2 = PhoneNumber(44, 7487654321)
        val UK_FIXED1 = PhoneNumber(44, 1123456789)
        val UK_FIXED2 = PhoneNumber(44, 2987654321)
        val UK_INVALID_NUMBER = PhoneNumber(44, 7301234)
        val UK_PAGER = PhoneNumber(44, 7601234567)
        val US_FIXED_OR_MOBILE = PhoneNumber(1, 6502123456)
        val NUMBER_WITH_INVALID_COUNTRY_CODE = PhoneNumber(999, 2423651234)
        val INTERNATIONAL_TOLL_FREE = PhoneNumber(800, 12345678)
    }
}

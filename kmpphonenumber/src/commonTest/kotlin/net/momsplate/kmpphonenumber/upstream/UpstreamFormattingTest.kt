/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.NumberFormat
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberFormat
import net.momsplate.kmpphonenumber.TestNumbers.AE_UAN
import net.momsplate.kmpphonenumber.TestNumbers.AR_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.AR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.AU_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.BS_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.CO_FIXED_LINE
import net.momsplate.kmpphonenumber.TestNumbers.DE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.DE_SHORT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.GB_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.GB_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.IT_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.IT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.JP_STAR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE1
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE2
import net.momsplate.kmpphonenumber.TestNumbers.MX_NUMBER1
import net.momsplate.kmpphonenumber.TestNumbers.MX_NUMBER2
import net.momsplate.kmpphonenumber.TestNumbers.NZ_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.SG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT
import net.momsplate.kmpphonenumber.TestNumbers.US_LONG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_PREMIUM
import net.momsplate.kmpphonenumber.TestNumbers.US_SHORT_BY_ONE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_SPOOF
import net.momsplate.kmpphonenumber.TestNumbers.US_SPOOF_WITH_RAW_INPUT
import net.momsplate.kmpphonenumber.TestNumbers.US_TOLLFREE
import net.momsplate.kmpphonenumber.TestNumbers.UZ_FIXED_LINE
import net.momsplate.kmpphonenumber.TestNumbers.UZ_MOBILE
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream's `PhoneNumberUtilTest`: formatting.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamFormattingTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun formatUSNumber() {
        assertEquals("650 253 0000", phoneUtil.format(US_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+1 650 253 0000", phoneUtil.format(US_NUMBER, PhoneNumberFormat.INTERNATIONAL))

        assertEquals("800 253 0000", phoneUtil.format(US_TOLLFREE, PhoneNumberFormat.NATIONAL))
        assertEquals("+1 800 253 0000", phoneUtil.format(US_TOLLFREE, PhoneNumberFormat.INTERNATIONAL))

        assertEquals("900 253 0000", phoneUtil.format(US_PREMIUM, PhoneNumberFormat.NATIONAL))
        assertEquals("+1 900 253 0000", phoneUtil.format(US_PREMIUM, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("tel:+1-900-253-0000", phoneUtil.format(US_PREMIUM, PhoneNumberFormat.RFC3966))
        // Numbers with all zeros in the national number part will be formatted by using the raw_input
        // if that is available no matter which format is specified.
        assertEquals("000-000-0000",
                     phoneUtil.format(US_SPOOF_WITH_RAW_INPUT, PhoneNumberFormat.NATIONAL))
        assertEquals("0", phoneUtil.format(US_SPOOF, PhoneNumberFormat.NATIONAL))
    }

    @Test
    fun formatAUShortCodeNumber() {
        val auShortCodeNumber = phoneUtil.parse("000", RegionCode.AU)
        assertEquals("+61000", phoneUtil.format(auShortCodeNumber, PhoneNumberFormat.E164))

        val pgShortCodeNumber =
            PhoneNumber(countryCode = 675, nationalNumber = 0L, rawInput = "+675000")
        assertEquals("+675000", phoneUtil.format(pgShortCodeNumber, PhoneNumberFormat.E164))
    }

    @Test
    fun formatBSNumber() {
        assertEquals("242 365 1234", phoneUtil.format(BS_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+1 242 365 1234", phoneUtil.format(BS_NUMBER, PhoneNumberFormat.INTERNATIONAL))
    }

    @Test
    fun formatGBNumber() {
        assertEquals("(020) 7031 3000", phoneUtil.format(GB_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+44 20 7031 3000", phoneUtil.format(GB_NUMBER, PhoneNumberFormat.INTERNATIONAL))

        assertEquals("(07912) 345 678", phoneUtil.format(GB_MOBILE, PhoneNumberFormat.NATIONAL))
        assertEquals("+44 7912 345 678", phoneUtil.format(GB_MOBILE, PhoneNumberFormat.INTERNATIONAL))
    }

    @Test
    fun formatDENumber() {
        var deNumber = PhoneNumber(countryCode = 49, nationalNumber = 301234L)
        assertEquals("030/1234", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 30/1234", phoneUtil.format(deNumber, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("tel:+49-30-1234", phoneUtil.format(deNumber, PhoneNumberFormat.RFC3966))

        deNumber = PhoneNumber(countryCode = 49, nationalNumber = 291123L)
        assertEquals("0291 123", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 291 123", phoneUtil.format(deNumber, PhoneNumberFormat.INTERNATIONAL))

        deNumber = PhoneNumber(countryCode = 49, nationalNumber = 29112345678L)
        assertEquals("0291 12345678", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 291 12345678", phoneUtil.format(deNumber, PhoneNumberFormat.INTERNATIONAL))

        deNumber = PhoneNumber(countryCode = 49, nationalNumber = 912312345L)
        assertEquals("09123 12345", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 9123 12345", phoneUtil.format(deNumber, PhoneNumberFormat.INTERNATIONAL))
        deNumber = PhoneNumber(countryCode = 49, nationalNumber = 80212345L)
        assertEquals("08021 2345", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 8021 2345", phoneUtil.format(deNumber, PhoneNumberFormat.INTERNATIONAL))
        // Note this number is correctly formatted without national prefix. Most of the numbers that
        // are treated as invalid numbers by the library are short numbers, and they are usually not
        // dialed with national prefix.
        assertEquals("1234", phoneUtil.format(DE_SHORT_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+49 1234", phoneUtil.format(DE_SHORT_NUMBER, PhoneNumberFormat.INTERNATIONAL))

        deNumber = PhoneNumber(countryCode = 49, nationalNumber = 41341234)
        assertEquals("04134 1234", phoneUtil.format(deNumber, PhoneNumberFormat.NATIONAL))
    }

    @Test
    fun formatITNumber() {
        assertEquals("02 3661 8300", phoneUtil.format(IT_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+39 02 3661 8300", phoneUtil.format(IT_NUMBER, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+390236618300", phoneUtil.format(IT_NUMBER, PhoneNumberFormat.E164))

        assertEquals("345 678 901", phoneUtil.format(IT_MOBILE, PhoneNumberFormat.NATIONAL))
        assertEquals("+39 345 678 901", phoneUtil.format(IT_MOBILE, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+39345678901", phoneUtil.format(IT_MOBILE, PhoneNumberFormat.E164))
    }

    @Test
    fun formatAUNumber() {
        assertEquals("02 3661 8300", phoneUtil.format(AU_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+61 2 3661 8300", phoneUtil.format(AU_NUMBER, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+61236618300", phoneUtil.format(AU_NUMBER, PhoneNumberFormat.E164))

        val auNumber = PhoneNumber(countryCode = 61, nationalNumber = 1800123456L)
        assertEquals("1800 123 456", phoneUtil.format(auNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("+61 1800 123 456", phoneUtil.format(auNumber, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+611800123456", phoneUtil.format(auNumber, PhoneNumberFormat.E164))
    }

    @Test
    fun formatARNumber() {
        assertEquals("011 8765-4321", phoneUtil.format(AR_NUMBER, PhoneNumberFormat.NATIONAL))
        assertEquals("+54 11 8765-4321", phoneUtil.format(AR_NUMBER, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+541187654321", phoneUtil.format(AR_NUMBER, PhoneNumberFormat.E164))

        assertEquals("011 15 8765-4321", phoneUtil.format(AR_MOBILE, PhoneNumberFormat.NATIONAL))
        assertEquals("+54 9 11 8765 4321", phoneUtil.format(AR_MOBILE,
                                                            PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+5491187654321", phoneUtil.format(AR_MOBILE, PhoneNumberFormat.E164))
    }

    @Test
    fun formatMXNumber() {
        assertEquals("045 234 567 8900", phoneUtil.format(MX_MOBILE1, PhoneNumberFormat.NATIONAL))
        assertEquals("+52 1 234 567 8900", phoneUtil.format(
            MX_MOBILE1, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+5212345678900", phoneUtil.format(MX_MOBILE1, PhoneNumberFormat.E164))

        assertEquals("045 55 1234 5678", phoneUtil.format(MX_MOBILE2, PhoneNumberFormat.NATIONAL))
        assertEquals("+52 1 55 1234 5678", phoneUtil.format(
            MX_MOBILE2, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+5215512345678", phoneUtil.format(MX_MOBILE2, PhoneNumberFormat.E164))

        assertEquals("01 33 1234 5678", phoneUtil.format(MX_NUMBER1, PhoneNumberFormat.NATIONAL))
        assertEquals("+52 33 1234 5678", phoneUtil.format(MX_NUMBER1, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+523312345678", phoneUtil.format(MX_NUMBER1, PhoneNumberFormat.E164))

        assertEquals("01 821 123 4567", phoneUtil.format(MX_NUMBER2, PhoneNumberFormat.NATIONAL))
        assertEquals("+52 821 123 4567", phoneUtil.format(MX_NUMBER2, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+528211234567", phoneUtil.format(MX_NUMBER2, PhoneNumberFormat.E164))
    }

    @Test
    fun formatOutOfCountryCallingNumber() {
        assertEquals("00 1 900 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_PREMIUM, RegionCode.DE))

        assertEquals("1 650 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_NUMBER, RegionCode.BS))

        assertEquals("00 1 650 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_NUMBER, RegionCode.PL))

        assertEquals("011 44 7912 345 678",
                     phoneUtil.formatOutOfCountryCallingNumber(GB_MOBILE, RegionCode.US))

        assertEquals("00 49 1234",
                     phoneUtil.formatOutOfCountryCallingNumber(DE_SHORT_NUMBER, RegionCode.GB))
        // Note this number is correctly formatted without national prefix. Most of the numbers that
        // are treated as invalid numbers by the library are short numbers, and they are usually not
        // dialed with national prefix.
        assertEquals("1234", phoneUtil.formatOutOfCountryCallingNumber(DE_SHORT_NUMBER, RegionCode.DE))

        assertEquals("011 39 02 3661 8300",
                     phoneUtil.formatOutOfCountryCallingNumber(IT_NUMBER, RegionCode.US))
        assertEquals("02 3661 8300",
                     phoneUtil.formatOutOfCountryCallingNumber(IT_NUMBER, RegionCode.IT))
        assertEquals("+39 02 3661 8300",
                     phoneUtil.formatOutOfCountryCallingNumber(IT_NUMBER, RegionCode.SG))

        assertEquals("6521 8000",
                     phoneUtil.formatOutOfCountryCallingNumber(SG_NUMBER, RegionCode.SG))

        assertEquals("011 54 9 11 8765 4321",
                     phoneUtil.formatOutOfCountryCallingNumber(AR_MOBILE, RegionCode.US))
        assertEquals("011 800 1234 5678",
                     phoneUtil.formatOutOfCountryCallingNumber(INTERNATIONAL_TOLL_FREE, RegionCode.US))

        val arNumberWithExtn = AR_MOBILE.copy(extension = "1234")
        assertEquals("011 54 9 11 8765 4321 ext. 1234",
                     phoneUtil.formatOutOfCountryCallingNumber(arNumberWithExtn, RegionCode.US))
        assertEquals("0011 54 9 11 8765 4321 ext. 1234",
                     phoneUtil.formatOutOfCountryCallingNumber(arNumberWithExtn, RegionCode.AU))
        assertEquals("011 15 8765-4321 ext. 1234",
                     phoneUtil.formatOutOfCountryCallingNumber(arNumberWithExtn, RegionCode.AR))
    }

    @Test
    fun formatOutOfCountryWithInvalidRegion() {
        // AQ/Antarctica isn't a valid region code for phone number formatting,
        // so this falls back to intl formatting.
        assertEquals("+1 650 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_NUMBER, "AQ"))
        // For region code 001, the out-of-country format always turns into the international format.
        assertEquals("+1 650 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_NUMBER, RegionCode.UN001))
    }

    @Test
    fun formatOutOfCountryWithPreferredIntlPrefix() {
        // This should use 0011, since that is the preferred international prefix (both 0011 and 0012
        // are accepted as possible international prefixes in our test metadta.)
        assertEquals("0011 39 02 3661 8300",
                     phoneUtil.formatOutOfCountryCallingNumber(IT_NUMBER, RegionCode.AU))

        // Testing preferred international prefixes with ~ are supported (designates waiting).
        assertEquals("8~10 39 02 3661 8300",
                     phoneUtil.formatOutOfCountryCallingNumber(IT_NUMBER, RegionCode.UZ))
    }

    @Test
    fun formatOutOfCountryKeepingAlphaChars() {
        var alphaNumericNumber = PhoneNumber(
            countryCode = 1,
            nationalNumber = 8007493524L,
            rawInput = "1800 six-flag",
        )
        assertEquals("0011 1 800 SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "1-800-SIX-flag")
        assertEquals("0011 1 800-SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        alphaNumericNumber = alphaNumericNumber.copy(
            rawInput = "Call us from UK: 00 1 800 SIX-flag",
        )
        assertEquals("0011 1 800 SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "800 SIX-flag")
        assertEquals("0011 1 800 SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        // Formatting from within the NANPA region.
        assertEquals("1 800 SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.US))

        assertEquals("1 800 SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.BS))

        // Testing a number with extension.
        val alphaNumericNumberWithExtn =
            phoneUtil.parse("800 SIX-flag ext. 1234", RegionCode.US, keepRawInput = true)
        assertEquals(
            "0011 1 800 SIX-FLAG extn. 1234",
            phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumberWithExtn, RegionCode.AU))

        // Testing that if the raw input doesn't exist, it is formatted using
        // formatOutOfCountryCallingNumber.
        alphaNumericNumber = alphaNumericNumber.copy(rawInput = null)
        assertEquals("00 1 800 749 3524",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.DE))

        // Testing AU alpha number formatted from Australia.
        alphaNumericNumber = alphaNumericNumber.copy(
            countryCode = 61,
            nationalNumber = 827493524L,
            rawInput = "+61 82749-FLAG",
        )
        // This number should have the national prefix fixed.
        assertEquals("082749-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "082749-FLAG")
        assertEquals("082749-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        alphaNumericNumber = alphaNumericNumber.copy(
            nationalNumber = 18007493524L,
            rawInput = "1-800-SIX-flag",
        )
        // This number should not have the national prefix prefixed, in accordance with the override for
        // this specific formatting rule.
        assertEquals("1-800-SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.AU))

        // The metadata should not be permanently changed, since we copied it before modifying patterns.
        // Here we check this.
        alphaNumericNumber = alphaNumericNumber.copy(nationalNumber = 1800749352L)
        assertEquals("1800 749 352",
                     phoneUtil.formatOutOfCountryCallingNumber(alphaNumericNumber, RegionCode.AU))

        // Testing a region with multiple international prefixes.
        assertEquals("+61 1-800-SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.SG))
        // Testing the case of calling from a non-supported region.
        assertEquals("+61 1-800-SIX-FLAG",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AQ"))

        // Testing the case with an invalid country calling code.
        alphaNumericNumber = alphaNumericNumber.copy(
            countryCode = 0,
            nationalNumber = 18007493524L,
            rawInput = "1-800-SIX-flag",
        )
        // Uses the raw input only.
        assertEquals("1-800-SIX-flag",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.DE))

        // Testing the case of an invalid alpha number.
        alphaNumericNumber = alphaNumericNumber.copy(
            countryCode = 1,
            nationalNumber = 80749L,
            rawInput = "180-SIX",
        )
        // No country-code stripping can be done.
        assertEquals("00 1 180-SIX",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, RegionCode.DE))

        // Testing the case of calling from a non-supported region.
        alphaNumericNumber = alphaNumericNumber.copy(
            countryCode = 1,
            nationalNumber = 80749L,
            rawInput = "180-SIX",
        )
        // No country-code stripping can be done since the number is invalid.
        assertEquals("+1 180-SIX",
                     phoneUtil.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AQ"))
    }

    @Test
    fun formatWithCarrierCode() {
        // We only support this for AR in our test metadata, and only for mobile numbers starting with
        // certain values.
        val arMobile = PhoneNumber(countryCode = 54, nationalNumber = 92234654321L)
        assertEquals("02234 65-4321", phoneUtil.format(arMobile, PhoneNumberFormat.NATIONAL))
        // Here we force 14 as the carrier code.
        assertEquals("02234 14 65-4321",
                     phoneUtil.formatNationalNumberWithCarrierCode(arMobile, "14"))
        // Here we force the number to be shown with no carrier code.
        assertEquals("02234 65-4321",
                     phoneUtil.formatNationalNumberWithCarrierCode(arMobile, ""))
        // Here the international rule is used, so no carrier code should be present.
        assertEquals("+5492234654321", phoneUtil.format(arMobile, PhoneNumberFormat.E164))
        // We don't support this for the US so there should be no change.
        assertEquals("650 253 0000", phoneUtil.formatNationalNumberWithCarrierCode(US_NUMBER, "15"))

        // Invalid country code should just get the NSN.
        assertEquals("12345",
            phoneUtil.formatNationalNumberWithCarrierCode(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT, "89"))
    }

    @Test
    fun formatWithPreferredCarrierCode() {
        // We only support this for AR in our test metadata.
        var arNumber = PhoneNumber(countryCode = 54, nationalNumber = 91234125678L)
        // Test formatting with no preferred carrier code stored in the number itself.
        assertEquals("01234 15 12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        assertEquals("01234 12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, ""))
        // Test formatting with preferred carrier code present.
        arNumber = arNumber.copy(preferredDomesticCarrierCode = "19")
        assertEquals("01234 12-5678", phoneUtil.format(arNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("01234 19 12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        assertEquals("01234 19 12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, ""))
        // When the preferred_domestic_carrier_code is present (even when it is just a space), use it
        // instead of the default carrier code passed in.
        arNumber = arNumber.copy(preferredDomesticCarrierCode = " ")
        assertEquals("01234   12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        // When the preferred_domestic_carrier_code is present but empty, treat it as unset and use
        // instead the default carrier code passed in.
        arNumber = arNumber.copy(preferredDomesticCarrierCode = "")
        assertEquals("01234 15 12-5678",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        // We don't support this for the US so there should be no change.
        val usNumber = PhoneNumber(
            countryCode = 1,
            nationalNumber = 4241231234L,
            preferredDomesticCarrierCode = "99",
        )
        assertEquals("424 123 1234", phoneUtil.format(usNumber, PhoneNumberFormat.NATIONAL))
        assertEquals("424 123 1234",
            phoneUtil.formatNationalNumberWithPreferredCarrierCode(usNumber, "15"))
    }

    @Test
    fun formatNumberForMobileDialing() {
        // Numbers are normally dialed in national format in-country, and international format from
        // outside the country.
        assertEquals("6012345678",
            phoneUtil.formatNumberForMobileDialing(CO_FIXED_LINE, RegionCode.CO, false))
        assertEquals("030123456",
            phoneUtil.formatNumberForMobileDialing(DE_NUMBER, RegionCode.DE, false))
        assertEquals("+4930123456",
            phoneUtil.formatNumberForMobileDialing(DE_NUMBER, "CH", false))
        val deNumberWithExtn = DE_NUMBER.copy(extension = "1234")
        assertEquals("030123456",
            phoneUtil.formatNumberForMobileDialing(deNumberWithExtn, RegionCode.DE, false))
        assertEquals("+4930123456",
            phoneUtil.formatNumberForMobileDialing(deNumberWithExtn, "CH", false))

        // US toll free numbers are marked as noInternationalDialling in the test metadata for testing
        // purposes. For such numbers, we expect nothing to be returned when the region code is not the
        // same one.
        assertEquals("800 253 0000",
            phoneUtil.formatNumberForMobileDialing(US_TOLLFREE, RegionCode.US,
                                                   true /*  keep formatting */))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(US_TOLLFREE, RegionCode.CN, true))
        assertEquals("+1 650 253 0000",
            phoneUtil.formatNumberForMobileDialing(US_NUMBER, RegionCode.US, true))
        val usNumberWithExtn = US_NUMBER.copy(extension = "1234")
        assertEquals("+1 650 253 0000",
            phoneUtil.formatNumberForMobileDialing(usNumberWithExtn, RegionCode.US, true))

        assertEquals("8002530000",
            phoneUtil.formatNumberForMobileDialing(US_TOLLFREE, RegionCode.US,
                                                   false /* remove formatting */))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(US_TOLLFREE, RegionCode.CN, false))
        assertEquals("+16502530000",
            phoneUtil.formatNumberForMobileDialing(US_NUMBER, RegionCode.US, false))
        assertEquals("+16502530000",
            phoneUtil.formatNumberForMobileDialing(usNumberWithExtn, RegionCode.US, false))

        // An invalid US number, which is one digit too long.
        assertEquals("+165025300001",
            phoneUtil.formatNumberForMobileDialing(US_LONG_NUMBER, RegionCode.US, false))
        assertEquals("+1 65025300001",
            phoneUtil.formatNumberForMobileDialing(US_LONG_NUMBER, RegionCode.US, true))

        // Star numbers. In real life they appear in Israel, but we have them in JP in our test
        // metadata.
        assertEquals("*2345",
            phoneUtil.formatNumberForMobileDialing(JP_STAR_NUMBER, RegionCode.JP, false))
        assertEquals("*2345",
            phoneUtil.formatNumberForMobileDialing(JP_STAR_NUMBER, RegionCode.JP, true))

        assertEquals("+80012345678",
            phoneUtil.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, RegionCode.JP, false))
        assertEquals("+800 1234 5678",
            phoneUtil.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, RegionCode.JP, true))

        // UAE numbers beginning with 600 (classified as UAN) need to be dialled without +971 locally.
        assertEquals("+971600123456",
            phoneUtil.formatNumberForMobileDialing(AE_UAN, RegionCode.JP, false))
        assertEquals("600123456",
            phoneUtil.formatNumberForMobileDialing(AE_UAN, RegionCode.AE, false))

        assertEquals("+523312345678",
            phoneUtil.formatNumberForMobileDialing(MX_NUMBER1, RegionCode.MX, false))
        assertEquals("+523312345678",
            phoneUtil.formatNumberForMobileDialing(MX_NUMBER1, RegionCode.US, false))

        // Test whether Uzbek phone numbers are returned in international format even when dialled from
        // same region or other regions.
        assertEquals("+998612201234",
            phoneUtil.formatNumberForMobileDialing(UZ_FIXED_LINE, RegionCode.UZ, false))
        assertEquals("+998950123456",
            phoneUtil.formatNumberForMobileDialing(UZ_MOBILE, RegionCode.UZ, false))
        assertEquals("+998950123456",
            phoneUtil.formatNumberForMobileDialing(UZ_MOBILE, RegionCode.US, false))

        // Non-geographical numbers should always be dialed in international format.
        assertEquals("+80012345678",
            phoneUtil.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, RegionCode.US, false))
        assertEquals("+80012345678",
            phoneUtil.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, RegionCode.UN001, false))

        // Test that a short number is formatted correctly for mobile dialing within the region,
        // and is not diallable from outside the region.
        val deShortNumber = PhoneNumber(countryCode = 49, nationalNumber = 123L)
        assertEquals("123", phoneUtil.formatNumberForMobileDialing(deShortNumber, RegionCode.DE,
            false))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(deShortNumber, RegionCode.IT, false))

        // Test the special logic for NANPA countries, for which regular length phone numbers are always
        // output in international format, but short numbers are in national format.
        assertEquals("+16502530000", phoneUtil.formatNumberForMobileDialing(US_NUMBER,
            RegionCode.US, false))
        assertEquals("+16502530000", phoneUtil.formatNumberForMobileDialing(US_NUMBER,
            RegionCode.CA, false))
        assertEquals("+16502530000", phoneUtil.formatNumberForMobileDialing(US_NUMBER,
            RegionCode.BR, false))
        val usShortNumber = PhoneNumber(countryCode = 1, nationalNumber = 911L)
        assertEquals("911", phoneUtil.formatNumberForMobileDialing(usShortNumber, RegionCode.US,
            false))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(usShortNumber, RegionCode.CA, false))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(usShortNumber, RegionCode.BR, false))

        // Test that the Australian emergency number 000 is formatted correctly.
        val auNumber = PhoneNumber(
            countryCode = 61,
            nationalNumber = 0L,
            italianLeadingZero = true,
            numberOfLeadingZeros = 2,
        )
        assertEquals("000", phoneUtil.formatNumberForMobileDialing(auNumber, RegionCode.AU, false))
        assertEquals("", phoneUtil.formatNumberForMobileDialing(auNumber, RegionCode.NZ, false))
    }

    @Test
    fun formatByPattern() {
        // Upstream mutates a format builder and replaces the list element; the port's formats
        // are immutable, so each change copies the format and rebuilds the list.
        var newNumFormat = NumberFormat(
            pattern = "(\\d{3})(\\d{3})(\\d{4})",
            format = "(\$1) \$2-\$3",
        )
        var newNumberFormats = listOf(newNumFormat)

        assertEquals("(650) 253-0000", phoneUtil.formatByPattern(US_NUMBER, PhoneNumberFormat.NATIONAL,
                                                                 newNumberFormats))
        assertEquals("+1 (650) 253-0000", phoneUtil.formatByPattern(US_NUMBER,
                                                                    PhoneNumberFormat.INTERNATIONAL,
                                                                    newNumberFormats))
        val usNumber2 = PhoneNumber(countryCode = 1, nationalNumber = 6507129823L)
        assertEquals(
            "tel:+1-650-712-9823",
            phoneUtil.formatByPattern(usNumber2, PhoneNumberFormat.RFC3966, newNumberFormats))

        // $NP is set to '1' for the US. Here we check that for other NANPA countries the US rules are
        // followed.
        newNumFormat = newNumFormat.copy(
            nationalPrefixFormattingRule = "\$NP (\$FG)",
            format = "\$1 \$2-\$3",
        )
        newNumberFormats = listOf(newNumFormat)
        assertEquals("1 (242) 365-1234",
                     phoneUtil.formatByPattern(BS_NUMBER, PhoneNumberFormat.NATIONAL,
                                               newNumberFormats))
        assertEquals("+1 242 365-1234",
                     phoneUtil.formatByPattern(BS_NUMBER, PhoneNumberFormat.INTERNATIONAL,
                                               newNumberFormats))

        newNumFormat = newNumFormat.copy(
            pattern = "(\\d{2})(\\d{5})(\\d{3})",
            format = "\$1-\$2 \$3",
        )
        newNumberFormats = listOf(newNumFormat)

        assertEquals("02-36618 300",
                     phoneUtil.formatByPattern(IT_NUMBER, PhoneNumberFormat.NATIONAL,
                                               newNumberFormats))
        assertEquals("+39 02-36618 300",
                     phoneUtil.formatByPattern(IT_NUMBER, PhoneNumberFormat.INTERNATIONAL,
                                               newNumberFormats))

        newNumFormat = newNumFormat.copy(
            nationalPrefixFormattingRule = "\$NP\$FG",
            pattern = "(\\d{2})(\\d{4})(\\d{4})",
            format = "\$1 \$2 \$3",
        )
        newNumberFormats = listOf(newNumFormat)
        assertEquals("020 7031 3000",
                     phoneUtil.formatByPattern(GB_NUMBER, PhoneNumberFormat.NATIONAL,
                                               newNumberFormats))

        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "(\$NP\$FG)")
        newNumberFormats = listOf(newNumFormat)
        assertEquals("(020) 7031 3000",
                     phoneUtil.formatByPattern(GB_NUMBER, PhoneNumberFormat.NATIONAL,
                                               newNumberFormats))

        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "")
        newNumberFormats = listOf(newNumFormat)
        assertEquals("20 7031 3000",
                     phoneUtil.formatByPattern(GB_NUMBER, PhoneNumberFormat.NATIONAL,
                                               newNumberFormats))

        assertEquals("+44 20 7031 3000",
                     phoneUtil.formatByPattern(GB_NUMBER, PhoneNumberFormat.INTERNATIONAL,
                                               newNumberFormats))
    }

    @Test
    fun formatE164Number() {
        assertEquals("+16502530000", phoneUtil.format(US_NUMBER, PhoneNumberFormat.E164))
        assertEquals("+4930123456", phoneUtil.format(DE_NUMBER, PhoneNumberFormat.E164))
        assertEquals("+80012345678", phoneUtil.format(INTERNATIONAL_TOLL_FREE, PhoneNumberFormat.E164))
    }

    @Test
    fun formatNumberWithExtension() {
        val nzNumber = NZ_NUMBER.copy(extension = "1234")
        // Uses default extension prefix:
        assertEquals("03-331 6005 ext. 1234", phoneUtil.format(nzNumber, PhoneNumberFormat.NATIONAL))
        // Uses RFC 3966 syntax.
        assertEquals("tel:+64-3-331-6005;ext=1234",
            phoneUtil.format(nzNumber, PhoneNumberFormat.RFC3966))
        // Extension prefix overridden in the territory information for the US:
        val usNumberWithExtension = US_NUMBER.copy(extension = "4567")
        assertEquals("650 253 0000 extn. 4567", phoneUtil.format(usNumberWithExtension,
                                                                 PhoneNumberFormat.NATIONAL))
    }

    @Test
    fun formatInOriginalFormat() {
        val number1 = phoneUtil.parse("+442087654321", RegionCode.GB, keepRawInput = true)
        assertEquals("+44 20 8765 4321", phoneUtil.formatInOriginalFormat(number1, RegionCode.GB))

        val number2 = phoneUtil.parse("02087654321", RegionCode.GB, keepRawInput = true)
        assertEquals("(020) 8765 4321", phoneUtil.formatInOriginalFormat(number2, RegionCode.GB))

        val number3 = phoneUtil.parse("011442087654321", RegionCode.US, keepRawInput = true)
        assertEquals("011 44 20 8765 4321", phoneUtil.formatInOriginalFormat(number3, RegionCode.US))

        val number4 = phoneUtil.parse("442087654321", RegionCode.GB, keepRawInput = true)
        assertEquals("44 20 8765 4321", phoneUtil.formatInOriginalFormat(number4, RegionCode.GB))

        val number5 = phoneUtil.parse("+442087654321", RegionCode.GB)
        assertEquals("(020) 8765 4321", phoneUtil.formatInOriginalFormat(number5, RegionCode.GB))

        // Invalid numbers that we have a formatting pattern for should be formatted properly. Note area
        // codes starting with 7 are intentionally excluded in the test metadata for testing purposes.
        val number6 = phoneUtil.parse("7345678901", RegionCode.US, keepRawInput = true)
        assertEquals("734 567 8901", phoneUtil.formatInOriginalFormat(number6, RegionCode.US))

        // US is not a leading zero country, and the presence of the leading zero leads us to format the
        // number using raw_input.
        val number7 = phoneUtil.parse("0734567 8901", RegionCode.US, keepRawInput = true)
        assertEquals("0734567 8901", phoneUtil.formatInOriginalFormat(number7, RegionCode.US))

        // This number is valid, but we don't have a formatting pattern for it. Fall back to the raw
        // input.
        val number8 = phoneUtil.parse("02-4567-8900", RegionCode.KR, keepRawInput = true)
        assertEquals("02-4567-8900", phoneUtil.formatInOriginalFormat(number8, RegionCode.KR))

        val number9 = phoneUtil.parse("01180012345678", RegionCode.US, keepRawInput = true)
        assertEquals("011 800 1234 5678", phoneUtil.formatInOriginalFormat(number9, RegionCode.US))

        val number10 = phoneUtil.parse("+80012345678", RegionCode.KR, keepRawInput = true)
        assertEquals("+800 1234 5678", phoneUtil.formatInOriginalFormat(number10, RegionCode.KR))

        // US local numbers are formatted correctly, as we have formatting patterns for them.
        val localNumberUS = phoneUtil.parse("2530000", RegionCode.US, keepRawInput = true)
        assertEquals("253 0000", phoneUtil.formatInOriginalFormat(localNumberUS, RegionCode.US))

        val numberWithNationalPrefixUS =
            phoneUtil.parse("18003456789", RegionCode.US, keepRawInput = true)
        assertEquals("1 800 345 6789",
            phoneUtil.formatInOriginalFormat(numberWithNationalPrefixUS, RegionCode.US))

        val numberWithoutNationalPrefixGB =
            phoneUtil.parse("2087654321", RegionCode.GB, keepRawInput = true)
        assertEquals("20 8765 4321",
            phoneUtil.formatInOriginalFormat(numberWithoutNationalPrefixGB, RegionCode.GB))
        // Make sure no metadata is modified as a result of the previous function call.
        assertEquals("(020) 8765 4321", phoneUtil.formatInOriginalFormat(number5, RegionCode.GB))

        val numberWithNationalPrefixMX =
            phoneUtil.parse("013312345678", RegionCode.MX, keepRawInput = true)
        assertEquals("01 33 1234 5678",
            phoneUtil.formatInOriginalFormat(numberWithNationalPrefixMX, RegionCode.MX))

        val numberWithoutNationalPrefixMX =
            phoneUtil.parse("3312345678", RegionCode.MX, keepRawInput = true)
        assertEquals("33 1234 5678",
            phoneUtil.formatInOriginalFormat(numberWithoutNationalPrefixMX, RegionCode.MX))

        val italianFixedLineNumber =
            phoneUtil.parse("0212345678", RegionCode.IT, keepRawInput = true)
        assertEquals("02 1234 5678",
            phoneUtil.formatInOriginalFormat(italianFixedLineNumber, RegionCode.IT))

        val numberWithNationalPrefixJP =
            phoneUtil.parse("00777012", RegionCode.JP, keepRawInput = true)
        assertEquals("0077-7012",
            phoneUtil.formatInOriginalFormat(numberWithNationalPrefixJP, RegionCode.JP))

        val numberWithoutNationalPrefixJP =
            phoneUtil.parse("0777012", RegionCode.JP, keepRawInput = true)
        assertEquals("0777012",
            phoneUtil.formatInOriginalFormat(numberWithoutNationalPrefixJP, RegionCode.JP))

        val numberWithCarrierCodeBR =
            phoneUtil.parse("012 3121286979", RegionCode.BR, keepRawInput = true)
        assertEquals("012 3121286979",
            phoneUtil.formatInOriginalFormat(numberWithCarrierCodeBR, RegionCode.BR))

        // The default national prefix used in this case is 045. When a number with national prefix 044
        // is entered, we return the raw input as we don't want to change the number entered.
        val numberWithNationalPrefixMX1 =
            phoneUtil.parse("044(33)1234-5678", RegionCode.MX, keepRawInput = true)
        assertEquals("044(33)1234-5678",
            phoneUtil.formatInOriginalFormat(numberWithNationalPrefixMX1, RegionCode.MX))

        val numberWithNationalPrefixMX2 =
            phoneUtil.parse("045(33)1234-5678", RegionCode.MX, keepRawInput = true)
        assertEquals("045 33 1234 5678",
            phoneUtil.formatInOriginalFormat(numberWithNationalPrefixMX2, RegionCode.MX))

        // The default international prefix used in this case is 0011. When a number with international
        // prefix 0012 is entered, we return the raw input as we don't want to change the number
        // entered.
        val outOfCountryNumberFromAU1 =
            phoneUtil.parse("0012 16502530000", RegionCode.AU, keepRawInput = true)
        assertEquals("0012 16502530000",
            phoneUtil.formatInOriginalFormat(outOfCountryNumberFromAU1, RegionCode.AU))

        val outOfCountryNumberFromAU2 =
            phoneUtil.parse("0011 16502530000", RegionCode.AU, keepRawInput = true)
        assertEquals("0011 1 650 253 0000",
            phoneUtil.formatInOriginalFormat(outOfCountryNumberFromAU2, RegionCode.AU))

        // Test the star sign is not removed from or added to the original input by this method.
        val starNumber = phoneUtil.parse("*1234", RegionCode.JP, keepRawInput = true)
        assertEquals("*1234", phoneUtil.formatInOriginalFormat(starNumber, RegionCode.JP))
        val numberWithoutStar = phoneUtil.parse("1234", RegionCode.JP, keepRawInput = true)
        assertEquals("1234", phoneUtil.formatInOriginalFormat(numberWithoutStar, RegionCode.JP))

        // Test an invalid national number without raw input is just formatted as the national number.
        assertEquals("650253000",
            phoneUtil.formatInOriginalFormat(US_SHORT_BY_ONE_NUMBER, RegionCode.US))
    }
}

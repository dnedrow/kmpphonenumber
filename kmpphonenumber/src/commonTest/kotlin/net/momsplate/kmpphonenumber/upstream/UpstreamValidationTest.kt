/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.TestNumbers.AR_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.BS_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.BS_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.DE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.GB_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.GB_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE_TOO_LONG
import net.momsplate.kmpphonenumber.TestNumbers.IT_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.IT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.UNIVERSAL_PREMIUM_RATE
import net.momsplate.kmpphonenumber.TestNumbers.US_LOCAL_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_LONG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_PREMIUM
import net.momsplate.kmpphonenumber.ValidationResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream's `PhoneNumberUtilTest`: number types, validity and possibility.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamValidationTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun isPremiumRate() {
        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(US_PREMIUM))

        var premiumRateNumber = PhoneNumber(countryCode = 39, nationalNumber = 892123L)
        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(premiumRateNumber))

        premiumRateNumber = PhoneNumber(countryCode = 44, nationalNumber = 9187654321L)
        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(premiumRateNumber))

        premiumRateNumber = PhoneNumber(countryCode = 49, nationalNumber = 9001654321L)
        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(premiumRateNumber))

        premiumRateNumber = PhoneNumber(countryCode = 49, nationalNumber = 90091234567L)
        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(premiumRateNumber))

        assertEquals(PhoneNumberType.PREMIUM_RATE, phoneUtil.getNumberType(UNIVERSAL_PREMIUM_RATE))
    }

    @Test
    fun isTollFree() {
        var tollFreeNumber = PhoneNumber(countryCode = 1, nationalNumber = 8881234567L)
        assertEquals(PhoneNumberType.TOLL_FREE, phoneUtil.getNumberType(tollFreeNumber))

        tollFreeNumber = PhoneNumber(countryCode = 39, nationalNumber = 803123L)
        assertEquals(PhoneNumberType.TOLL_FREE, phoneUtil.getNumberType(tollFreeNumber))

        tollFreeNumber = PhoneNumber(countryCode = 44, nationalNumber = 8012345678L)
        assertEquals(PhoneNumberType.TOLL_FREE, phoneUtil.getNumberType(tollFreeNumber))

        tollFreeNumber = PhoneNumber(countryCode = 49, nationalNumber = 8001234567L)
        assertEquals(PhoneNumberType.TOLL_FREE, phoneUtil.getNumberType(tollFreeNumber))

        assertEquals(PhoneNumberType.TOLL_FREE, phoneUtil.getNumberType(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun isMobile() {
        assertEquals(PhoneNumberType.MOBILE, phoneUtil.getNumberType(BS_MOBILE))
        assertEquals(PhoneNumberType.MOBILE, phoneUtil.getNumberType(GB_MOBILE))
        assertEquals(PhoneNumberType.MOBILE, phoneUtil.getNumberType(IT_MOBILE))
        assertEquals(PhoneNumberType.MOBILE, phoneUtil.getNumberType(AR_MOBILE))

        val mobileNumber = PhoneNumber(countryCode = 49, nationalNumber = 15123456789L)
        assertEquals(PhoneNumberType.MOBILE, phoneUtil.getNumberType(mobileNumber))
    }

    @Test
    fun isFixedLine() {
        assertEquals(PhoneNumberType.FIXED_LINE, phoneUtil.getNumberType(BS_NUMBER))
        assertEquals(PhoneNumberType.FIXED_LINE, phoneUtil.getNumberType(IT_NUMBER))
        assertEquals(PhoneNumberType.FIXED_LINE, phoneUtil.getNumberType(GB_NUMBER))
        assertEquals(PhoneNumberType.FIXED_LINE, phoneUtil.getNumberType(DE_NUMBER))
    }

    @Test
    fun isFixedLineAndMobile() {
        assertEquals(PhoneNumberType.FIXED_LINE_OR_MOBILE, phoneUtil.getNumberType(US_NUMBER))

        val fixedLineAndMobileNumber = PhoneNumber(countryCode = 54, nationalNumber = 1987654321L)
        assertEquals(
            PhoneNumberType.FIXED_LINE_OR_MOBILE, phoneUtil.getNumberType(fixedLineAndMobileNumber))
    }

    @Test
    fun isSharedCost() {
        val gbNumber = PhoneNumber(countryCode = 44, nationalNumber = 8431231234L)
        assertEquals(PhoneNumberType.SHARED_COST, phoneUtil.getNumberType(gbNumber))
    }

    @Test
    fun isVoip() {
        val gbNumber = PhoneNumber(countryCode = 44, nationalNumber = 5631231234L)
        assertEquals(PhoneNumberType.VOIP, phoneUtil.getNumberType(gbNumber))
    }

    @Test
    fun isPersonalNumber() {
        val gbNumber = PhoneNumber(countryCode = 44, nationalNumber = 7031231234L)
        assertEquals(PhoneNumberType.PERSONAL_NUMBER, phoneUtil.getNumberType(gbNumber))
    }

    @Test
    fun isUnknown() {
        // Invalid numbers should be of type UNKNOWN.
        assertEquals(PhoneNumberType.UNKNOWN, phoneUtil.getNumberType(US_LOCAL_NUMBER))
    }

    @Test
    fun isValidNumber() {
        assertTrue(phoneUtil.isValidNumber(US_NUMBER))
        assertTrue(phoneUtil.isValidNumber(IT_NUMBER))
        assertTrue(phoneUtil.isValidNumber(GB_MOBILE))
        assertTrue(phoneUtil.isValidNumber(INTERNATIONAL_TOLL_FREE))
        assertTrue(phoneUtil.isValidNumber(UNIVERSAL_PREMIUM_RATE))

        val nzNumber = PhoneNumber(countryCode = 64, nationalNumber = 21387835L)
        assertTrue(phoneUtil.isValidNumber(nzNumber))
    }

    @Test
    fun isValidForRegion() {
        // This number is valid for the Bahamas, but is not a valid US number.
        assertTrue(phoneUtil.isValidNumber(BS_NUMBER))
        assertTrue(phoneUtil.isValidNumberForRegion(BS_NUMBER, RegionCode.BS))
        assertFalse(phoneUtil.isValidNumberForRegion(BS_NUMBER, RegionCode.US))
        val bsInvalidNumber =
            PhoneNumber(countryCode = 1, nationalNumber = 2421232345L)
        // This number is no longer valid.
        assertFalse(phoneUtil.isValidNumber(bsInvalidNumber))

        // La Mayotte and Reunion use 'leadingDigits' to differentiate them.
        var reNumber = PhoneNumber(countryCode = 262, nationalNumber = 262123456L)
        assertTrue(phoneUtil.isValidNumber(reNumber))
        assertTrue(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.RE))
        assertFalse(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.YT))
        // Now change the number to be a number for La Mayotte.
        reNumber = reNumber.copy(nationalNumber = 269601234L)
        assertTrue(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.YT))
        assertFalse(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.RE))
        // This number is no longer valid for La Reunion.
        reNumber = reNumber.copy(nationalNumber = 269123456L)
        assertFalse(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.YT))
        assertFalse(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.RE))
        assertFalse(phoneUtil.isValidNumber(reNumber))
        // However, it should be recognised as from La Mayotte, since it is valid for this region.
        assertEquals(RegionCode.YT, phoneUtil.getRegionCodeForNumber(reNumber))
        // This number is valid in both places.
        reNumber = reNumber.copy(nationalNumber = 800123456L)
        assertTrue(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.YT))
        assertTrue(phoneUtil.isValidNumberForRegion(reNumber, RegionCode.RE))
        assertTrue(phoneUtil.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, RegionCode.UN001))
        assertFalse(phoneUtil.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, RegionCode.US))
        assertFalse(phoneUtil.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, RegionCode.ZZ))

        // Invalid country calling codes.
        var invalidNumber = PhoneNumber(countryCode = 3923, nationalNumber = 2366L)
        assertFalse(phoneUtil.isValidNumberForRegion(invalidNumber, RegionCode.ZZ))
        assertFalse(phoneUtil.isValidNumberForRegion(invalidNumber, RegionCode.UN001))
        invalidNumber = invalidNumber.copy(countryCode = 0)
        assertFalse(phoneUtil.isValidNumberForRegion(invalidNumber, RegionCode.UN001))
        assertFalse(phoneUtil.isValidNumberForRegion(invalidNumber, RegionCode.ZZ))
    }

    @Test
    fun isNotValidNumber() {
        assertFalse(phoneUtil.isValidNumber(US_LOCAL_NUMBER))

        var invalidNumber = PhoneNumber(
            countryCode = 39,
            nationalNumber = 23661830000L,
            italianLeadingZero = true,
        )
        assertFalse(phoneUtil.isValidNumber(invalidNumber))

        invalidNumber = PhoneNumber(countryCode = 44, nationalNumber = 791234567L)
        assertFalse(phoneUtil.isValidNumber(invalidNumber))

        invalidNumber = PhoneNumber(countryCode = 49, nationalNumber = 1234L)
        assertFalse(phoneUtil.isValidNumber(invalidNumber))

        invalidNumber = PhoneNumber(countryCode = 64, nationalNumber = 3316005L)
        assertFalse(phoneUtil.isValidNumber(invalidNumber))

        // Invalid country calling codes.
        invalidNumber = PhoneNumber(countryCode = 3923, nationalNumber = 2366L)
        assertFalse(phoneUtil.isValidNumber(invalidNumber))
        invalidNumber = invalidNumber.copy(countryCode = 0)
        assertFalse(phoneUtil.isValidNumber(invalidNumber))

        assertFalse(phoneUtil.isValidNumber(INTERNATIONAL_TOLL_FREE_TOO_LONG))
    }

    @Test
    fun isPossibleNumber() {
        assertTrue(phoneUtil.isPossibleNumber(US_NUMBER))
        assertTrue(phoneUtil.isPossibleNumber(US_LOCAL_NUMBER))
        assertTrue(phoneUtil.isPossibleNumber(GB_NUMBER))
        assertTrue(phoneUtil.isPossibleNumber(INTERNATIONAL_TOLL_FREE))

        assertTrue(phoneUtil.isPossibleNumber("+1 650 253 0000", RegionCode.US))
        assertTrue(phoneUtil.isPossibleNumber("+1 650 GOO OGLE", RegionCode.US))
        assertTrue(phoneUtil.isPossibleNumber("(650) 253-0000", RegionCode.US))
        assertTrue(phoneUtil.isPossibleNumber("253-0000", RegionCode.US))
        assertTrue(phoneUtil.isPossibleNumber("+1 650 253 0000", RegionCode.GB))
        assertTrue(phoneUtil.isPossibleNumber("+44 20 7031 3000", RegionCode.GB))
        assertTrue(phoneUtil.isPossibleNumber("(020) 7031 300", RegionCode.GB))
        assertTrue(phoneUtil.isPossibleNumber("7031 3000", RegionCode.GB))
        assertTrue(phoneUtil.isPossibleNumber("3331 6005", RegionCode.NZ))
        assertTrue(phoneUtil.isPossibleNumber("+800 1234 5678", RegionCode.UN001))
    }

    @Test
    fun isPossibleNumberForType_DifferentTypeLengths() {
        // We use Argentinian numbers since they have different possible lengths for different types.
        var number = PhoneNumber(countryCode = 54, nationalNumber = 12345L)
        // Too short for any Argentinian number, including fixed-line.
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))

        // 6-digit numbers are okay for fixed-line.
        number = number.copy(nationalNumber = 123456L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        // But too short for mobile.
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        // And too short for toll-free.
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.TOLL_FREE))

        // The same applies to 9-digit numbers.
        number = number.copy(nationalNumber = 123456789L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.TOLL_FREE))

        // 10-digit numbers are universally possible.
        number = number.copy(nationalNumber = 1234567890L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.TOLL_FREE))

        // 11-digit numbers are only possible for mobile numbers. Note we don't require the leading 9,
        // which all mobile numbers start with, and would be required for a valid mobile number.
        number = number.copy(nationalNumber = 12345678901L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.TOLL_FREE))
    }

    @Test
    fun isPossibleNumberForType_LocalOnly() {
        // Here we test a number length which matches a local-only length.
        val number = PhoneNumber(countryCode = 49, nationalNumber = 12L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        // Mobile numbers must be 10 or 11 digits, and there are no local-only lengths.
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
    }

    @Test
    fun isPossibleNumberForType_DataMissingForSizeReasons() {
        // Here we test something where the possible lengths match the possible lengths of the country
        // as a whole, and hence aren't present in the binary for size reasons - this should still work.
        // Local-only number.
        var number = PhoneNumber(countryCode = 55, nationalNumber = 12345678L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))

        number = number.copy(nationalNumber = 1234567890L)
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.UNKNOWN))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
    }

    @Test
    fun isPossibleNumberForType_NumberTypeNotSupportedForRegion() {
        // There are *no* mobile numbers for this region at all, so we return false.
        var number = PhoneNumber(countryCode = 55, nationalNumber = 12345678L)
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        // This matches a fixed-line length though.
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))

        // There are *no* fixed-line OR mobile numbers for this country calling code at all, so we
        // return false for these.
        number = number.copy(countryCode = 979, nationalNumber = 123456789L)
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.MOBILE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE))
        assertFalse(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        assertTrue(phoneUtil.isPossibleNumberForType(number, PhoneNumberType.PREMIUM_RATE))
    }

    @Test
    fun isPossibleNumberWithReason() {
        // National numbers for country calling code +1 that are within 7 to 10 digits are possible.
        assertEquals(ValidationResult.IS_POSSIBLE, phoneUtil.isPossibleNumberWithReason(US_NUMBER))

        assertEquals(ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberWithReason(US_LOCAL_NUMBER))

        assertEquals(ValidationResult.TOO_LONG, phoneUtil.isPossibleNumberWithReason(US_LONG_NUMBER))

        var number = PhoneNumber(countryCode = 0, nationalNumber = 2530000L)
        assertEquals(
            ValidationResult.INVALID_COUNTRY_CODE, phoneUtil.isPossibleNumberWithReason(number))

        number = PhoneNumber(countryCode = 1, nationalNumber = 253000L)
        assertEquals(ValidationResult.TOO_SHORT, phoneUtil.isPossibleNumberWithReason(number))

        number = PhoneNumber(countryCode = 65, nationalNumber = 1234567890L)
        assertEquals(ValidationResult.IS_POSSIBLE, phoneUtil.isPossibleNumberWithReason(number))

        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberWithReason(INTERNATIONAL_TOLL_FREE_TOO_LONG))
    }

    @Test
    fun isPossibleNumberForTypeWithReason_DifferentTypeLengths() {
        // We use Argentinian numbers since they have different possible lengths for different types.
        var number = PhoneNumber(countryCode = 54, nationalNumber = 12345L)
        // Too short for any Argentinian number.
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))

        // 6-digit numbers are okay for fixed-line.
        number = number.copy(nationalNumber = 123456L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        // But too short for mobile.
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        // And too short for toll-free.
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.TOLL_FREE))

        // The same applies to 9-digit numbers.
        number = number.copy(nationalNumber = 123456789L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.TOLL_FREE))

        // 10-digit numbers are universally possible.
        number = number.copy(nationalNumber = 1234567890L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.TOLL_FREE))

        // 11-digit numbers are only possible for mobile numbers. Note we don't require the leading 9,
        // which all mobile numbers start with, and would be required for a valid mobile number.
        number = number.copy(nationalNumber = 12345678901L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.TOLL_FREE))
    }

    @Test
    fun isPossibleNumberForTypeWithReason_LocalOnly() {
        // Here we test a number length which matches a local-only length.
        val number = PhoneNumber(countryCode = 49, nationalNumber = 12L)
        assertEquals(
            ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        // Mobile numbers must be 10 or 11 digits, and there are no local-only lengths.
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
    }

    @Test
    fun isPossibleNumberForTypeWithReason_DataMissingForSizeReasons() {
        // Here we test something where the possible lengths match the possible lengths of the country
        // as a whole, and hence aren't present in the binary for size reasons - this should still work.
        // Local-only number.
        var number = PhoneNumber(countryCode = 55, nationalNumber = 12345678L)
        assertEquals(
            ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))

        // Normal-length number.
        number = number.copy(nationalNumber = 1234567890L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
    }

    @Test
    fun isPossibleNumberForTypeWithReason_NumberTypeNotSupportedForRegion() {
        // There are *no* mobile numbers for this region at all, so we return INVALID_LENGTH.
        var number = PhoneNumber(countryCode = 55, nationalNumber = 12345678L)
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        // This matches a fixed-line length though.
        assertEquals(
            ValidationResult.IS_POSSIBLE_LOCAL_ONLY,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        // This is too short for fixed-line, and no mobile numbers exist.
        number = number.copy(countryCode = 55, nationalNumber = 1234567L)
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))

        // This is too short for mobile, and no fixed-line numbers exist.
        number = number.copy(countryCode = 882, nationalNumber = 1234567L)
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))

        // There are *no* fixed-line OR mobile numbers for this country calling code at all, so we
        // return INVALID_LENGTH.
        number = number.copy(countryCode = 979, nationalNumber = 123456789L)
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.PREMIUM_RATE))
    }

    @Test
    fun isPossibleNumberForTypeWithReason_FixedLineOrMobile() {
        // For FIXED_LINE_OR_MOBILE, a number should be considered valid if it matches the possible
        // lengths for mobile *or* fixed-line numbers.
        var number = PhoneNumber(countryCode = 290, nationalNumber = 1234L)
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))

        number = number.copy(nationalNumber = 12345L)
        assertEquals(
            ValidationResult.TOO_SHORT,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.INVALID_LENGTH,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))

        number = number.copy(nationalNumber = 123456L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))

        number = number.copy(nationalNumber = 1234567L)
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.MOBILE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))

        // 8-digit numbers are possible for toll-free and premium-rate numbers only.
        number = number.copy(nationalNumber = 12345678L)
        assertEquals(
            ValidationResult.IS_POSSIBLE,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.TOLL_FREE))
        assertEquals(
            ValidationResult.TOO_LONG,
            phoneUtil.isPossibleNumberForTypeWithReason(number, PhoneNumberType.FIXED_LINE_OR_MOBILE))
    }

    @Test
    fun isNotPossibleNumber() {
        assertFalse(phoneUtil.isPossibleNumber(US_LONG_NUMBER))
        assertFalse(phoneUtil.isPossibleNumber(INTERNATIONAL_TOLL_FREE_TOO_LONG))

        var number = PhoneNumber(countryCode = 1, nationalNumber = 253000L)
        assertFalse(phoneUtil.isPossibleNumber(number))

        number = PhoneNumber(countryCode = 44, nationalNumber = 300L)
        assertFalse(phoneUtil.isPossibleNumber(number))
        assertFalse(phoneUtil.isPossibleNumber("+1 650 253 00000", RegionCode.US))
        assertFalse(phoneUtil.isPossibleNumber("(650) 253-00000", RegionCode.US))
        assertFalse(phoneUtil.isPossibleNumber("I want a Pizza", RegionCode.US))
        assertFalse(phoneUtil.isPossibleNumber("253-000", RegionCode.US))
        assertFalse(phoneUtil.isPossibleNumber("1 3000", RegionCode.GB))
        assertFalse(phoneUtil.isPossibleNumber("+44 300", RegionCode.GB))
        assertFalse(phoneUtil.isPossibleNumber("+800 1234 5678 9", RegionCode.UN001))
    }

    @Test
    fun truncateTooLongNumber() {
        // Upstream truncates the number in place and returns whether it succeeded; the port
        // returns the truncated number, or null where upstream returns false. Where upstream
        // checks that the argument was not modified, the returned number is checked instead.
        // GB number 080 1234 5678, but entered with 4 extra digits at the end.
        var tooLongNumber = PhoneNumber(countryCode = 44, nationalNumber = 80123456780123L)
        var validNumber = PhoneNumber(countryCode = 44, nationalNumber = 8012345678L)
        assertEquals(validNumber, phoneUtil.truncateTooLongNumber(tooLongNumber))

        // IT number 022 3456 7890, but entered with 3 extra digits at the end.
        tooLongNumber = PhoneNumber(countryCode = 39, nationalNumber = 2234567890123L, italianLeadingZero = true)
        validNumber = PhoneNumber(countryCode = 39, nationalNumber = 2234567890L, italianLeadingZero = true)
        assertEquals(validNumber, phoneUtil.truncateTooLongNumber(tooLongNumber))

        // US number 650-253-0000, but entered with one additional digit at the end.
        tooLongNumber = US_LONG_NUMBER.copy()
        assertEquals(US_NUMBER, phoneUtil.truncateTooLongNumber(tooLongNumber))

        tooLongNumber = INTERNATIONAL_TOLL_FREE_TOO_LONG.copy()
        assertEquals(INTERNATIONAL_TOLL_FREE, phoneUtil.truncateTooLongNumber(tooLongNumber))

        // Tests what happens when a valid number is passed in.
        val validNumberCopy = validNumber.copy()
        // Tests the number is not modified.
        assertEquals(validNumberCopy, phoneUtil.truncateTooLongNumber(validNumber))

        // Tests what happens when a number with invalid prefix is passed in.
        // The test metadata says US numbers cannot have prefix 240.
        val numberWithInvalidPrefix = PhoneNumber(countryCode = 1, nationalNumber = 2401234567L)
        val invalidNumberCopy = numberWithInvalidPrefix.copy()
        assertNull(phoneUtil.truncateTooLongNumber(numberWithInvalidPrefix))
        // Tests the number is not modified.
        assertEquals(invalidNumberCopy, numberWithInvalidPrefix)

        // Tests what happens when a too short number is passed in.
        val tooShortNumber = PhoneNumber(countryCode = 1, nationalNumber = 1234L)
        val tooShortNumberCopy = tooShortNumber.copy()
        assertNull(phoneUtil.truncateTooLongNumber(tooShortNumber))
        // Tests the number is not modified.
        assertEquals(tooShortNumberCopy, tooShortNumber)
    }
}

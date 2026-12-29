package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.PhoneNumberType.FIXED_LINE
import net.momsplate.kmpphonenumber.PhoneNumberType.FIXED_LINE_OR_MOBILE
import net.momsplate.kmpphonenumber.PhoneNumberType.MOBILE
import net.momsplate.kmpphonenumber.PhoneNumberType.PERSONAL_NUMBER
import net.momsplate.kmpphonenumber.PhoneNumberType.PREMIUM_RATE
import net.momsplate.kmpphonenumber.PhoneNumberType.SHARED_COST
import net.momsplate.kmpphonenumber.PhoneNumberType.TOLL_FREE
import net.momsplate.kmpphonenumber.PhoneNumberType.UNKNOWN
import net.momsplate.kmpphonenumber.PhoneNumberType.VOICEMAIL
import net.momsplate.kmpphonenumber.PhoneNumberType.VOIP
import net.momsplate.kmpphonenumber.TestNumbers.AR_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.AR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.AU_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.BS_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.BS_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.DE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.GB_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.GB_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE_TOO_LONG
import net.momsplate.kmpphonenumber.TestNumbers.IT_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.IT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE1
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE2
import net.momsplate.kmpphonenumber.TestNumbers.MX_NUMBER1
import net.momsplate.kmpphonenumber.TestNumbers.NZ_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.SG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.UNIVERSAL_PREMIUM_RATE
import net.momsplate.kmpphonenumber.TestNumbers.US_LOCAL_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_LONG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_PREMIUM
import net.momsplate.kmpphonenumber.TestNumbers.US_SHORT_BY_ONE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_TOLLFREE
import net.momsplate.kmpphonenumber.ValidationResult.INVALID_COUNTRY_CODE
import net.momsplate.kmpphonenumber.ValidationResult.INVALID_LENGTH
import net.momsplate.kmpphonenumber.ValidationResult.IS_POSSIBLE
import net.momsplate.kmpphonenumber.ValidationResult.IS_POSSIBLE_LOCAL_ONLY
import net.momsplate.kmpphonenumber.ValidationResult.TOO_LONG
import net.momsplate.kmpphonenumber.ValidationResult.TOO_SHORT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Validity, possibility, number types, regions and matching against upstream's test metadata;
 * cases and expected values are upstream's.
 */
class PhoneNumberUtilValidationTest {
    private val util = testUtil

    @Test
    fun supportedRegionsAndCallingCodes() {
        assertTrue(util.supportedRegions.isNotEmpty())
        assertFalse("001" in util.supportedRegions)
        assertTrue(util.supportedGlobalNetworkCallingCodes.isNotEmpty())
        for (callingCode in util.supportedGlobalNetworkCallingCodes) {
            assertTrue(callingCode > 0)
            assertEquals("001", util.getRegionCodeForCountryCode(callingCode))
        }
        for (callingCode in util.supportedCallingCodes) {
            assertTrue(callingCode > 0)
            assertNotNull(util.getRegionCodeForCountryCode(callingCode))
        }
        assertTrue(util.supportedCallingCodes.size > util.supportedGlobalNetworkCallingCodes.size)
        assertTrue(979 in util.supportedCallingCodes)
    }

    @Test
    fun getSupportedTypes() {
        assertTrue(FIXED_LINE in util.getSupportedTypesForRegion("BR"))
        // Mobile is marked as not available for Brazil in the test metadata.
        assertFalse(MOBILE in util.getSupportedTypesForRegion("BR"))
        assertFalse(UNKNOWN in util.getSupportedTypesForRegion("BR"))
        // In the US fixed-line and mobile numbers have the same pattern; both are reported.
        assertTrue(FIXED_LINE in util.getSupportedTypesForRegion("US"))
        assertTrue(MOBILE in util.getSupportedTypesForRegion("US"))
        assertFalse(FIXED_LINE_OR_MOBILE in util.getSupportedTypesForRegion("US"))
        assertTrue(util.getSupportedTypesForRegion("ZZ").isEmpty())
        assertTrue(util.getSupportedTypesForRegion(null).isEmpty())

        assertTrue(util.getSupportedTypesForNonGeoEntity(999).isEmpty())
        val typesFor979 = util.getSupportedTypesForNonGeoEntity(979)
        assertTrue(PREMIUM_RATE in typesFor979)
        assertFalse(MOBILE in typesFor979)
        assertFalse(UNKNOWN in typesFor979)
    }

    @Test
    fun metadataLookups() {
        assertNull(util.getMetadataForRegion("001"))
        assertNull(util.getMetadataForRegion("ZZ"))
        assertNull(util.getMetadataForRegion(null))
        assertNull(util.getMetadataForNonGeographicalRegion(1))
        assertEquals("US", util.getMetadataForRegion("US")?.id)
        assertEquals(800, util.getMetadataForNonGeographicalRegion(800)?.countryCode)
        assertEquals(800, util.getMetadataForRegionOrCallingCode(800, "001")?.countryCode)
        assertEquals("DE", util.getMetadataForRegionOrCallingCode(49, "DE")?.id)
    }

    @Test
    fun isNumberGeographical() {
        assertFalse(util.isNumberGeographical(BS_MOBILE))
        assertTrue(util.isNumberGeographical(AU_NUMBER))
        assertFalse(util.isNumberGeographical(INTERNATIONAL_TOLL_FREE))
        // Mobile numbers in Argentina and Mexico are geographical.
        assertTrue(util.isNumberGeographical(AR_MOBILE))
        assertTrue(util.isNumberGeographical(MX_MOBILE1))
        assertTrue(util.isNumberGeographical(MX_MOBILE2))
    }

    @Test
    fun getLengthOfGeographicalAreaCode() {
        assertEquals(3, util.getLengthOfGeographicalAreaCode(US_NUMBER))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(US_TOLLFREE))
        assertEquals(2, util.getLengthOfGeographicalAreaCode(GB_NUMBER))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(GB_MOBILE))
        assertEquals(2, util.getLengthOfGeographicalAreaCode(AR_NUMBER))
        assertEquals(3, util.getLengthOfGeographicalAreaCode(AR_MOBILE))
        assertEquals(1, util.getLengthOfGeographicalAreaCode(AU_NUMBER))
        assertEquals(2, util.getLengthOfGeographicalAreaCode(IT_NUMBER))
        assertEquals(2, util.getLengthOfGeographicalAreaCode(MX_NUMBER1))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(SG_NUMBER))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(US_SHORT_BY_ONE_NUMBER))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(INTERNATIONAL_TOLL_FREE))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(PhoneNumber(86, 18912341234L)))
    }

    @Test
    fun getLengthOfNationalDestinationCode() {
        assertEquals(3, util.getLengthOfNationalDestinationCode(US_NUMBER))
        assertEquals(3, util.getLengthOfNationalDestinationCode(US_TOLLFREE))
        assertEquals(2, util.getLengthOfNationalDestinationCode(GB_NUMBER))
        assertEquals(4, util.getLengthOfNationalDestinationCode(GB_MOBILE))
        assertEquals(2, util.getLengthOfNationalDestinationCode(AR_NUMBER))
        // The mobile token 9 counts towards the destination code.
        assertEquals(3, util.getLengthOfNationalDestinationCode(AR_MOBILE))
        assertEquals(1, util.getLengthOfNationalDestinationCode(AU_NUMBER))
        assertEquals(4, util.getLengthOfNationalDestinationCode(SG_NUMBER))
        assertEquals(0, util.getLengthOfNationalDestinationCode(US_SHORT_BY_ONE_NUMBER))
        assertEquals(0, util.getLengthOfNationalDestinationCode(PhoneNumber(123, 6502530000L)))
        assertEquals(4, util.getLengthOfNationalDestinationCode(INTERNATIONAL_TOLL_FREE))
        assertEquals(3, util.getLengthOfNationalDestinationCode(PhoneNumber(86, 18912341234L)))
        // The extension does not take part.
        assertEquals(3, util.getLengthOfNationalDestinationCode(US_NUMBER.copy(extension = "1234")))
    }

    @Test
    fun getCountryMobileToken() {
        assertEquals("9", PhoneNumberUtil.getCountryMobileToken(assertNotNull(util.getCountryCodeForRegion("AR"))))
        assertNull(PhoneNumberUtil.getCountryMobileToken(assertNotNull(util.getCountryCodeForRegion("SE"))))
    }

    @Test
    fun getNationalSignificantNumber() {
        assertEquals("6502530000", util.getNationalSignificantNumber(US_NUMBER))
        assertEquals("345678901", util.getNationalSignificantNumber(IT_MOBILE))
        assertEquals("0236618300", util.getNationalSignificantNumber(IT_NUMBER))
        assertEquals("12345678", util.getNationalSignificantNumber(INTERNATIONAL_TOLL_FREE))
        assertEquals("00650", util.getNationalSignificantNumber(PhoneNumber(1, 650L, italianLeadingZero = true, numberOfLeadingZeros = 2)))
        assertEquals("650", util.getNationalSignificantNumber(PhoneNumber(1, 650L, italianLeadingZero = true, numberOfLeadingZeros = -3)))
        assertEquals("00000000001", util.getNationalSignificantNumber(PhoneNumber(1, 1L, italianLeadingZero = true, numberOfLeadingZeros = 5000)))
    }

    @Test
    fun getExampleNumber() {
        assertEquals(DE_NUMBER, util.getExampleNumber("DE"))
        assertEquals(DE_NUMBER, util.getExampleNumberForType("DE", FIXED_LINE))
        assertEquals(DE_NUMBER, util.getExampleNumberForType("DE", FIXED_LINE_OR_MOBILE))
        assertNotNull(util.getExampleNumberForType("US", FIXED_LINE))
        assertNotNull(util.getExampleNumberForType("US", MOBILE))
        assertNull(util.getExampleNumberForType("US", VOICEMAIL))
        assertNull(util.getExampleNumberForType("CS", MOBILE))
        assertNull(util.getExampleNumber("001"))
        assertNull(util.getExampleNumber(null))

        assertNull(util.getInvalidExampleNumber("001"))
        assertNull(util.getInvalidExampleNumber("CS"))
        val usInvalidNumber = assertNotNull(util.getInvalidExampleNumber("US"))
        assertEquals(1, usInvalidNumber.countryCode)
        assertFalse(usInvalidNumber.nationalNumber == 0L)
        assertFalse(util.isValidNumber(usInvalidNumber))

        assertEquals(INTERNATIONAL_TOLL_FREE, util.getExampleNumberForNonGeoEntity(800))
        assertEquals(UNIVERSAL_PREMIUM_RATE, util.getExampleNumberForNonGeoEntity(979))
        assertNull(util.getExampleNumberForNonGeoEntity(1))

        assertNotNull(util.getExampleNumberForType(FIXED_LINE))
        assertNotNull(util.getExampleNumberForType(MOBILE))
        assertNotNull(util.getExampleNumberForType(PREMIUM_RATE))
    }

    @Test
    fun getNumberType() {
        for (number in listOf(US_PREMIUM, PhoneNumber(39, 892123L), PhoneNumber(44, 9187654321L), PhoneNumber(49, 9001654321L), PhoneNumber(49, 90091234567L), UNIVERSAL_PREMIUM_RATE)) {
            assertEquals(PREMIUM_RATE, util.getNumberType(number), number.toString())
        }
        for (number in listOf(PhoneNumber(1, 8881234567L), PhoneNumber(39, 803123L), PhoneNumber(44, 8012345678L), PhoneNumber(49, 8001234567L), INTERNATIONAL_TOLL_FREE)) {
            assertEquals(TOLL_FREE, util.getNumberType(number), number.toString())
        }
        for (number in listOf(BS_MOBILE, GB_MOBILE, IT_MOBILE, AR_MOBILE, PhoneNumber(49, 15123456789L))) {
            assertEquals(MOBILE, util.getNumberType(number), number.toString())
        }
        for (number in listOf(BS_NUMBER, IT_NUMBER, GB_NUMBER, DE_NUMBER)) {
            assertEquals(FIXED_LINE, util.getNumberType(number), number.toString())
        }
        assertEquals(FIXED_LINE_OR_MOBILE, util.getNumberType(US_NUMBER))
        assertEquals(FIXED_LINE_OR_MOBILE, util.getNumberType(PhoneNumber(54, 1987654321L)))
        assertEquals(SHARED_COST, util.getNumberType(PhoneNumber(44, 8431231234L)))
        assertEquals(VOIP, util.getNumberType(PhoneNumber(44, 5631231234L)))
        assertEquals(PERSONAL_NUMBER, util.getNumberType(PhoneNumber(44, 7031231234L)))
        assertEquals(UNKNOWN, util.getNumberType(US_LOCAL_NUMBER))
    }

    @Test
    fun isValidNumber() {
        assertTrue(util.isValidNumber(US_NUMBER))
        assertTrue(util.isValidNumber(IT_NUMBER))
        assertTrue(util.isValidNumber(GB_MOBILE))
        assertTrue(util.isValidNumber(INTERNATIONAL_TOLL_FREE))
        assertTrue(util.isValidNumber(UNIVERSAL_PREMIUM_RATE))
        assertTrue(util.isValidNumber(PhoneNumber(64, 21387835L)))
    }

    @Test
    fun isValidForRegion() {
        // A valid number for the Bahamas is not valid for the US, which shares its calling code.
        assertTrue(util.isValidNumber(BS_NUMBER))
        assertTrue(util.isValidNumberForRegion(BS_NUMBER, "BS"))
        assertFalse(util.isValidNumberForRegion(BS_NUMBER, "US"))
        // The Bahamas area code with an invalid exchange.
        assertFalse(util.isValidNumber(PhoneNumber(1, 2421232345L)))

        // La Mayotte and Réunion share calling code 262.
        var reNumber = PhoneNumber(262, 262123456L)
        assertTrue(util.isValidNumber(reNumber))
        assertTrue(util.isValidNumberForRegion(reNumber, "RE"))
        assertFalse(util.isValidNumberForRegion(reNumber, "YT"))
        reNumber = PhoneNumber(262, 269601234L)
        assertTrue(util.isValidNumberForRegion(reNumber, "YT"))
        assertFalse(util.isValidNumberForRegion(reNumber, "RE"))
        // Matches the leading digits of Mayotte, but is not valid there.
        reNumber = PhoneNumber(262, 269123456L)
        assertFalse(util.isValidNumberForRegion(reNumber, "YT"))
        assertFalse(util.isValidNumberForRegion(reNumber, "RE"))
        assertFalse(util.isValidNumber(reNumber))
        assertEquals("YT", util.getRegionCodeForNumber(reNumber))
        // Valid in both places.
        reNumber = PhoneNumber(262, 800123456L)
        assertTrue(util.isValidNumberForRegion(reNumber, "YT"))
        assertTrue(util.isValidNumberForRegion(reNumber, "RE"))

        assertTrue(util.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, "001"))
        assertFalse(util.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, "US"))
        assertFalse(util.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, "ZZ"))
        assertFalse(util.isValidNumberForRegion(INTERNATIONAL_TOLL_FREE, null))

        // Invalid country calling codes.
        assertFalse(util.isValidNumberForRegion(PhoneNumber(3923, 2366L), "ZZ"))
        assertFalse(util.isValidNumberForRegion(PhoneNumber(3923, 2366L), "001"))
        assertFalse(util.isValidNumberForRegion(PhoneNumber(0, 2366L), "001"))
        assertFalse(util.isValidNumberForRegion(PhoneNumber(0, 2366L), "ZZ"))
    }

    @Test
    fun isNotValidNumber() {
        assertFalse(util.isValidNumber(US_LOCAL_NUMBER))
        assertFalse(util.isValidNumber(PhoneNumber(39, 23661830000L, italianLeadingZero = true)))
        assertFalse(util.isValidNumber(PhoneNumber(44, 791234567L)))
        assertFalse(util.isValidNumber(PhoneNumber(49, 1234L)))
        assertFalse(util.isValidNumber(PhoneNumber(64, 3316005L)))
        assertFalse(util.isValidNumber(PhoneNumber(3923, 2366L)))
        assertFalse(util.isValidNumber(PhoneNumber(0, 2366L)))
        assertFalse(util.isValidNumber(INTERNATIONAL_TOLL_FREE_TOO_LONG))
    }

    @Test
    fun regionAndCountryCodeLookups() {
        assertEquals("US", util.getRegionCodeForCountryCode(1))
        assertEquals("GB", util.getRegionCodeForCountryCode(44))
        assertEquals("DE", util.getRegionCodeForCountryCode(49))
        assertEquals("001", util.getRegionCodeForCountryCode(800))
        assertEquals("001", util.getRegionCodeForCountryCode(979))
        assertNull(util.getRegionCodeForCountryCode(0))
        assertNull(util.getRegionCodeForCountryCode(3923))

        assertEquals("BS", util.getRegionCodeForNumber(BS_NUMBER))
        assertEquals("US", util.getRegionCodeForNumber(US_NUMBER))
        assertEquals("GB", util.getRegionCodeForNumber(GB_MOBILE))
        assertEquals("001", util.getRegionCodeForNumber(INTERNATIONAL_TOLL_FREE))
        assertEquals("001", util.getRegionCodeForNumber(UNIVERSAL_PREMIUM_RATE))
        assertNull(util.getRegionCodeForNumber(PhoneNumber(3923, 2366L)))
        assertNull(util.getRegionCodeForNumber(US_LOCAL_NUMBER))

        val regionCodesForNanpa = util.getRegionCodesForCountryCode(1)
        assertEquals("US", regionCodesForNanpa.first())
        assertTrue("BS" in regionCodesForNanpa)
        assertTrue("GB" in util.getRegionCodesForCountryCode(44))
        assertTrue("DE" in util.getRegionCodesForCountryCode(49))
        assertEquals(listOf("001"), util.getRegionCodesForCountryCode(800))
        assertTrue(util.getRegionCodesForCountryCode(-1).isEmpty())

        assertEquals(1, util.getCountryCodeForRegion("US"))
        assertEquals(64, util.getCountryCodeForRegion("NZ"))
        assertNull(util.getCountryCodeForRegion(null))
        assertNull(util.getCountryCodeForRegion("ZZ"))
        assertNull(util.getCountryCodeForRegion("001"))
        assertNull(util.getCountryCodeForRegion("CS"))
        assertEquals(64, util.getCountryCodeForValidRegion("NZ"))
    }

    @Test
    fun getNationalDialingPrefixForRegion() {
        assertEquals("1", util.getNddPrefixForRegion("US", false))
        assertEquals("1", util.getNddPrefixForRegion("BS", false))
        assertEquals("0", util.getNddPrefixForRegion("NZ", false))
        assertEquals("0~0", util.getNddPrefixForRegion("AO", false))
        assertEquals("00", util.getNddPrefixForRegion("AO", true))
        assertNull(util.getNddPrefixForRegion(null, false))
        assertNull(util.getNddPrefixForRegion("ZZ", false))
        assertNull(util.getNddPrefixForRegion("001", false))
        assertNull(util.getNddPrefixForRegion("CS", false))
    }

    @Test
    fun isNANPACountry() {
        assertTrue(util.isNANPACountry("US"))
        assertTrue(util.isNANPACountry("BS"))
        assertFalse(util.isNANPACountry("DE"))
        assertFalse(util.isNANPACountry("ZZ"))
        assertFalse(util.isNANPACountry("001"))
        assertFalse(util.isNANPACountry(null))
    }

    @Test
    fun isPossibleNumber() {
        assertTrue(util.isPossibleNumber(US_NUMBER))
        assertTrue(util.isPossibleNumber(US_LOCAL_NUMBER))
        assertTrue(util.isPossibleNumber(GB_NUMBER))
        assertTrue(util.isPossibleNumber(INTERNATIONAL_TOLL_FREE))

        assertTrue(util.isPossibleNumber("+1 650 253 0000", "US"))
        assertTrue(util.isPossibleNumber("+1 650 GOO OGLE", "US"))
        assertTrue(util.isPossibleNumber("(650) 253-0000", "US"))
        assertTrue(util.isPossibleNumber("253-0000", "US"))
        assertTrue(util.isPossibleNumber("+1 650 253 0000", "GB"))
        assertTrue(util.isPossibleNumber("+44 20 7031 3000", "GB"))
        assertTrue(util.isPossibleNumber("(020) 7031 300", "GB"))
        assertTrue(util.isPossibleNumber("7031 3000", "GB"))
        assertTrue(util.isPossibleNumber("3331 6005", "NZ"))
        assertTrue(util.isPossibleNumber("+800 1234 5678", "001"))
        assertTrue(util.isPossibleNumber("+800 1234 5678", null))
    }

    @Test
    fun isNotPossibleNumber() {
        assertFalse(util.isPossibleNumber(US_LONG_NUMBER))
        assertFalse(util.isPossibleNumber(INTERNATIONAL_TOLL_FREE_TOO_LONG))
        assertFalse(util.isPossibleNumber(PhoneNumber(1, 253000L)))
        assertFalse(util.isPossibleNumber(PhoneNumber(44, 300L)))
        assertFalse(util.isPossibleNumber("+1 650 253 00000", "US"))
        assertFalse(util.isPossibleNumber("(650) 253-00000", "US"))
        assertFalse(util.isPossibleNumber("I want a Pizza", "US"))
        assertFalse(util.isPossibleNumber("253-000", "US"))
        assertFalse(util.isPossibleNumber("1 3000", "GB"))
        assertFalse(util.isPossibleNumber("+44 300", "GB"))
        assertFalse(util.isPossibleNumber("+800 1234 5678 9", "001"))
        assertFalse(util.isPossibleNumber("253-0000", null))
    }

    @Test
    fun isPossibleNumberWithReason() {
        assertEquals(IS_POSSIBLE, util.isPossibleNumberWithReason(US_NUMBER))
        assertEquals(IS_POSSIBLE_LOCAL_ONLY, util.isPossibleNumberWithReason(US_LOCAL_NUMBER))
        assertEquals(TOO_LONG, util.isPossibleNumberWithReason(US_LONG_NUMBER))
        assertEquals(INVALID_COUNTRY_CODE, util.isPossibleNumberWithReason(PhoneNumber(0, 2530000L)))
        assertEquals(TOO_SHORT, util.isPossibleNumberWithReason(PhoneNumber(1, 253000L)))
        assertEquals(IS_POSSIBLE, util.isPossibleNumberWithReason(PhoneNumber(65, 1234567890L)))
        assertEquals(TOO_LONG, util.isPossibleNumberWithReason(INTERNATIONAL_TOLL_FREE_TOO_LONG))
    }

    @Test
    fun isPossibleNumberForTypeWithReasonFixedLineOrMobile() {
        // For FIXED_LINE_OR_MOBILE, a number is possible if it has a possible length for either.
        var number = PhoneNumber(290, 1234L)
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
        assertFalse(util.isPossibleNumberForType(number, FIXED_LINE))
        assertTrue(util.isPossibleNumberForType(number, MOBILE))

        number = PhoneNumber(290, 12345L)
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))

        number = PhoneNumber(290, 123456L)
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))

        number = PhoneNumber(290, 1234567L)
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))

        // 8-digit numbers are possible for toll free, but not for either of the two.
        number = PhoneNumber(290, 12345678L)
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, TOLL_FREE))
        assertEquals(TOO_LONG, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
    }

    @Test
    fun isPossibleNumberForTypeWithReasonNumberTypeNotSupportedForRegion() {
        // Brazil has no mobile numbers at all in the test metadata.
        var number = PhoneNumber(55, 12345678L)
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertFalse(util.isPossibleNumberForType(number, MOBILE))
        // This matches a fixed-line length though.
        assertEquals(IS_POSSIBLE_LOCAL_ONLY, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
        assertTrue(util.isPossibleNumberForType(number, FIXED_LINE_OR_MOBILE))
        // Too short for fixed-line, and no mobile numbers exist.
        number = PhoneNumber(55, 1234567L)
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))

        // Too short for mobile, and no fixed-line numbers exist.
        number = PhoneNumber(882, 1234567L)
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(TOO_SHORT, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))

        // Neither fixed-line nor mobile numbers exist for this calling code.
        number = PhoneNumber(979, 123456789L)
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, MOBILE))
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE))
        assertEquals(INVALID_LENGTH, util.isPossibleNumberForTypeWithReason(number, FIXED_LINE_OR_MOBILE))
        assertEquals(IS_POSSIBLE, util.isPossibleNumberForTypeWithReason(number, PREMIUM_RATE))

        assertEquals(INVALID_COUNTRY_CODE, util.isPossibleNumberForTypeWithReason(PhoneNumber(0, 12345678L), MOBILE))
    }

    @Test
    fun truncateTooLongNumber() {
        // GB number 080 1234 5678 with four extra digits.
        assertEquals(PhoneNumber(44, 8012345678L), util.truncateTooLongNumber(PhoneNumber(44, 80123456780123L)))
        // IT number 022 3456 7890 with three extra digits.
        assertEquals(
            PhoneNumber(39, 2234567890L, italianLeadingZero = true),
            util.truncateTooLongNumber(PhoneNumber(39, 2234567890123L, italianLeadingZero = true)),
        )
        assertEquals(US_NUMBER, util.truncateTooLongNumber(US_LONG_NUMBER))
        assertEquals(INTERNATIONAL_TOLL_FREE, util.truncateTooLongNumber(INTERNATIONAL_TOLL_FREE_TOO_LONG))
        // A valid number is returned as it is.
        assertSame(GB_NUMBER, util.truncateTooLongNumber(GB_NUMBER))
        // No valid number can be made of these.
        assertNull(util.truncateTooLongNumber(PhoneNumber(1, 2401234567L)))
        assertNull(util.truncateTooLongNumber(PhoneNumber(1, 1234L)))
        // Fields other than the national number are kept.
        assertEquals(US_NUMBER.copy(extension = "12"), util.truncateTooLongNumber(US_LONG_NUMBER.copy(extension = "12")))
    }

    @Test
    fun canBeInternationallyDialed() {
        // US toll-free numbers are marked as not internationally dialable in the test metadata.
        assertFalse(util.canBeInternationallyDialed(US_TOLLFREE))
        assertTrue(util.canBeInternationallyDialed(US_NUMBER))
        // Invalid numbers are assumed to be dialable.
        assertTrue(util.canBeInternationallyDialed(US_LOCAL_NUMBER))
        assertTrue(util.canBeInternationallyDialed(NZ_NUMBER))
        assertTrue(util.canBeInternationallyDialed(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun isAlphaNumber() {
        assertTrue(util.isAlphaNumber("1800 six-flags"))
        assertTrue(util.isAlphaNumber("1800 six-flags ext. 1234"))
        assertTrue(util.isAlphaNumber("+800 six-flags"))
        assertTrue(util.isAlphaNumber("180 six-flags"))
        assertFalse(util.isAlphaNumber("1800 123-1234"))
        assertFalse(util.isAlphaNumber("1 six-flags"))
        assertFalse(util.isAlphaNumber("18 six-flags"))
        assertFalse(util.isAlphaNumber("1800 123-1234 extension: 1234"))
        assertFalse(util.isAlphaNumber("+800 1234-1234"))
        assertFalse(util.isAlphaNumber("1800 six-flags" + " ".repeat(250)))
    }

    @Test
    fun isMobileNumberPortableRegion() {
        assertTrue(util.isMobileNumberPortableRegion("US"))
        assertTrue(util.isMobileNumberPortableRegion("GB"))
        assertFalse(util.isMobileNumberPortableRegion("AE"))
        assertFalse(util.isMobileNumberPortableRegion("BS"))
        assertFalse(util.isMobileNumberPortableRegion("ZZ"))
        assertFalse(util.isMobileNumberPortableRegion(null))
    }

    @Test
    fun isNumberMatchMatches() {
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331 6005", "+64 03 331 6005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+800 1234 5678", "+80012345678"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 03 331-6005", "+64 03331 6005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+643 331-6005", "+64033316005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+643 331-6005", "+6433316005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331-6005", "+6433316005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331-6005", "tel:+64-3-331-6005;isub=123"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+1800 siX-Flags", "+1 800 7493 5247"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331-6005 extn 1234", "+6433316005#1234"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331-6005 ext. 1234", "+6433316005;1234"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+7 423 202-25-11 ext 100", "+7 4232022511 \u0434\u043E\u0431. 100"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(NZ_NUMBER, "+6403 331 6005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(NZ_NUMBER.copy(extension = "3456"), "+643 331 6005 ext 3456"))
        // An empty extension counts as none.
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(NZ_NUMBER.copy(extension = ""), "+6403 331 6005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(NZ_NUMBER.copy(extension = ""), NZ_NUMBER))
    }

    @Test
    fun isNumberMatchAndLeadingZeros() {
        val nzNumber = PhoneNumber(64, 33316005L)
        // Different numbers of leading zeros are a short match.
        assertEquals(
            MatchType.SHORT_NSN_MATCH,
            util.isNumberMatch(nzNumber.copy(italianLeadingZero = true), nzNumber.copy(italianLeadingZero = true, numberOfLeadingZeros = 2)),
        )
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch(nzNumber, nzNumber.copy(italianLeadingZero = true)))
        // The number of leading zeros only counts when there is a leading zero.
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(nzNumber, nzNumber.copy(numberOfLeadingZeros = 10)))
    }

    @Test
    fun isNumberMatchIgnoresSomeFields() {
        val brNumberOne = PhoneNumber(
            55,
            3121286979L,
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
            preferredDomesticCarrierCode = "12",
            rawInput = "012 3121286979",
        )
        val brNumberTwo = PhoneNumber(
            55,
            3121286979L,
            countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY,
            preferredDomesticCarrierCode = "14",
            rawInput = "143121286979",
        )
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(brNumberOne, brNumberTwo))
    }

    @Test
    fun isNumberMatchNonMatches() {
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("03 331 6005", "03 331 6006"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+800 1234 5678", "+1 800 1234 5678"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331-6005", "+16433316005"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331-6005", "+6133316005"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331-6005 extn 1234", "0116433316005#1235"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331-6005 extn 1234", "tel:+64-3-331-6005;ext=1235"))
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331-6005 ext.1235", "3 331 6005#1234"))
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch("4", "3 331 6043"))
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch("+43", "+64 3 331 6005"))
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch("+43", "64 3 331 6005"))
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch("Dog", "64 3 331 6005"))
    }

    @Test
    fun isNumberMatchNsnMatches() {
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "03 331 6005"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "tel:03-331-6005;isub=1234;phone-context=abc.nz"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch(NZ_NUMBER, "03 331 6005"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch(NZ_NUMBER, "(64-3) 331 6005"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch(US_NUMBER, "1-650-253-0000"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch(US_NUMBER, "6502530000"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("+1 650-253 0000", "1 650 253 0000"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("1 650-253 0000", "1 650 253 0000"))
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("1 650-253 0000", "+1 650 253 0000"))
        // The first number has a calling code under which the second cannot be parsed.
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch(PhoneNumber(41, 6502530000L), "1-650-253-0000"))
    }

    @Test
    fun isNumberMatchShortNsnMatches() {
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "tel:331-6005;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "tel:331-6005;isub=1234;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "tel:331-6005;isub=1234;phone-context=abc.nz;a=%A1"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("3 331-6005", "03 331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("3 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("3 331-6005", "tel:331-6005;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("3 331-6005", "+64 331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("03 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("1 234 345 6789", "345 6789"))
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+1 (234) 345 6789", "345 6789"))
        // One has an extension, the other does not.
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "3 331 6005#1234"))
        assertEquals(
            MatchType.SHORT_NSN_MATCH,
            util.isNumberMatch(PhoneNumber(39, 1234L, italianLeadingZero = true), PhoneNumber(39, 1234L)),
        )
        assertEquals(
            MatchType.SHORT_NSN_MATCH,
            util.isNumberMatch(PhoneNumber(39, 1234L, extension = "1234"), PhoneNumber(39, 1234L, extension = "")),
        )
    }
}

/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.NumberParseException
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberFormat
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.TestNumbers.AR_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.AR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.AU_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.BS_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.DE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.GB_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.GB_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.IT_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.IT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE1
import net.momsplate.kmpphonenumber.TestNumbers.MX_MOBILE2
import net.momsplate.kmpphonenumber.TestNumbers.MX_NUMBER1
import net.momsplate.kmpphonenumber.TestNumbers.NZ_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.SG_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.UNIVERSAL_PREMIUM_RATE
import net.momsplate.kmpphonenumber.TestNumbers.UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT
import net.momsplate.kmpphonenumber.TestNumbers.US_LOCAL_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_SHORT_BY_ONE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_TOLLFREE
import net.momsplate.kmpphonenumber.internal.PhoneNumberBuilder
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import net.momsplate.kmpphonenumber.phoneMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream's `PhoneNumberUtilTest`: number structure, example numbers, normalization and the parsing helpers.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamMiscTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun isNumberGeographical() {
        assertFalse(phoneUtil.isNumberGeographical(BS_MOBILE))  // Bahamas, mobile phone number.
        assertTrue(phoneUtil.isNumberGeographical(AU_NUMBER))  // Australian fixed line number.
        assertFalse(phoneUtil.isNumberGeographical(INTERNATIONAL_TOLL_FREE))  // International toll
                                                                               // free number.
        // We test that mobile phone numbers in relevant regions are indeed considered geographical.
        assertTrue(phoneUtil.isNumberGeographical(AR_MOBILE))  // Argentina, mobile phone number.
        assertTrue(phoneUtil.isNumberGeographical(MX_MOBILE1))  // Mexico, mobile phone number.
        assertTrue(phoneUtil.isNumberGeographical(MX_MOBILE2))  // Mexico, another mobile phone number.
    }

    @Test
    fun getLengthOfGeographicalAreaCode() {
        // Google MTV, which has area code "650".
        assertEquals(3, phoneUtil.getLengthOfGeographicalAreaCode(US_NUMBER))

        // A North America toll-free number, which has no area code.
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(US_TOLLFREE))

        // Google London, which has area code "20".
        assertEquals(2, phoneUtil.getLengthOfGeographicalAreaCode(GB_NUMBER))

        // A mobile number in the UK does not have an area code (by default, mobile numbers do not,
        // unless they have been added to our list of exceptions).
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(GB_MOBILE))

        // Google Buenos Aires, which has area code "11".
        assertEquals(2, phoneUtil.getLengthOfGeographicalAreaCode(AR_NUMBER))

        // A mobile number in Argentina also has an area code.
        assertEquals(3, phoneUtil.getLengthOfGeographicalAreaCode(AR_MOBILE))

        // Google Sydney, which has area code "2".
        assertEquals(1, phoneUtil.getLengthOfGeographicalAreaCode(AU_NUMBER))

        // Italian numbers - there is no national prefix, but it still has an area code.
        assertEquals(2, phoneUtil.getLengthOfGeographicalAreaCode(IT_NUMBER))

        // Mexico numbers - there is no national prefix, but it still has an area code.
        assertEquals(2, phoneUtil.getLengthOfGeographicalAreaCode(MX_NUMBER1))

        // Google Singapore. Singapore has no area code and no national prefix.
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(SG_NUMBER))

        // An invalid US number (1 digit shorter), which has no area code.
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(US_SHORT_BY_ONE_NUMBER))

        // An international toll free number, which has no area code.
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(INTERNATIONAL_TOLL_FREE))

        // A mobile number from China is geographical, but does not have an area code.
        val cnMobile = PhoneNumber(countryCode = 86, nationalNumber = 18912341234L)
        assertEquals(0, phoneUtil.getLengthOfGeographicalAreaCode(cnMobile))
    }

    @Test
    fun getLengthOfNationalDestinationCode() {
        // Google MTV, which has national destination code (NDC) "650".
        assertEquals(3, phoneUtil.getLengthOfNationalDestinationCode(US_NUMBER))

        // A North America toll-free number, which has NDC "800".
        assertEquals(3, phoneUtil.getLengthOfNationalDestinationCode(US_TOLLFREE))

        // Google London, which has NDC "20".
        assertEquals(2, phoneUtil.getLengthOfNationalDestinationCode(GB_NUMBER))

        // A UK mobile phone, which has NDC "7912".
        assertEquals(4, phoneUtil.getLengthOfNationalDestinationCode(GB_MOBILE))

        // Google Buenos Aires, which has NDC "11".
        assertEquals(2, phoneUtil.getLengthOfNationalDestinationCode(AR_NUMBER))

        // An Argentinian mobile which has NDC "911".
        assertEquals(3, phoneUtil.getLengthOfNationalDestinationCode(AR_MOBILE))

        // Google Sydney, which has NDC "2".
        assertEquals(1, phoneUtil.getLengthOfNationalDestinationCode(AU_NUMBER))

        // Google Singapore, which has NDC "6521".
        assertEquals(4, phoneUtil.getLengthOfNationalDestinationCode(SG_NUMBER))

        // An invalid US number (1 digit shorter), which has no NDC.
        assertEquals(0, phoneUtil.getLengthOfNationalDestinationCode(US_SHORT_BY_ONE_NUMBER))

        // A number containing an invalid country calling code, which shouldn't have any NDC.
        val number = PhoneNumber(countryCode = 123, nationalNumber = 6502530000L)
        assertEquals(0, phoneUtil.getLengthOfNationalDestinationCode(number))

        // An international toll free number, which has NDC "1234".
        assertEquals(4, phoneUtil.getLengthOfNationalDestinationCode(INTERNATIONAL_TOLL_FREE))

        // A mobile number from China is geographical, but does not have an area code: however it still
        // can be considered to have a national destination code.
        val cnMobile = PhoneNumber(countryCode = 86, nationalNumber = 18912341234L)
        assertEquals(3, phoneUtil.getLengthOfNationalDestinationCode(cnMobile))
    }

    @Test
    fun getCountryMobileToken() {
        assertEquals("9", PhoneNumberUtil.getCountryMobileToken(phoneUtil.getCountryCodeForRegion(
            RegionCode.AR)!!))

        // Country calling code for Sweden, which has no mobile token.
        assertNull(PhoneNumberUtil.getCountryMobileToken(phoneUtil.getCountryCodeForRegion(
            RegionCode.SE)!!))
    }

    @Test
    fun getNationalSignificantNumber() {
        assertEquals("6502530000", phoneUtil.getNationalSignificantNumber(US_NUMBER))

        // An Italian mobile number.
        assertEquals("345678901", phoneUtil.getNationalSignificantNumber(IT_MOBILE))

        // An Italian fixed line number.
        assertEquals("0236618300", phoneUtil.getNationalSignificantNumber(IT_NUMBER))

        assertEquals("12345678", phoneUtil.getNationalSignificantNumber(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun getNationalSignificantNumber_ManyLeadingZeros() {
        var number = PhoneNumber(
            countryCode = 1,
            nationalNumber = 650,
            italianLeadingZero = true,
            numberOfLeadingZeros = 2,
        )
        assertEquals("00650", phoneUtil.getNationalSignificantNumber(number))

        // Set a bad value; we shouldn't crash, we shouldn't output any leading zeros at all.
        number = number.copy(numberOfLeadingZeros = -3)
        assertEquals("650", phoneUtil.getNationalSignificantNumber(number))
    }

    @Test
    fun getExampleNumber() {
        assertEquals(DE_NUMBER, phoneUtil.getExampleNumber(RegionCode.DE))

        assertEquals(
            DE_NUMBER, phoneUtil.getExampleNumberForType(RegionCode.DE, PhoneNumberType.FIXED_LINE))
        // Should return the same response if asked for FIXED_LINE_OR_MOBILE too.
        assertEquals(DE_NUMBER,
            phoneUtil.getExampleNumberForType(RegionCode.DE, PhoneNumberType.FIXED_LINE_OR_MOBILE))
        assertNotNull(phoneUtil.getExampleNumberForType(RegionCode.US, PhoneNumberType.FIXED_LINE))
        assertNotNull(phoneUtil.getExampleNumberForType(RegionCode.US, PhoneNumberType.MOBILE))

        // We have data for the US, but no data for VOICEMAIL, so return null.
        assertNull(phoneUtil.getExampleNumberForType(RegionCode.US, PhoneNumberType.VOICEMAIL))
        // CS is an invalid region, so we have no data for it.
        assertNull(phoneUtil.getExampleNumberForType("CS", PhoneNumberType.MOBILE))
        // RegionCode 001 is reserved for supporting non-geographical country calling code. We don't
        // support getting an example number for it with this method.
        assertNull(phoneUtil.getExampleNumber(RegionCode.UN001))
    }

    @Test
    fun getInvalidExampleNumber() {
        // RegionCode 001 is reserved for supporting non-geographical country calling codes. We don't
        // support getting an invalid example number for it with getInvalidExampleNumber.
        assertNull(phoneUtil.getInvalidExampleNumber(RegionCode.UN001))
        assertNull(phoneUtil.getInvalidExampleNumber("CS"))
        val usInvalidNumber = assertNotNull(phoneUtil.getInvalidExampleNumber(RegionCode.US))
        assertEquals(1, usInvalidNumber.countryCode)
        assertFalse(usInvalidNumber.nationalNumber == 0L)
    }

    @Test
    fun getExampleNumberForNonGeoEntity() {
        assertEquals(INTERNATIONAL_TOLL_FREE, phoneUtil.getExampleNumberForNonGeoEntity(800))
        assertEquals(UNIVERSAL_PREMIUM_RATE, phoneUtil.getExampleNumberForNonGeoEntity(979))
    }

    @Test
    fun getExampleNumberWithoutRegion() {
        // In our test metadata we don't cover all types: in our real metadata, we do.
        assertNotNull(phoneUtil.getExampleNumberForType(PhoneNumberType.FIXED_LINE))
        assertNotNull(phoneUtil.getExampleNumberForType(PhoneNumberType.MOBILE))
        assertNotNull(phoneUtil.getExampleNumberForType(PhoneNumberType.PREMIUM_RATE))
    }

    @Test
    fun convertAlphaCharactersInNumber() {
        val input = "1800-ABC-DEF"
        // Alpha chars are converted to digits; everything else is left untouched.
        val expectedOutput = "1800-222-333"
        assertEquals(expectedOutput, PhoneNumberUtil.convertAlphaCharactersInNumber(input))
    }

    @Test
    fun normaliseRemovePunctuation() {
        val inputNumber = StringBuilder("034-56&+#2\u00AD34")
        val expectedOutput = "03456234"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalize(inputNumber).toString(),
            "Conversion did not correctly remove punctuation",
        )
    }

    @Test
    fun normaliseReplaceAlphaCharacters() {
        val inputNumber = StringBuilder("034-I-am-HUNGRY")
        val expectedOutput = "034426486479"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalize(inputNumber).toString(),
            "Conversion did not correctly replace alpha characters",
        )
    }

    @Test
    fun normaliseOtherDigits() {
        var inputNumber = StringBuilder("\uFF125\u0665")
        var expectedOutput = "255"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalize(inputNumber).toString(),
            "Conversion did not correctly replace non-latin digits",
        )
        // Eastern-Arabic digits.
        inputNumber = StringBuilder("\u06F52\u06F0")
        expectedOutput = "520"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalize(inputNumber).toString(),
            "Conversion did not correctly replace non-latin digits",
        )
    }

    @Test
    fun normaliseLongNumericInputDoesNotThrow() {
        val inputNumber = StringBuilder("+")
        for (i in 0 until 5000) {
            inputNumber.append('1')
        }
        // Should not throw StackOverflowError and correctly normalize digits.
        assertEquals(5000, PhoneNumberUtil.normalize(inputNumber).length)
    }

    @Test
    fun normaliseStripAlphaCharacters() {
        val inputNumber = "034-56&+a#234"
        val expectedOutput = "03456234"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalizeDigitsOnly(inputNumber),
            "Conversion did not correctly remove alpha character",
        )
    }

    @Test
    fun normaliseStripNonDiallableCharacters() {
        val inputNumber = "03*4-56&+1a#234"
        val expectedOutput = "03*456+1#234"
        assertEquals(
            expectedOutput,
            PhoneNumberUtil.normalizeDialableCharsOnly(inputNumber),
            "Conversion did not correctly remove non-diallable characters",
        )
    }

    @Test
    fun isViablePhoneNumber() {
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1"))
        // Only one or two digits before strange non-possible punctuation.
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1+1+1"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("80+0"))
        // Two digits is viable.
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("00"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("111"))
        // Alpha numbers.
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("0800-4-pizza"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("0800-4-PIZZA"))
        // We need at least three digits before any alpha characters.
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("08-PIZZA"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("8-PIZZA"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("12. March"))
    }

    @Test
    fun isViablePhoneNumberNonAscii() {
        // Only one or two digits before possible punctuation followed by more digits.
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("1\u300034"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1\u30003+4"))
        // Unicode variants of possible starting character and other allowed punctuation/digits.
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("\uFF081\uFF09\u30003456789"))
        // Testing a leading + is okay.
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+1\uFF09\u30003456789"))
    }

    @Test
    fun extractPossibleNumber() {
        // Removes preceding funky punctuation and letters but leaves the rest untouched.
        assertEquals("0800-345-600", PhoneNumberUtil.extractPossibleNumber("Tel:0800-345-600").toString())
        assertEquals("0800 FOR PIZZA", PhoneNumberUtil.extractPossibleNumber("Tel:0800 FOR PIZZA").toString())
        // Should not remove plus sign
        assertEquals("+800-345-600", PhoneNumberUtil.extractPossibleNumber("Tel:+800-345-600").toString())
        // Should recognise wide digits as possible start values.
        assertEquals("\uFF10\uFF12\uFF13",
                     PhoneNumberUtil.extractPossibleNumber("\uFF10\uFF12\uFF13").toString())
        // Dashes are not possible start values and should be removed.
        assertEquals("\uFF11\uFF12\uFF13",
                     PhoneNumberUtil.extractPossibleNumber("Num-\uFF11\uFF12\uFF13").toString())
        // If not possible number present, return empty string.
        assertEquals("", PhoneNumberUtil.extractPossibleNumber("Num-....").toString())
        // Leading brackets are stripped - these are not used when parsing.
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000").toString())

        // Trailing non-alpha-numeric characters should be removed.
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000..- ..").toString())
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000.").toString())
        // This case has a trailing RTL char.
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000\u200F").toString())
    }

    @Test
    fun maybeStripNationalPrefix() {
        // Upstream mutates one metadata builder; the port's metadata is immutable, so each
        // change builds a new object.
        fun metadata(nationalPrefixForParsing: String, nationalPrefixTransformRule: String = "") = phoneMetadata(
            id = "ignored",
            nationalPrefixForParsing = nationalPrefixForParsing,
            nationalPrefixTransformRule = nationalPrefixTransformRule,
            generalDesc = PhoneNumberDesc(nationalNumberPattern = "\\d{4,8}"),
        )
        var metadata = metadata("34")
        var numberToStrip = StringBuilder("34356778")
        var strippedNumber = "356778"
        assertTrue(phoneUtil.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals(strippedNumber, numberToStrip.toString(), "Should have had national prefix stripped.")
        // Retry stripping - now the number should not start with the national prefix, so no more
        // stripping should occur.
        assertFalse(phoneUtil.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals(
            strippedNumber,
            numberToStrip.toString(),
            "Should have had no change - no national prefix present.",
        )
        // Some countries have no national prefix. Repeat test with none specified.
        metadata = metadata("")
        assertFalse(phoneUtil.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals(strippedNumber, numberToStrip.toString(), "Should not strip anything with empty national prefix.")
        // If the resultant number doesn't match the national rule, it shouldn't be stripped.
        metadata = metadata("3")
        numberToStrip = StringBuilder("3123")
        strippedNumber = "3123"
        assertFalse(phoneUtil.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals(
            strippedNumber,
            numberToStrip.toString(),
            "Should have had no change - after stripping, it wouldn't have matched "
                + "the national rule.",
        )
        // Test extracting carrier selection code.
        metadata = metadata("0(81)?")
        numberToStrip = StringBuilder("08122123456")
        strippedNumber = "22123456"
        val carrierCode = StringBuilder()
        assertTrue(
            phoneUtil.maybeStripNationalPrefixAndCarrierCode(
                numberToStrip, metadata, carrierCode))
        assertEquals("81", carrierCode.toString())
        assertEquals(
            strippedNumber,
            numberToStrip.toString(),
            "Should have had national prefix and carrier code stripped.",
        )
        // If there was a transform rule, check it was applied.
        // Note that a capturing group is present here.
        metadata = metadata("0(\\d{2})", nationalPrefixTransformRule = "5\$15")
        numberToStrip = StringBuilder("031123")
        val transformedNumber = "5315123"
        assertTrue(
            phoneUtil.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals(transformedNumber, numberToStrip.toString(), "Should transform the 031 to a 5315.")
    }

    @Test
    fun maybeStripInternationalPrefix() {
        val internationalPrefix = "00[39]"
        var numberToStrip = StringBuilder("0034567700-3898003")
        // Note the dash is removed as part of the normalization.
        var strippedNumber = StringBuilder("45677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
        assertEquals(
            strippedNumber.toString(),
            numberToStrip.toString(),
            "The number supplied was not stripped of its international prefix.",
        )
        // Now the number no longer starts with an IDD prefix, so it should now report
        // FROM_DEFAULT_COUNTRY.
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))

        numberToStrip = StringBuilder("00945677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
        assertEquals(
            strippedNumber.toString(),
            numberToStrip.toString(),
            "The number supplied was not stripped of its international prefix.",
        )
        // Test it works when the international prefix is broken up by spaces.
        numberToStrip = StringBuilder("00 9 45677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
        assertEquals(
            strippedNumber.toString(),
            numberToStrip.toString(),
            "The number supplied was not stripped of its international prefix.",
        )
        // Now the number no longer starts with an IDD prefix, so it should now report
        // FROM_DEFAULT_COUNTRY.
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))

        // Test the + symbol is also recognised and stripped.
        numberToStrip = StringBuilder("+45677003898003")
        strippedNumber = StringBuilder("45677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
        assertEquals(
            strippedNumber.toString(),
            numberToStrip.toString(),
            "The number supplied was not stripped of the plus symbol.",
        )

        // If the number afterwards is a zero, we should not strip this - no country calling code begins
        // with 0.
        numberToStrip = StringBuilder("0090112-3123")
        strippedNumber = StringBuilder("00901123123")
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
        assertEquals(
            strippedNumber.toString(),
            numberToStrip.toString(),
            "The number supplied had a 0 after the match so shouldn't be stripped.",
        )
        // Here the 0 is separated by a space from the IDD.
        numberToStrip = StringBuilder("009 0-112-3123")
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY,
                     phoneUtil.maybeStripInternationalPrefixAndNormalize(numberToStrip,
                                                                         internationalPrefix))
    }

    @Test
    fun maybeExtractCountryCode() {
        // The port fills in a builder where upstream fills in a mutable number; where upstream
        // catches NumberParseException only to fail the test, the exception is left to propagate.
        var number = PhoneNumberBuilder()
        val metadata = assertNotNull(phoneUtil.getMetadataForRegion(RegionCode.US))
        // Note that for the US, the IDD is 011.
        run {
            val phoneNumber = "011112-3456789"
            val strippedNumber = "123456789"
            val countryCallingCode = 1
            val numberToFill = StringBuilder()
            assertEquals(
                countryCallingCode,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true,
                                                  number),
                "Did not extract country calling code " + countryCallingCode + " correctly.",
            )
            assertEquals(
                CountryCodeSource.FROM_NUMBER_WITH_IDD,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
            // Should strip and normalize national significant number.
            assertEquals(
                strippedNumber,
                numberToFill.toString(),
                "Did not strip off the country calling code correctly.",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "+6423456789"
            val countryCallingCode = 64
            val numberToFill = StringBuilder()
            assertEquals(
                countryCallingCode,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true,
                                                  number),
                "Did not extract country calling code " + countryCallingCode + " correctly.",
            )
            assertEquals(
                CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "+80012345678"
            val countryCallingCode = 800
            val numberToFill = StringBuilder()
            assertEquals(
                countryCallingCode,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true,
                                                  number),
                "Did not extract country calling code " + countryCallingCode + " correctly.",
            )
            assertEquals(
                CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "2345-6789"
            val numberToFill = StringBuilder()
            assertEquals(
                0,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true, number),
                "Should not have extracted a country calling code - no international prefix present.",
            )
            assertEquals(
                CountryCodeSource.FROM_DEFAULT_COUNTRY,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "0119991123456789"
            val numberToFill = StringBuilder()
            val e = assertFailsWith<NumberParseException>(
                "Should have thrown an exception, no valid country calling code present.",
            ) {
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true, number)
            }
            // Expected.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "(1 610) 619 4466"
            val countryCallingCode = 1
            val numberToFill = StringBuilder()
            assertEquals(
                countryCallingCode,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true,
                                                  number),
                "Should have extracted the country calling code of the region passed in",
            )
            assertEquals(
                CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "(1 610) 619 4466"
            val countryCallingCode = 1
            val numberToFill = StringBuilder()
            assertEquals(
                countryCallingCode,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, false,
                                                  number),
                "Should have extracted the country calling code of the region passed in",
            )
            assertNull(number.countryCodeSource, "Should not contain CountryCodeSource.")
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "(1 610) 619 446"
            val numberToFill = StringBuilder()
            assertEquals(
                0,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, false, number),
                "Should not have extracted a country calling code - invalid number after "
                    + "extraction of uncertain country calling code.",
            )
            assertNull(number.countryCodeSource, "Should not contain CountryCodeSource.")
        }
        number = PhoneNumberBuilder()
        run {
            val phoneNumber = "(1 610) 619"
            val numberToFill = StringBuilder()
            assertEquals(
                0,
                phoneUtil.maybeExtractCountryCode(phoneNumber, metadata, numberToFill, true, number),
                "Should not have extracted a country calling code - too short number both "
                    + "before and after extraction of uncertain country calling code.",
            )
            assertEquals(
                CountryCodeSource.FROM_DEFAULT_COUNTRY,
                number.countryCodeSource,
                "Did not figure out CountryCodeSource correctly",
            )
        }
    }

    @Test
    fun countryWithNoNumberDesc() {
        // Andorra is a country where we don't have PhoneNumberDesc info in the metadata.
        val adNumber = PhoneNumber(countryCode = 376, nationalNumber = 12345L)
        assertEquals("+376 12345", phoneUtil.format(adNumber, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+37612345", phoneUtil.format(adNumber, PhoneNumberFormat.E164))
        assertEquals("12345", phoneUtil.format(adNumber, PhoneNumberFormat.NATIONAL))
        assertEquals(PhoneNumberType.UNKNOWN, phoneUtil.getNumberType(adNumber))
        assertFalse(phoneUtil.isValidNumber(adNumber))

        // Test dialing a US number from within Andorra.
        assertEquals("00 1 650 253 0000",
                     phoneUtil.formatOutOfCountryCallingNumber(US_NUMBER, RegionCode.AD))
    }

    @Test
    fun unknownCountryCallingCode() {
        assertFalse(phoneUtil.isValidNumber(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT))
        // It's not very well defined as to what the E164 representation for a number with an invalid
        // country calling code is, but just prefixing the country code and national number is about
        // the best we can do.
        assertEquals("+212345",
            phoneUtil.format(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT, PhoneNumberFormat.E164))
    }

    @Test
    fun canBeInternationallyDialled() {
        // We have no-international-dialling rules for the US in our test metadata that say that
        // toll-free numbers cannot be dialled internationally.
        assertFalse(phoneUtil.canBeInternationallyDialed(US_TOLLFREE))

        // Normal US numbers can be internationally dialled.
        assertTrue(phoneUtil.canBeInternationallyDialed(US_NUMBER))

        // Invalid number.
        assertTrue(phoneUtil.canBeInternationallyDialed(US_LOCAL_NUMBER))

        // We have no data for NZ - should return true.
        assertTrue(phoneUtil.canBeInternationallyDialed(NZ_NUMBER))
        assertTrue(phoneUtil.canBeInternationallyDialed(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun isAlphaNumber() {
        assertTrue(phoneUtil.isAlphaNumber("1800 six-flags"))
        assertTrue(phoneUtil.isAlphaNumber("1800 six-flags ext. 1234"))
        assertTrue(phoneUtil.isAlphaNumber("+800 six-flags"))
        assertTrue(phoneUtil.isAlphaNumber("180 six-flags"))
        assertFalse(phoneUtil.isAlphaNumber("1800 123-1234"))
        assertFalse(phoneUtil.isAlphaNumber("1 six-flags"))
        assertFalse(phoneUtil.isAlphaNumber("18 six-flags"))
        assertFalse(phoneUtil.isAlphaNumber("1800 123-1234 extension: 1234"))
        assertFalse(phoneUtil.isAlphaNumber("+800 1234-1234"))
    }
}

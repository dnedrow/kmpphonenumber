package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.NumberParseException.ErrorType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * One test per scenario of the parsing, validation, formatting and matching specifications, run
 * against the bundled metadata through [PhoneNumberUtil.default].
 */
class PhoneNumberUtilSpecTest {
    private val util = PhoneNumberUtil.default

    private val swissNumber = PhoneNumber(41, 446681800L)
    private val usNumber = PhoneNumber(1, 6502530000L)

    // Parsing

    @Test
    fun swissNationalNumber() {
        val number = util.parse("044 668 18 00", "CH")
        assertEquals(41, number.countryCode)
        assertEquals(446681800L, number.nationalNumber)
    }

    @Test
    fun punctuationAndSpacingAreIgnored() {
        val number = util.parse("(650) 253-0000", "US")
        assertEquals(1, number.countryCode)
        assertEquals(6502530000L, number.nationalNumber)
    }

    @Test
    fun plusPrefixedNumberWithNoRegion() {
        val number = util.parse("+41 44 668 18 00")
        assertEquals(41, number.countryCode)
        assertEquals(446681800L, number.nationalNumber)
    }

    @Test
    fun plusPrefixedNumberOverridesTheDefaultRegion() {
        assertEquals(41, util.parse("+41 44 668 18 00", "US").countryCode)
    }

    @Test
    fun internationalDialingPrefixOfTheDefaultRegion() {
        val number = util.parse("011 41 44 668 18 00", "US")
        assertEquals(41, number.countryCode)
        assertEquals(446681800L, number.nationalNumber)
    }

    @Test
    fun extensionIsCaptured() {
        assertEquals("123", util.parse("+1 650 253 0000 ext. 123").extension)
        assertNull(util.parse("+1 650 253 0000").extension)
    }

    @Test
    fun italianLeadingZeroIsRetained() {
        val number = util.parse("+39 02 3661 8300")
        assertTrue(number.italianLeadingZero)
        assertEquals(1, number.numberOfLeadingZeros)
        assertEquals(236618300L, number.nationalNumber)
    }

    @Test
    fun rawInputIsRetainedOnRequest() {
        val number = util.parse("044 668 18 00", "CH", keepRawInput = true)
        assertEquals("044 668 18 00", number.rawInput)
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, number.countryCodeSource)
        assertNull(number.preferredDomesticCarrierCode)

        val withoutRawInput = util.parse("044 668 18 00", "CH")
        assertNull(withoutRawInput.rawInput)
        assertNull(withoutRawInput.countryCodeSource)
    }

    @Test
    fun rfc3966NumberWithPhoneContext() {
        val number = util.parse("tel:253-0000;phone-context=+1-650")
        assertEquals(1, number.countryCode)
        assertEquals(6502530000L, number.nationalNumber)
    }

    @Test
    fun vanityNumber() {
        assertEquals(8003569377L, util.parse("1-800-FLOWERS", "US").nationalNumber)
    }

    @Test
    fun missingRegionForANationalNumber() {
        val exception = assertFailsWith<NumberParseException> { util.parse("044 668 18 00") }
        assertEquals(ErrorType.INVALID_COUNTRY_CODE, exception.errorType)
    }

    @Test
    fun textThatIsNotANumber() {
        val exception = assertFailsWith<NumberParseException> { util.parse("hello", "US") }
        assertEquals(ErrorType.NOT_A_NUMBER, exception.errorType)
    }

    @Test
    fun excessivelyLongInput() {
        val exception = assertFailsWith<NumberParseException> { util.parse("+41 44 668 18 00" + " ".repeat(235), "CH") }
        assertEquals(ErrorType.TOO_LONG, exception.errorType)
        assertEquals(swissNumber, util.parse("+41 44 668 18 00" + " ".repeat(234), "CH"))
    }

    @Test
    fun failureReturnedAsAValue() {
        val result = util.tryParse("hello", "US")
        assertTrue(result is ParseResult.Failure)
        assertEquals(ErrorType.NOT_A_NUMBER, result.errorType)
        assertEquals(ParseResult.Success(swissNumber), util.tryParse("044 668 18 00", "CH"))
    }

    // Validation

    @Test
    fun possibleNumber() {
        val number = util.parse("+1 650 253 0000")
        assertTrue(util.isPossibleNumber(number))
        assertEquals(ValidationResult.IS_POSSIBLE, util.isPossibleNumberWithReason(number))
    }

    @Test
    fun tooShort() {
        val number = util.parse("+1 650 253 000")
        assertFalse(util.isPossibleNumber(number))
        assertEquals(ValidationResult.TOO_SHORT, util.isPossibleNumberWithReason(number))
    }

    @Test
    fun locallyDialableOnly() {
        val number = util.parse("253 0000", "US")
        assertEquals(ValidationResult.IS_POSSIBLE_LOCAL_ONLY, util.isPossibleNumberWithReason(number))
        assertTrue(util.isPossibleNumber(number))
    }

    @Test
    fun validNumber() {
        assertTrue(util.isValidNumber(util.parse("+41 44 668 18 00")))
    }

    @Test
    fun possibleLengthButUnassignedRange() {
        val number = util.parse("+41 14 668 18 00")
        assertTrue(util.isPossibleNumber(number))
        assertFalse(util.isValidNumber(number))
    }

    @Test
    fun validInOneRegionButNotAnother() {
        val number = util.parse("+1 650 253 0000")
        assertFalse(util.isValidNumberForRegion(number, "CA"))
        assertTrue(util.isValidNumberForRegion(number, "US"))
    }

    @Test
    fun mobileNumber() {
        assertEquals(PhoneNumberType.MOBILE, util.getNumberType(util.parse("+41 79 876 54 32")))
    }

    @Test
    fun indistinguishableFixedLineAndMobile() {
        assertEquals(PhoneNumberType.FIXED_LINE_OR_MOBILE, util.getNumberType(util.parse("+1 650 253 0000")))
    }

    @Test
    fun invalidNumber() {
        assertEquals(PhoneNumberType.UNKNOWN, util.getNumberType(util.parse("+41 14 668 18 00")))
        assertEquals(PhoneNumberType.UNKNOWN, util.getNumberType(PhoneNumber(0, 12345L)))
    }

    @Test
    fun regionForANumberInASharedCallingCode() {
        assertEquals("US", util.getRegionCodeForNumber(util.parse("+1 650 253 0000")))
        assertEquals("CA", util.getRegionCodeForNumber(util.parse("+1 604 555 0199")))
    }

    @Test
    fun regionsSharingACallingCode() {
        val regions = util.getRegionCodesForCountryCode(1)
        assertEquals("US", regions.first())
        assertTrue("CA" in regions)
        assertTrue(util.getRegionCodesForCountryCode(0).isEmpty())
    }

    @Test
    fun unsupportedRegion() {
        assertNull(util.getCountryCodeForRegion("ZZ"))
        assertNull(util.getCountryCodeForRegion(null))
        assertEquals(41, util.getCountryCodeForRegion("CH"))
    }

    @Test
    fun supportedRegionsAndCallingCodes() {
        assertTrue(util.supportedRegions.size > 200)
        assertTrue("CH" in util.supportedRegions)
        assertFalse(PhoneNumberUtil.REGION_CODE_FOR_NON_GEO_ENTITY in util.supportedRegions)
        assertTrue(800 in util.supportedGlobalNetworkCallingCodes)
        assertFalse(41 in util.supportedGlobalNetworkCallingCodes)
        assertTrue(util.supportedCallingCodes.containsAll(setOf(1, 41, 800)))
        assertTrue(PhoneNumberUtil.metadataVersion.isNotEmpty())
    }

    @Test
    fun exampleForARegion() {
        val example = assertNotNull(util.getExampleNumber("CH"))
        assertTrue(util.isValidNumberForRegion(example, "CH"))
    }

    @Test
    fun exampleForAType() {
        val example = assertNotNull(util.getExampleNumberForType("CH", PhoneNumberType.MOBILE))
        assertEquals(PhoneNumberType.MOBILE, util.getNumberType(example))
    }

    @Test
    fun noExampleAvailable() {
        assertNull(util.getExampleNumber("ZZ"))
        assertNull(util.getExampleNumberForType("ZZ", PhoneNumberType.MOBILE))
    }

    @Test
    fun everyRegionHasAnInvalidExample() {
        for (region in util.supportedRegions) {
            val invalid = assertNotNull(util.getInvalidExampleNumber(region), region)
            assertFalse(util.isValidNumber(invalid), "$region $invalid")
        }
    }

    @Test
    fun everyRegionAndNonGeographicalEntityHasAValidExample() {
        for (region in util.supportedRegions) {
            val example = assertNotNull(util.getExampleNumber(region), region)
            assertTrue(util.isValidNumberForRegion(example, region), "$region $example")
        }
        for (callingCode in util.supportedGlobalNetworkCallingCodes) {
            val example = assertNotNull(util.getExampleNumberForNonGeoEntity(callingCode), "+$callingCode")
            assertTrue(util.isValidNumber(example), "+$callingCode $example")
        }
    }

    @Test
    fun areaCodeLength() {
        assertEquals(3, util.getLengthOfGeographicalAreaCode(util.parse("+1 650 253 0000")))
        assertEquals("6502530000", util.getNationalSignificantNumber(util.parse("+1 650 253 0000")))
        assertEquals(3, util.getLengthOfNationalDestinationCode(util.parse("+1 650 253 0000")))
        assertTrue(util.isNumberGeographical(util.parse("+1 650 253 0000")))
    }

    @Test
    fun numberWithoutAnAreaCode() {
        val tollFree = util.parse("+1 800 253 0000")
        assertEquals(PhoneNumberType.TOLL_FREE, util.getNumberType(tollFree))
        assertEquals(0, util.getLengthOfGeographicalAreaCode(tollFree))
        assertFalse(util.isNumberGeographical(tollFree))
    }

    // Formatting

    @Test
    fun e164() {
        assertEquals("+41446681800", util.format(swissNumber, PhoneNumberFormat.E164))
    }

    @Test
    fun international() {
        assertEquals("+41 44 668 18 00", util.format(swissNumber, PhoneNumberFormat.INTERNATIONAL))
    }

    @Test
    fun national() {
        assertEquals("044 668 18 00", util.format(swissNumber, PhoneNumberFormat.NATIONAL))
    }

    @Test
    fun rfc3966() {
        assertEquals("tel:+41-44-668-18-00", util.format(swissNumber, PhoneNumberFormat.RFC3966))
    }

    @Test
    fun extensionInNationalFormat() {
        val withExtension = usNumber.copy(extension = "123")
        assertEquals("(650) 253-0000 ext. 123", util.format(withExtension, PhoneNumberFormat.NATIONAL))
        assertEquals("+16502530000", util.format(withExtension, PhoneNumberFormat.E164))
    }

    @Test
    fun extensionInRfc3966() {
        assertEquals("tel:+1-650-253-0000;ext=123", util.format(usNumber.copy(extension = "123"), PhoneNumberFormat.RFC3966))
    }

    @Test
    fun swissNumberDialedFromTheUnitedStates() {
        // The specification writes the last group as "1800"; upstream groups it "18 00", as in
        // the international format.
        assertEquals("011 41 44 668 18 00", util.formatOutOfCountryCallingNumber(swissNumber, "US"))
    }

    @Test
    fun sameCallingCode() {
        assertEquals("1 (650) 253-0000", util.formatOutOfCountryCallingNumber(usNumber, "CA"))
        assertEquals("044 668 18 00", util.formatOutOfCountryCallingNumber(swissNumber, "CH"))
    }

    @Test
    fun dialableWithoutFormatting() {
        val dialable = util.formatNumberForMobileDialing(usNumber, "US", withFormatting = false)
        assertEquals("+16502530000", dialable)
        assertTrue(dialable.all { it in "0123456789+*#" })
        assertEquals("+1 650-253-0000", util.formatNumberForMobileDialing(usNumber, "US", withFormatting = true))
    }

    @Test
    fun notDialableFromAbroad() {
        val australianFreephone = util.parse("1800 123 456", "AU")
        assertFalse(util.canBeInternationallyDialed(australianFreephone))
        assertEquals("", util.formatNumberForMobileDialing(australianFreephone, "US", withFormatting = false))
        assertEquals("", util.formatNumberForMobileDialing(australianFreephone, "US", withFormatting = true))
        assertEquals("1800123456", util.formatNumberForMobileDialing(australianFreephone, "AU", withFormatting = false))
    }

    @Test
    fun nationalInputStaysNational() {
        val number = util.parse("044 668 18 00", "CH", keepRawInput = true)
        assertEquals("044 668 18 00", util.formatInOriginalFormat(number, "CH"))
        val international = util.parse("+41446681800", "CH", keepRawInput = true)
        assertEquals("+41 44 668 18 00", util.formatInOriginalFormat(international, "CH"))
    }

    @Test
    fun invalidNumberFormattedInOriginalStyle() {
        val number = util.parse("0734567 8901", "US", keepRawInput = true)
        assertFalse(util.isValidNumber(number))
        assertEquals("0734567 8901", util.formatInOriginalFormat(number, "US"))
    }

    @Test
    fun customPattern() {
        val pattern = NumberFormat(pattern = "(\\d{3})(\\d{3})(\\d{4})", format = "(\$1) \$2-\$3")
        assertEquals("(650) 253-0000", util.formatByPattern(usNumber, PhoneNumberFormat.NATIONAL, listOf(pattern)))
        assertEquals("+1 (650) 253-0000", util.formatByPattern(usNumber, PhoneNumberFormat.INTERNATIONAL, listOf(pattern)))
    }

    @Test
    fun regionWithoutCarrierCodes() {
        assertEquals(util.format(usNumber, PhoneNumberFormat.NATIONAL), util.formatNationalNumberWithCarrierCode(usNumber, "15"))
        assertEquals("(650) 253-0000", util.formatNationalNumberWithPreferredCarrierCode(usNumber, "15"))
        // Brazil does have carrier codes.
        val brazilianNumber = util.parse("+55 11 2345 6789")
        assertEquals("0 15 (11) 2345-6789", util.formatNationalNumberWithCarrierCode(brazilianNumber, "15"))
    }

    @Test
    fun digitsOnly() {
        assertEquals("034562", PhoneNumberUtil.normalizeDigitsOnly("034-56&+#2"))
    }

    @Test
    fun nonAsciiDigits() {
        assertEquals("255", PhoneNumberUtil.normalizeDigitsOnly("\uFF125\u0665"))
        assertEquals("520", PhoneNumberUtil.normalizeDigitsOnly("\u06F52\u06F0"))
        assertEquals("+1650253*#", PhoneNumberUtil.normalizeDialableCharsOnly("+1 (650) 253-*#"))
        assertEquals("1-800-3569377", PhoneNumberUtil.convertAlphaCharactersInNumber("1-800-FLOWERS"))
    }

    // Matching

    @Test
    fun exactMatch() {
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch("+64 3 331 6005", "+64 03 331 6005"))
    }

    @Test
    fun nationalSignificantNumberMatch() {
        assertEquals(MatchType.NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "03 331 6005"))
    }

    @Test
    fun shortNationalSignificantNumberMatch() {
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331-6005", "331 6005"))
    }

    @Test
    fun differentNumbers() {
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331 6005", "+64 3 331 6006"))
    }

    @Test
    fun differingExtensions() {
        assertEquals(MatchType.NO_MATCH, util.isNumberMatch("+64 3 331 6005 ext. 1234", "+64 3 331 6005 ext. 5678"))
    }

    @Test
    fun extensionOnOneSideOnly() {
        // The specification expects a national significant number match; upstream reports the
        // presence of an extension on one side only as a short match.
        assertEquals(MatchType.SHORT_NSN_MATCH, util.isNumberMatch("+64 3 331 6005 ext. 1234", "+64 3 331 6005"))
    }

    @Test
    fun parsedNumberAgainstText() {
        val number = util.parse("+64 3 331 6005")
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(number, "+64 3 331 6005"))
        assertEquals(MatchType.EXACT_MATCH, util.isNumberMatch(number, util.parse("+64 3 331 6005")))
    }

    @Test
    fun unparseableText() {
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch(util.parse("+64 3 331 6005"), "hello"))
        assertEquals(MatchType.NOT_A_NUMBER, util.isNumberMatch("hello", "+64 3 331 6005"))
    }
}

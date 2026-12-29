package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.NumberParseException.ErrorType
import net.momsplate.kmpphonenumber.TestNumbers.ALPHA_NUMERIC_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.AR_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.AR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.DE_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.IT_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.IT_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.JP_STAR_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.NZ_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.UNIVERSAL_PREMIUM_RATE
import net.momsplate.kmpphonenumber.TestNumbers.US_LOCAL_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import net.momsplate.kmpphonenumber.internal.PhoneNumberBuilder
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Parsing against upstream's test metadata; cases and expected values are upstream's. */
class PhoneNumberUtilParsingTest {
    private val util = testUtil

    private fun assertParses(expected: PhoneNumber, text: String, region: String?) {
        assertEquals(expected, util.parse(text, region), "$text ($region)")
        assertEquals(ParseResult.Success(expected), util.tryParse(text, region), "$text ($region)")
    }

    @Test
    fun normalizeRemovesPunctuation() {
        assertEquals("03456234", PhoneNumberUtil.normalize(StringBuilder("034-56&+#2\u00AD34")).toString())
    }

    @Test
    fun normalizeReplacesAlphaCharacters() {
        assertEquals("034426486479", PhoneNumberUtil.normalize(StringBuilder("034-I-am-HUNGRY")).toString())
    }

    @Test
    fun normalizeConvertsOtherDigits() {
        assertEquals("255", PhoneNumberUtil.normalize(StringBuilder("\uFF125\u0665")).toString())
        assertEquals("520", PhoneNumberUtil.normalize(StringBuilder("\u06F52\u06F0")).toString())
    }

    @Test
    fun normalizeHandlesLongNumericInput() {
        val input = StringBuilder("+")
        repeat(5000) { input.append('1') }
        assertEquals(5000, PhoneNumberUtil.normalize(input).length)
    }

    @Test
    fun publicNormalizationHelpers() {
        assertEquals("03456234", PhoneNumberUtil.normalizeDigitsOnly("034-56&+a#234"))
        assertEquals("03*456+1#234", PhoneNumberUtil.normalizeDialableCharsOnly("03*4-56&+1a#234"))
        assertEquals("1800-222-333", PhoneNumberUtil.convertAlphaCharactersInNumber("1800-ABC-DEF"))
        assertEquals("1800-222-333 9", PhoneNumberUtil.convertAlphaCharactersInNumber("1800-abc-DEF x"))
        assertEquals("a1b", PhoneNumberUtil.normalizeDigits("a\u0661b", true).toString())
    }

    @Test
    fun maybeStripNationalPrefix() {
        val general = PhoneNumberDesc(nationalNumberPattern = "\\d{4,8}")
        var metadata = phoneMetadata(nationalPrefixForParsing = "34", generalDesc = general)
        var numberToStrip = StringBuilder("34356778")
        assertTrue(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals("356778", numberToStrip.toString())
        // No national prefix is present any more.
        assertFalse(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals("356778", numberToStrip.toString())
        // An empty national prefix strips nothing.
        metadata = phoneMetadata(nationalPrefixForParsing = "", generalDesc = general)
        assertFalse(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals("356778", numberToStrip.toString())
        // After stripping, the number would no longer match the national rule.
        metadata = phoneMetadata(nationalPrefixForParsing = "3", generalDesc = general)
        numberToStrip = StringBuilder("3123")
        assertFalse(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals("3123", numberToStrip.toString())
        // A carrier code after the national prefix.
        metadata = phoneMetadata(nationalPrefixForParsing = "0(81)?", generalDesc = general)
        numberToStrip = StringBuilder("08122123456")
        val carrierCode = StringBuilder()
        assertTrue(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, carrierCode))
        assertEquals("81", carrierCode.toString())
        assertEquals("22123456", numberToStrip.toString())
        // A transform rule turns 031 into 5315.
        metadata = phoneMetadata(nationalPrefixForParsing = "0(\\d{2})", nationalPrefixTransformRule = "5\$15", generalDesc = general)
        numberToStrip = StringBuilder("031123")
        assertTrue(util.maybeStripNationalPrefixAndCarrierCode(numberToStrip, metadata, null))
        assertEquals("5315123", numberToStrip.toString())
    }

    @Test
    fun maybeStripInternationalPrefix() {
        val internationalPrefix = "00[39]"
        var numberToStrip = StringBuilder("0034567700-3898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
        assertEquals("45677003898003", numberToStrip.toString())
        // Now the number no longer starts with an international prefix.
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))

        numberToStrip = StringBuilder("00945677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
        assertEquals("45677003898003", numberToStrip.toString())

        numberToStrip = StringBuilder("00 9 45677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
        assertEquals("45677003898003", numberToStrip.toString())
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))

        numberToStrip = StringBuilder("+45677003898003")
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
        assertEquals("45677003898003", numberToStrip.toString())

        // A 0 after the match means it is not an international prefix.
        numberToStrip = StringBuilder("0090112-3123")
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
        assertEquals("00901123123", numberToStrip.toString())
        numberToStrip = StringBuilder("009 0-112-3123")
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, util.maybeStripInternationalPrefixAndNormalize(numberToStrip, internationalPrefix))
    }

    @Test
    fun maybeExtractCountryCode() {
        val metadata = assertNotNull(util.getMetadataForRegion("US"))

        var number = PhoneNumberBuilder()
        var numberToFill = StringBuilder()
        assertEquals(1, util.maybeExtractCountryCode("011112-3456789", metadata, numberToFill, true, number))
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_IDD, number.countryCodeSource)
        assertEquals("123456789", numberToFill.toString())
        assertEquals(1, number.countryCode)

        number = PhoneNumberBuilder()
        assertEquals(64, util.maybeExtractCountryCode("+6423456789", metadata, StringBuilder(), true, number))
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN, number.countryCodeSource)

        number = PhoneNumberBuilder()
        assertEquals(800, util.maybeExtractCountryCode("+80012345678", metadata, StringBuilder(), true, number))
        assertEquals(CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN, number.countryCodeSource)

        number = PhoneNumberBuilder()
        numberToFill = StringBuilder()
        assertEquals(0, util.maybeExtractCountryCode("2345-6789", metadata, numberToFill, true, number))
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, number.countryCodeSource)
        assertEquals("", numberToFill.toString())

        val exception = assertFailsWith<NumberParseException> {
            util.maybeExtractCountryCode("0119991123456789", metadata, StringBuilder(), true, PhoneNumberBuilder())
        }
        assertEquals(ErrorType.INVALID_COUNTRY_CODE, exception.errorType)

        number = PhoneNumberBuilder()
        assertEquals(1, util.maybeExtractCountryCode("(1 610) 619 4466", metadata, StringBuilder(), true, number))
        assertEquals(CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN, number.countryCodeSource)

        number = PhoneNumberBuilder()
        assertEquals(1, util.maybeExtractCountryCode("(1 610) 619 4466", metadata, StringBuilder(), false, number))
        assertNull(number.countryCodeSource)

        // Invalid after extracting the uncertain country calling code.
        number = PhoneNumberBuilder()
        assertEquals(0, util.maybeExtractCountryCode("(1 610) 619 446", metadata, StringBuilder(), false, number))
        assertNull(number.countryCodeSource)

        // Too short both before and after.
        number = PhoneNumberBuilder()
        assertEquals(0, util.maybeExtractCountryCode("(1 610) 619", metadata, StringBuilder(), true, number))
        assertEquals(CountryCodeSource.FROM_DEFAULT_COUNTRY, number.countryCodeSource)
    }

    @Test
    fun extractCountryCode() {
        val national = StringBuilder()
        assertEquals(1, util.extractCountryCode("16502530000", national))
        assertEquals("6502530000", national.toString())
        assertEquals(979, util.extractCountryCode("979123456789", StringBuilder()))
        assertEquals(0, util.extractCountryCode("0123", StringBuilder()))
        assertEquals(0, util.extractCountryCode("", StringBuilder()))
        assertEquals(0, util.extractCountryCode("2101234", StringBuilder()))
    }

    @Test
    fun parseNationalNumber() {
        assertParses(NZ_NUMBER, "033316005", "NZ")
        assertNull(NZ_NUMBER.countryCodeSource)
        assertParses(NZ_NUMBER, "33316005", "NZ")
        assertParses(NZ_NUMBER, "03-331 6005", "NZ")
        assertParses(NZ_NUMBER, "03 331 6005", "NZ")
        assertParses(NZ_NUMBER, "tel:03-331-6005;phone-context=+64", "NZ")
        assertParses(NZ_NUMBER, "tel:331-6005;phone-context=+64-3", "NZ")
        assertParses(NZ_NUMBER, "tel:331-6005;phone-context=+64-3", "US")
        assertParses(NZ_NUMBER, "My number is tel:03-331-6005;phone-context=+64", "NZ")
        assertParses(NZ_NUMBER, "tel:03-331-6005;phone-context=+64;a=%A1", "NZ")
        assertParses(NZ_NUMBER, "tel:03-331-6005;isub=12345;phone-context=+64", "NZ")
        assertParses(NZ_NUMBER, "tel:+64-3-331-6005;isub=12345", "NZ")
        assertParses(NZ_NUMBER, "03-331-6005;phone-context=+64", "NZ")
        assertParses(NZ_NUMBER, "0064 3 331 6005", "NZ")
        assertParses(NZ_NUMBER, "01164 3 331 6005", "US")
        assertParses(NZ_NUMBER, "+64 3 331 6005", "US")
        assertParses(NZ_NUMBER, "+01164 3 331 6005", "US")
        assertParses(NZ_NUMBER, "+0064 3 331 6005", "NZ")
        assertParses(NZ_NUMBER, "+ 00 64 3 331 6005", "NZ")

        assertParses(US_LOCAL_NUMBER, "tel:253-0000;phone-context=www.google.com", "US")
        assertParses(US_LOCAL_NUMBER, "tel:253-0000;isub=12345;phone-context=www.google.com", "US")
        assertParses(US_LOCAL_NUMBER, "tel:2530000;isub=12345;phone-context=1234.com", "US")

        assertParses(PhoneNumber(64, 64123456L), "64(0)64123456", "NZ")
        assertParses(DE_NUMBER, "301/23456", "DE")
        assertParses(PhoneNumber(1, 1234567890L), "123-456-7890", "US")
        assertParses(JP_STAR_NUMBER, "+81 *2345", "JP")
        assertParses(PhoneNumber(64, 12L), "12", "NZ")
        assertParses(PhoneNumber(44, 123456L, italianLeadingZero = true), "0123456", "GB")
    }

    @Test
    fun parseNumberWithAlphaCharacters() {
        assertParses(PhoneNumber(64, 800332005L), "0800 DDA 005", "NZ")
        val premiumNumber = PhoneNumber(64, 9003326005L)
        assertParses(premiumNumber, "0900 DDA 6005", "NZ")
        // Fewer than three letters are simply dropped.
        assertParses(premiumNumber, "0900 332 6005a", "NZ")
        assertParses(premiumNumber, "0900 332 600a5", "NZ")
        assertParses(premiumNumber, "0900 332 600A5", "NZ")
        assertParses(premiumNumber, "0900 a332 600A5", "NZ")
    }

    @Test
    fun parseMaliciousInput() {
        val maliciousNumber = "+".repeat(6000) + "12222-33-244 extensioB 343+"
        util.assertParseFails(ErrorType.TOO_LONG, maliciousNumber, "US")
        val maliciousNumberWithAlmostExt = "200".repeat(350) + " extensiOB 345"
        util.assertParseFails(ErrorType.TOO_LONG, maliciousNumberWithAlmostExt, "US")
    }

    @Test
    fun parseWithInternationalPrefixes() {
        assertParses(US_NUMBER, "+1 (650) 253-0000", "NZ")
        assertParses(INTERNATIONAL_TOLL_FREE, "011 800 1234 5678", "US")
        assertParses(US_NUMBER, "1-650-253-0000", "US")
        // Singapore has several international prefixes.
        assertParses(US_NUMBER, "0011-650-253-0000", "SG")
        assertParses(US_NUMBER, "0081-650-253-0000", "SG")
        assertParses(US_NUMBER, "0191-650-253-0000", "SG")
        // Poland's prefix contains a tilde.
        assertParses(US_NUMBER, "0~01-650-253-0000", "PL")
        assertParses(US_NUMBER, "++1 (650) 253-0000", "PL")
    }

    @Test
    fun parseNonAscii() {
        assertParses(US_NUMBER, "\uFF0B1 (650) 253-0000", "SG")
        assertParses(US_NUMBER, "1 (650) 253\u00AD-0000", "US")
        assertParses(US_NUMBER, "\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09\u3000\uFF12\uFF15\uFF13\uFF0D\uFF10\uFF10\uFF10\uFF10", "SG")
        assertParses(US_NUMBER, "\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09\u3000\uFF12\uFF15\uFF13\u30FC\uFF10\uFF10\uFF10\uFF10", "SG")
        assertParses(US_NUMBER, "\u1811 \u1816\u1815\u1810 \u1812\u1815\u1813 \u1810\u1810\u1810\u1810", "US")
    }

    @Test
    fun parseWithLeadingZero() {
        assertParses(IT_NUMBER, "+39 02-36618 300", "NZ")
        assertParses(IT_NUMBER, "02-36618 300", "IT")
        assertParses(IT_MOBILE, "345 678 901", "IT")
    }

    @Test
    fun parseNationalNumberArgentina() {
        assertParses(PhoneNumber(54, 93435551212L), "+54 9 343 555 1212", "AR")
        assertParses(PhoneNumber(54, 93435551212L), "0343 15 555 1212", "AR")
        assertParses(PhoneNumber(54, 93715654320L), "+54 9 3715 65 4320", "AR")
        assertParses(PhoneNumber(54, 93715654320L), "03715 15 65 4320", "AR")
        assertParses(AR_MOBILE, "911 876 54321", "AR")
        assertParses(AR_NUMBER, "+54 11 8765 4321", "AR")
        assertParses(AR_NUMBER, "011 8765 4321", "AR")
        assertParses(PhoneNumber(54, 3715654321L), "+54 3715 65 4321", "AR")
        assertParses(PhoneNumber(54, 3715654321L), "03715 65 4321", "AR")
        assertParses(PhoneNumber(54, 2312340000L), "+54 23 1234 0000", "AR")
        assertParses(PhoneNumber(54, 2312340000L), "023 1234 0000", "AR")
    }

    @Test
    fun parseWithXInNumber() {
        assertParses(AR_NUMBER, "01187654321", "AR")
        assertParses(AR_NUMBER, "(0) 1187654321", "AR")
        assertParses(AR_NUMBER, "0 1187654321", "AR")
        assertParses(AR_NUMBER, "(0xx) 1187654321", "AR")
        // "xx" here is a carrier-code placeholder, not an extension.
        assertParses(PhoneNumber(54, 81429712L), "011xx5481429712", "US")
    }

    @Test
    fun parseNumbersMexico() {
        assertParses(PhoneNumber(52, 4499780001L), "+52 (449)978-0001", "MX")
        assertParses(PhoneNumber(52, 4499780001L), "01 (449)978-0001", "MX")
        assertParses(PhoneNumber(52, 4499780001L), "(449)978-0001", "MX")
        assertParses(PhoneNumber(52, 13312345678L), "+52 1 33 1234-5678", "MX")
        assertParses(PhoneNumber(52, 13312345678L), "044 (33) 1234-5678", "MX")
        assertParses(PhoneNumber(52, 13312345678L), "045 33 1234-5678", "MX")
    }

    @Test
    fun failedParseOnInvalidNumbers() {
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "This is not a phone number", "NZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "1 Still not a number", "NZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "1 MICROSOFT", "NZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "12 MICROSOFT", "NZ")
        util.assertParseFails(ErrorType.TOO_LONG, "01495 72553301873 810104", "GB")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "+---", "DE")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "+***", "DE")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "+*******91", "DE")
        util.assertParseFails(ErrorType.TOO_SHORT_NSN, "+49 0", "DE")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "+210 3456 56789", "NZ")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "+ 00 210 3 331 6005", "NZ")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "123 456 7890", "ZZ")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "123 456 7890", "CS")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "123 456 7890", null)
        util.assertParseFails(ErrorType.TOO_SHORT_AFTER_IDD, "0044------", "GB")
        util.assertParseFails(ErrorType.TOO_SHORT_AFTER_IDD, "0044", "GB")
        util.assertParseFails(ErrorType.TOO_SHORT_AFTER_IDD, "011", "US")
        util.assertParseFails(ErrorType.TOO_SHORT_AFTER_IDD, "0119", "US")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "", "ZZ")
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "tel:555-1234;phone-context=www.google.com", "ZZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "tel:555-1234;phone-context=1-331", "ZZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, ";phone-context=", "ZZ")
    }

    @Test
    fun parseNumbersWithPlusWithNoRegion() {
        assertParses(NZ_NUMBER, "+64 3 331 6005", "ZZ")
        assertParses(NZ_NUMBER, "\uFF0B64 3 331 6005", "ZZ")
        assertParses(NZ_NUMBER, "Tel: +64 3 331 6005", "ZZ")
        assertParses(NZ_NUMBER, "+64 3 331 6005", null)
        assertParses(INTERNATIONAL_TOLL_FREE, "+800 1234 5678", null)
        assertParses(UNIVERSAL_PREMIUM_RATE, "+979 123 456 789", null)
        assertParses(NZ_NUMBER, "tel:03-331-6005;phone-context=+64", "ZZ")
        assertParses(NZ_NUMBER, "  tel:03-331-6005;phone-context=+64", "ZZ")
        assertParses(NZ_NUMBER, "tel:03-331-6005;isub=12345;phone-context=+64", "ZZ")

        val nzNumberWithRawInput = NZ_NUMBER.copy(rawInput = "+64 3 331 6005", countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN)
        assertEquals(nzNumberWithRawInput, util.parse("+64 3 331 6005", "ZZ", keepRawInput = true))
        assertEquals(nzNumberWithRawInput, util.parse("+64 3 331 6005", null, keepRawInput = true))
        assertEquals(nzNumberWithRawInput, util.parse("+64 3 331 6005", keepRawInput = true))
    }

    @Test
    fun parseNumberTooShortIfNationalPrefixStripped() {
        // 8 is the national prefix of Belarus, but stripping it would leave too short a number.
        assertParses(PhoneNumber(375, 8123L), "8123", "BY")
        assertParses(PhoneNumber(375, 81234L), "81234", "BY")
        assertParses(PhoneNumber(375, 812345L), "812345", "BY")
        assertParses(PhoneNumber(375, 123456L), "8123456", "BY")
    }

    @Test
    fun parseExtensions() {
        val nzNumber = PhoneNumber(64, 33316005L, extension = "3456")
        assertParses(nzNumber, "03 331 6005 ext 3456", "NZ")
        assertParses(nzNumber, "03-3316005x3456", "NZ")
        assertParses(nzNumber, "03-3316005 int.3456", "NZ")
        assertParses(nzNumber, "03 3316005 #3456", "NZ")
        // The following do not have an extension.
        assertParses(ALPHA_NUMERIC_NUMBER, "1800 six-flags", "US")
        assertParses(ALPHA_NUMERIC_NUMBER, "1800 SIX FLAGS", "US")
        assertParses(ALPHA_NUMERIC_NUMBER, "0~0 1800 7493 5247", "PL")
        assertParses(ALPHA_NUMERIC_NUMBER, "(1800) 7493.5247", "US")
        assertParses(ALPHA_NUMERIC_NUMBER.copy(extension = "1234"), "0~0 1800 7493 5247 ~1234", "PL")

        val ukNumber = PhoneNumber(44, 2034567890L, extension = "456")
        assertParses(ukNumber, "+44 2034567890x456", "NZ")
        assertParses(ukNumber, "+44 2034567890x456", "GB")
        assertParses(ukNumber, "+44 2034567890 x456", "GB")
        assertParses(ukNumber, "+44 2034567890 X456", "GB")
        assertParses(ukNumber, "+44 2034567890 X 456", "GB")
        assertParses(ukNumber, "+44 2034567890 X  456", "GB")
        assertParses(ukNumber, "+44 2034567890 x 456  ", "GB")
        assertParses(ukNumber, "+44 2034567890  X 456", "GB")
        assertParses(ukNumber, "+44-2034567890;ext=456", "GB")
        assertParses(ukNumber, "tel:2034567890;ext=456;phone-context=+44", "ZZ")
        assertParses(ukNumber, "+442034567890\uFF45\uFF58\uFF54\uFF4E456", "GB")
        assertParses(ukNumber, "+442034567890\uFF58\uFF54\uFF4E456", "GB")
        assertParses(ukNumber, "+442034567890\uFF58\uFF54456", "GB")

        val usWithExtension = PhoneNumber(1, 8009013355L, extension = "7246433")
        assertParses(usWithExtension, "(800) 901-3355 x 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 , ext 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 ; 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355;7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 ,extension 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 ,extensi\u00F3n 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 ,extensio\u0301n 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 , 7246433", "US")
        assertParses(usWithExtension, "(800) 901-3355 ext: 7246433", "US")

        val ruWithExtension = PhoneNumber(7, 4232022511L, extension = "100")
        assertParses(ruWithExtension, "8 (423) 202-25-11, \u0434\u043E\u0431. 100", "RU")
        assertParses(ruWithExtension, "8 (423) 202-25-11 \u0434\u043E\u0431. 100", "RU")
        assertParses(ruWithExtension, "8 (423) 202-25-11, \u0434\u043E\u0431 100", "RU")
        assertParses(ruWithExtension, "8 (423) 202-25-11 \u0434\u043E\u0431 100", "RU")
        assertParses(ruWithExtension, "8 (423) 202-25-11\u0434\u043E\u0431100", "RU")
        assertParses(ruWithExtension, "8 (423) 202-25-11, \u0414\u041E\u0411. 100", "RU")

        // Only the first of two extensions is kept.
        val usWithTwoExtensionsNumber = PhoneNumber(1, 2121231234L, extension = "508")
        assertParses(usWithTwoExtensionsNumber, "(212)123-1234 x508/x1234", "US")
        assertParses(usWithTwoExtensionsNumber, "(212)123-1234 x508/ x1234", "US")
        assertParses(usWithTwoExtensionsNumber, "(212)123-1234 x508\\x1234", "US")

        // A trailing hash after the extension.
        assertParses(PhoneNumber(1, 6451231234L, extension = "910"), "+1 (645) 123 1234-910#", "US")
        assertParses(PhoneNumber(1, 6451231234L, extension = "910"), "+1 (645) 123 1234 ext. 910#", "US")
    }

    @Test
    fun parseHandlesExtensionLengthLimits() {
        val nzNumber = PhoneNumber(64, 33316005L)
        assertParses(nzNumber.copy(extension = "0"), "tel:+6433316005;ext=0", "NZ")
        assertParses(nzNumber.copy(extension = "01234567890123456789"), "tel:+6433316005;ext=01234567890123456789", "NZ")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "tel:+6433316005;ext=012345678901234567890", "NZ")

        assertParses(nzNumber.copy(extension = "1"), "03 3316005ext:1", "NZ")
        val longExtension = nzNumber.copy(extension = "12345678901234567890")
        assertParses(longExtension, "03 3316005 xtn:12345678901234567890", "NZ")
        assertParses(longExtension, "03 3316005 extension\t12345678901234567890", "NZ")
        assertParses(longExtension, "03 3316005 xtensio:12345678901234567890", "NZ")
        assertParses(longExtension, "03 3316005 xtensi\u00F3n, 12345678901234567890#", "NZ")
        assertParses(longExtension, "03 3316005extension.12345678901234567890", "NZ")
        assertParses(longExtension, "03 3316005 \u0434\u043E\u0431:12345678901234567890", "NZ")
        util.assertParseFails(ErrorType.TOO_LONG, "03 3316005 extension 123456789012345678901", "NZ")

        // Auto-dialing labels.
        val usNumber = PhoneNumber(1, 2679000000L, extension = "123456789012345")
        assertParses(usNumber, "+12679000000,,123456789012345#", "US")
        assertParses(usNumber, "+12679000000;123456789012345#", "US")
        assertParses(PhoneNumber(44, 2034000000L, extension = "123456789"), "+442034000000,,123456789#", "GB")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "+12679000000,,1234567890123456#", "US")

        // Ambiguous characters.
        val shortExtension = nzNumber.copy(extension = "123456789")
        assertParses(shortExtension, "03 3316005 x 123456789", "NZ")
        assertParses(shortExtension, "03 3316005 x. 123456789", "NZ")
        assertParses(shortExtension, "03 3316005 #123456789#", "NZ")
        assertParses(shortExtension, "03 3316005 ~ 123456789", "NZ")
        util.assertParseFails(ErrorType.TOO_LONG, "03 3316005 ~ 1234567890", "NZ")

        // No label at all.
        assertParses(PhoneNumber(1, 1234567890L, extension = "666666"), "+1123-456-7890 666666#", "US")
        assertParses(PhoneNumber(1, 1234567890L, extension = "6"), "+11234567890-6#", "US")
        util.assertParseFails(ErrorType.NOT_A_NUMBER, "+1123-456-7890 7777777#", "US")
    }

    @Test
    fun parseAndKeepRaw() {
        assertEquals(
            ALPHA_NUMERIC_NUMBER.copy(rawInput = "800 six-flags", countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY),
            util.parse("800 six-flags", "US", keepRawInput = true),
        )
        val shorterAlphaNumber = PhoneNumber(1, 8007493524L)
        assertEquals(
            shorterAlphaNumber.copy(rawInput = "1800 six-flag", countryCodeSource = CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN),
            util.parse("1800 six-flag", "US", keepRawInput = true),
        )
        assertEquals(
            shorterAlphaNumber.copy(rawInput = "+1800 six-flag", countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN),
            util.parse("+1800 six-flag", "NZ", keepRawInput = true),
        )
        assertEquals(
            shorterAlphaNumber.copy(rawInput = "001800 six-flag", countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_IDD),
            util.parse("001800 six-flag", "NZ", keepRawInput = true),
        )
        // A deprecated region code is not allowed.
        util.assertParseFails(ErrorType.INVALID_COUNTRY_CODE, "123 456 7890", "CS", keepRawInput = true)

        assertEquals(
            PhoneNumber(
                82,
                22123456L,
                rawInput = "08122123456",
                countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY,
                preferredDomesticCarrierCode = "81",
            ),
            util.parse("08122123456", "KR", keepRawInput = true),
        )
        // Without keeping the raw input none of the three fields is set.
        assertEquals(PhoneNumber(82, 22123456L), util.parse("08122123456", "KR"))
    }

    @Test
    fun parseItalianLeadingZeros() {
        assertParses(PhoneNumber(61, 11L, italianLeadingZero = true), "011", "AU")
        assertParses(PhoneNumber(61, 1L, italianLeadingZero = true, numberOfLeadingZeros = 2), "001", "AU")
        assertParses(PhoneNumber(61, 0L, italianLeadingZero = true, numberOfLeadingZeros = 2), "000", "AU")
        assertParses(PhoneNumber(61, 0L, italianLeadingZero = true, numberOfLeadingZeros = 3), "0000", "AU")
    }

    @Test
    fun parseWithPhoneContext() {
        // The context is a global number prefix.
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=+64", "ZZ")
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=+64;{this isn't part of phone-context anymore!}", "ZZ")
        assertParses(PhoneNumber(64, 3033316005L), "tel:033316005;phone-context=+64-3", "ZZ")
        assertParses(PhoneNumber(55, 5033316005L), "tel:033316005;phone-context=+(555)", "ZZ")
        assertParses(PhoneNumber(1, 23033316005L), "tel:033316005;phone-context=+-1-2.3()", "ZZ")

        // The context is a domain.
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=abc.nz", "NZ")
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=www.PHONE-numb3r.com", "NZ")
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=a", "NZ")
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=3phone.J.", "NZ")
        assertParses(NZ_NUMBER, "tel:033316005;phone-context=a--z", "NZ")

        for (invalid in listOf("", "+", "64", "++64", "+abc", ".", "3phone", "a-.nz", "a{b}c")) {
            util.assertParseFails(ErrorType.NOT_A_NUMBER, "tel:033316005;phone-context=$invalid", "ZZ")
        }
    }

    @Test
    fun countryWithNoNumberDesc() {
        // Andorra has no number description in the test metadata, so only formatting applies.
        val adNumber = PhoneNumber(376, 12345L)
        assertEquals("+376 12345", util.format(adNumber, PhoneNumberFormat.INTERNATIONAL))
        assertEquals("+37612345", util.format(adNumber, PhoneNumberFormat.E164))
        assertEquals("12345", util.format(adNumber, PhoneNumberFormat.NATIONAL))
        assertEquals(PhoneNumberType.UNKNOWN, util.getNumberType(adNumber))
        assertFalse(util.isValidNumber(adNumber))

        // Dialing a US number from within Andorra.
        assertEquals("00 1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, "AD"))
    }

    @Test
    fun tryParseReturnsTheNumberOrTheReason() {
        assertEquals(NZ_NUMBER, util.tryParse("03 331 6005", "NZ").getOrNull())
        val failure = util.tryParse("This is not a phone number", "NZ")
        assertTrue(failure is ParseResult.Failure)
        assertEquals(ErrorType.NOT_A_NUMBER, failure.errorType)
        assertTrue(failure.message.isNotEmpty())
        assertNull(failure.getOrNull())
    }
}

package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.PhoneNumberFormat.E164
import net.momsplate.kmpphonenumber.PhoneNumberFormat.INTERNATIONAL
import net.momsplate.kmpphonenumber.PhoneNumberFormat.NATIONAL
import net.momsplate.kmpphonenumber.PhoneNumberFormat.RFC3966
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

/** Formatting against upstream's test metadata; cases and expected values are upstream's. */
class PhoneNumberUtilFormattingTest {
    private val util = testUtil

    @Test
    fun formatUSNumber() {
        assertEquals("650 253 0000", util.format(US_NUMBER, NATIONAL))
        assertEquals("+1 650 253 0000", util.format(US_NUMBER, INTERNATIONAL))
        assertEquals("800 253 0000", util.format(US_TOLLFREE, NATIONAL))
        assertEquals("+1 800 253 0000", util.format(US_TOLLFREE, INTERNATIONAL))
        assertEquals("900 253 0000", util.format(US_PREMIUM, NATIONAL))
        assertEquals("+1 900 253 0000", util.format(US_PREMIUM, INTERNATIONAL))
        assertEquals("tel:+1-900-253-0000", util.format(US_PREMIUM, RFC3966))
        // Numbers with all zeros in the national number get their raw input, if any.
        assertEquals("000-000-0000", util.format(US_SPOOF_WITH_RAW_INPUT, NATIONAL))
        assertEquals("0", util.format(US_SPOOF, NATIONAL))
    }

    @Test
    fun formatAUShortCodeNumber() {
        assertEquals("+61000", util.format(util.parse("000", "AU"), E164))
        assertEquals("+61000", util.format(util.parse("000", "AU", keepRawInput = true), E164))
        assertEquals("+675000", util.format(PhoneNumber(675, 0L, rawInput = "+675000"), E164))
    }

    @Test
    fun formatIntoAStringBuilderReplacesItsContents() {
        val builder = StringBuilder("stale")
        util.format(US_NUMBER, INTERNATIONAL, builder)
        assertEquals("+1 650 253 0000", builder.toString())
        util.format(US_SPOOF_WITH_RAW_INPUT, NATIONAL, builder)
        assertEquals("0", builder.toString())
    }

    @Test
    fun formatBSNumber() {
        assertEquals("242 365 1234", util.format(BS_NUMBER, NATIONAL))
        assertEquals("+1 242 365 1234", util.format(BS_NUMBER, INTERNATIONAL))
    }

    @Test
    fun formatGBNumber() {
        assertEquals("(020) 7031 3000", util.format(GB_NUMBER, NATIONAL))
        assertEquals("+44 20 7031 3000", util.format(GB_NUMBER, INTERNATIONAL))
        assertEquals("(07912) 345 678", util.format(GB_MOBILE, NATIONAL))
        assertEquals("+44 7912 345 678", util.format(GB_MOBILE, INTERNATIONAL))
    }

    @Test
    fun formatDENumber() {
        var deNumber = PhoneNumber(49, 301234L)
        assertEquals("030/1234", util.format(deNumber, NATIONAL))
        assertEquals("+49 30/1234", util.format(deNumber, INTERNATIONAL))
        assertEquals("tel:+49-30-1234", util.format(deNumber, RFC3966))

        deNumber = PhoneNumber(49, 291123L)
        assertEquals("0291 123", util.format(deNumber, NATIONAL))
        assertEquals("+49 291 123", util.format(deNumber, INTERNATIONAL))

        deNumber = PhoneNumber(49, 29112345678L)
        assertEquals("0291 12345678", util.format(deNumber, NATIONAL))
        assertEquals("+49 291 12345678", util.format(deNumber, INTERNATIONAL))

        deNumber = PhoneNumber(49, 912312345L)
        assertEquals("09123 12345", util.format(deNumber, NATIONAL))
        assertEquals("+49 9123 12345", util.format(deNumber, INTERNATIONAL))

        deNumber = PhoneNumber(49, 80212345L)
        assertEquals("08021 2345", util.format(deNumber, NATIONAL))
        assertEquals("+49 8021 2345", util.format(deNumber, INTERNATIONAL))

        // No formatting rule matches, so the number comes out ungrouped.
        assertEquals("1234", util.format(DE_SHORT_NUMBER, NATIONAL))
        assertEquals("+49 1234", util.format(DE_SHORT_NUMBER, INTERNATIONAL))

        assertEquals("04134 1234", util.format(PhoneNumber(49, 41341234L), NATIONAL))
    }

    @Test
    fun formatITNumber() {
        assertEquals("02 3661 8300", util.format(IT_NUMBER, NATIONAL))
        assertEquals("+39 02 3661 8300", util.format(IT_NUMBER, INTERNATIONAL))
        assertEquals("+390236618300", util.format(IT_NUMBER, E164))
        assertEquals("345 678 901", util.format(IT_MOBILE, NATIONAL))
        assertEquals("+39 345 678 901", util.format(IT_MOBILE, INTERNATIONAL))
        assertEquals("+39345678901", util.format(IT_MOBILE, E164))
    }

    @Test
    fun formatAUNumber() {
        assertEquals("02 3661 8300", util.format(AU_NUMBER, NATIONAL))
        assertEquals("+61 2 3661 8300", util.format(AU_NUMBER, INTERNATIONAL))
        assertEquals("+61236618300", util.format(AU_NUMBER, E164))

        val auNumber = PhoneNumber(61, 1800123456L)
        assertEquals("1800 123 456", util.format(auNumber, NATIONAL))
        assertEquals("+61 1800 123 456", util.format(auNumber, INTERNATIONAL))
        assertEquals("+611800123456", util.format(auNumber, E164))
    }

    @Test
    fun formatARNumber() {
        assertEquals("011 8765-4321", util.format(AR_NUMBER, NATIONAL))
        assertEquals("+54 11 8765-4321", util.format(AR_NUMBER, INTERNATIONAL))
        assertEquals("+541187654321", util.format(AR_NUMBER, E164))
        assertEquals("011 15 8765-4321", util.format(AR_MOBILE, NATIONAL))
        assertEquals("+54 9 11 8765 4321", util.format(AR_MOBILE, INTERNATIONAL))
        assertEquals("+5491187654321", util.format(AR_MOBILE, E164))
    }

    @Test
    fun formatMXNumber() {
        assertEquals("045 234 567 8900", util.format(MX_MOBILE1, NATIONAL))
        assertEquals("+52 1 234 567 8900", util.format(MX_MOBILE1, INTERNATIONAL))
        assertEquals("+5212345678900", util.format(MX_MOBILE1, E164))
        assertEquals("045 55 1234 5678", util.format(MX_MOBILE2, NATIONAL))
        assertEquals("+52 1 55 1234 5678", util.format(MX_MOBILE2, INTERNATIONAL))
        assertEquals("+5215512345678", util.format(MX_MOBILE2, E164))
        assertEquals("01 33 1234 5678", util.format(MX_NUMBER1, NATIONAL))
        assertEquals("+52 33 1234 5678", util.format(MX_NUMBER1, INTERNATIONAL))
        assertEquals("+523312345678", util.format(MX_NUMBER1, E164))
        assertEquals("01 821 123 4567", util.format(MX_NUMBER2, NATIONAL))
        assertEquals("+52 821 123 4567", util.format(MX_NUMBER2, INTERNATIONAL))
        assertEquals("+528211234567", util.format(MX_NUMBER2, E164))
    }

    @Test
    fun formatOutOfCountryCallingNumber() {
        assertEquals("00 1 900 253 0000", util.formatOutOfCountryCallingNumber(US_PREMIUM, "DE"))
        assertEquals("1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, "BS"))
        assertEquals("00 1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, "PL"))
        assertEquals("011 44 7912 345 678", util.formatOutOfCountryCallingNumber(GB_MOBILE, "US"))
        assertEquals("00 49 1234", util.formatOutOfCountryCallingNumber(DE_SHORT_NUMBER, "GB"))
        // German numbers dialed within Germany lose the calling code.
        assertEquals("1234", util.formatOutOfCountryCallingNumber(DE_SHORT_NUMBER, "DE"))
        assertEquals("011 39 02 3661 8300", util.formatOutOfCountryCallingNumber(IT_NUMBER, "US"))
        assertEquals("02 3661 8300", util.formatOutOfCountryCallingNumber(IT_NUMBER, "IT"))
        assertEquals("+39 02 3661 8300", util.formatOutOfCountryCallingNumber(IT_NUMBER, "SG"))
        assertEquals("6521 8000", util.formatOutOfCountryCallingNumber(SG_NUMBER, "SG"))
        assertEquals("011 54 9 11 8765 4321", util.formatOutOfCountryCallingNumber(AR_MOBILE, "US"))
        assertEquals("011 800 1234 5678", util.formatOutOfCountryCallingNumber(INTERNATIONAL_TOLL_FREE, "US"))

        val arNumberWithExtn = AR_MOBILE.copy(extension = "1234")
        assertEquals("011 54 9 11 8765 4321 ext. 1234", util.formatOutOfCountryCallingNumber(arNumberWithExtn, "US"))
        assertEquals("0011 54 9 11 8765 4321 ext. 1234", util.formatOutOfCountryCallingNumber(arNumberWithExtn, "AU"))
        assertEquals("011 15 8765-4321 ext. 1234", util.formatOutOfCountryCallingNumber(arNumberWithExtn, "AR"))
    }

    @Test
    fun formatOutOfCountryWithInvalidRegion() {
        assertEquals("+1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, "AQ"))
        assertEquals("+1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, "001"))
        assertEquals("+1 650 253 0000", util.formatOutOfCountryCallingNumber(US_NUMBER, null))
    }

    @Test
    fun formatOutOfCountryWithPreferredIntlPrefix() {
        // Australia has several international prefixes and a preferred one.
        assertEquals("0011 39 02 3661 8300", util.formatOutOfCountryCallingNumber(IT_NUMBER, "AU"))
        assertEquals("8~10 39 02 3661 8300", util.formatOutOfCountryCallingNumber(IT_NUMBER, "UZ"))
    }

    @Test
    fun formatOutOfCountryKeepingAlphaChars() {
        var alphaNumericNumber = PhoneNumber(1, 8007493524L, rawInput = "1800 six-flag")
        assertEquals("0011 1 800 SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "1-800-SIX-flag")
        assertEquals("0011 1 800-SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "Call us from UK: 00 1 800 SIX-flag")
        assertEquals("0011 1 800 SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "800 SIX-flag")
        assertEquals("0011 1 800 SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        // Within NANPA.
        assertEquals("1 800 SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "US"))
        assertEquals("1 800 SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "BS"))

        // With an extension.
        val alphaNumericNumberWithExtn = util.parse("800 SIX-flag ext. 1234", "US", keepRawInput = true)
        assertEquals("0011 1 800 SIX-FLAG extn. 1234", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumberWithExtn, "AU"))

        // Without raw input.
        alphaNumericNumber = alphaNumericNumber.copy(rawInput = null)
        assertEquals("00 1 800 749 3524", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "DE"))

        // Dialing within the same country.
        alphaNumericNumber = PhoneNumber(61, 827493524L, rawInput = "+61 82749-FLAG")
        assertEquals("082749-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        alphaNumericNumber = alphaNumericNumber.copy(rawInput = "082749-FLAG")
        assertEquals("082749-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        // No national prefix is added for this Australian number.
        alphaNumericNumber = alphaNumericNumber.copy(nationalNumber = 18007493524L, rawInput = "1-800-SIX-flag")
        assertEquals("1-800-SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AU"))

        // The metadata of the calling region decides how the number is written.
        alphaNumericNumber = alphaNumericNumber.copy(nationalNumber = 1800749352L)
        assertEquals("1800 749 352", util.formatOutOfCountryCallingNumber(alphaNumericNumber, "AU"))

        // Several international prefixes, or an invalid region.
        assertEquals("+61 1-800-SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "SG"))
        assertEquals("+61 1-800-SIX-FLAG", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AQ"))

        // An invalid country calling code.
        alphaNumericNumber = PhoneNumber(0, 18007493524L, rawInput = "1-800-SIX-flag")
        assertEquals("1-800-SIX-flag", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "DE"))

        // Too few digits to find the national number in the raw input.
        alphaNumericNumber = PhoneNumber(1, 80749L, rawInput = "180-SIX")
        assertEquals("00 1 180-SIX", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "DE"))
        assertEquals("+1 180-SIX", util.formatOutOfCountryKeepingAlphaChars(alphaNumericNumber, "AQ"))
    }

    @Test
    fun formatWithCarrierCode() {
        val arMobile = PhoneNumber(54, 92234654321L)
        assertEquals("02234 65-4321", util.format(arMobile, NATIONAL))
        assertEquals("02234 14 65-4321", util.formatNationalNumberWithCarrierCode(arMobile, "14"))
        assertEquals("02234 65-4321", util.formatNationalNumberWithCarrierCode(arMobile, ""))
        assertEquals("+5492234654321", util.format(arMobile, E164))
        // The US has no carrier code formatting.
        assertEquals("650 253 0000", util.formatNationalNumberWithCarrierCode(US_NUMBER, "15"))
        // An invalid country calling code.
        assertEquals("12345", util.formatNationalNumberWithCarrierCode(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT, "89"))
    }

    @Test
    fun formatWithPreferredCarrierCode() {
        var arNumber = PhoneNumber(54, 91234125678L)
        assertEquals("01234 15 12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        assertEquals("01234 12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, ""))
        arNumber = arNumber.copy(preferredDomesticCarrierCode = "19")
        assertEquals("01234 12-5678", util.format(arNumber, NATIONAL))
        assertEquals("01234 19 12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        assertEquals("01234 19 12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, ""))
        // A blank carrier code is still used; an empty one is not.
        arNumber = arNumber.copy(preferredDomesticCarrierCode = " ")
        assertEquals("01234   12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))
        arNumber = arNumber.copy(preferredDomesticCarrierCode = "")
        assertEquals("01234 15 12-5678", util.formatNationalNumberWithPreferredCarrierCode(arNumber, "15"))

        val usNumber = PhoneNumber(1, 4241231234L, preferredDomesticCarrierCode = "99")
        assertEquals("424 123 1234", util.format(usNumber, NATIONAL))
        assertEquals("424 123 1234", util.formatNationalNumberWithPreferredCarrierCode(usNumber, "15"))
    }

    @Test
    fun formatNumberForMobileDialing() {
        // Numbers are dialed nationally where possible.
        assertEquals("6012345678", util.formatNumberForMobileDialing(CO_FIXED_LINE, "CO", false))
        assertEquals("030123456", util.formatNumberForMobileDialing(DE_NUMBER, "DE", false))
        assertEquals("+4930123456", util.formatNumberForMobileDialing(DE_NUMBER, "CH", false))
        val deNumberWithExtn = DE_NUMBER.copy(extension = "1234")
        assertEquals("030123456", util.formatNumberForMobileDialing(deNumberWithExtn, "DE", false))
        assertEquals("+4930123456", util.formatNumberForMobileDialing(deNumberWithExtn, "CH", false))

        // US toll-free numbers cannot be dialed from outside the US.
        assertEquals("800 253 0000", util.formatNumberForMobileDialing(US_TOLLFREE, "US", true))
        assertEquals("", util.formatNumberForMobileDialing(US_TOLLFREE, "CN", true))
        assertEquals("+1 650 253 0000", util.formatNumberForMobileDialing(US_NUMBER, "US", true))
        val usNumberWithExtn = US_NUMBER.copy(extension = "1234")
        assertEquals("+1 650 253 0000", util.formatNumberForMobileDialing(usNumberWithExtn, "US", true))

        assertEquals("8002530000", util.formatNumberForMobileDialing(US_TOLLFREE, "US", false))
        assertEquals("", util.formatNumberForMobileDialing(US_TOLLFREE, "CN", false))
        assertEquals("+16502530000", util.formatNumberForMobileDialing(US_NUMBER, "US", false))
        assertEquals("+16502530000", util.formatNumberForMobileDialing(usNumberWithExtn, "US", false))

        // An invalid US number, which is one digit too long.
        assertEquals("+165025300001", util.formatNumberForMobileDialing(US_LONG_NUMBER, "US", false))
        assertEquals("+1 65025300001", util.formatNumberForMobileDialing(US_LONG_NUMBER, "US", true))

        // Star numbers, in both formats.
        assertEquals("*2345", util.formatNumberForMobileDialing(JP_STAR_NUMBER, "JP", false))
        assertEquals("*2345", util.formatNumberForMobileDialing(JP_STAR_NUMBER, "JP", true))

        assertEquals("+80012345678", util.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, "JP", false))
        assertEquals("+800 1234 5678", util.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, "JP", true))

        // UAE numbers beginning with 600 (classified as UAN) need to be dialed without +971.
        assertEquals("+971600123456", util.formatNumberForMobileDialing(AE_UAN, "JP", false))
        assertEquals("600123456", util.formatNumberForMobileDialing(AE_UAN, "AE", false))

        assertEquals("+523312345678", util.formatNumberForMobileDialing(MX_NUMBER1, "MX", false))
        assertEquals("+523312345678", util.formatNumberForMobileDialing(MX_NUMBER1, "US", false))

        assertEquals("+998612201234", util.formatNumberForMobileDialing(UZ_FIXED_LINE, "UZ", false))
        assertEquals("+998950123456", util.formatNumberForMobileDialing(UZ_MOBILE, "UZ", false))
        assertEquals("+998950123456", util.formatNumberForMobileDialing(UZ_MOBILE, "US", false))

        // Non-geographical numbers are always dialed in international format.
        assertEquals("+80012345678", util.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, "US", false))
        assertEquals("+80012345678", util.formatNumberForMobileDialing(INTERNATIONAL_TOLL_FREE, "001", false))

        // Short numbers can only be dialed within their own region.
        val deShortNumber = PhoneNumber(49, 123L)
        assertEquals("123", util.formatNumberForMobileDialing(deShortNumber, "DE", false))
        assertEquals("", util.formatNumberForMobileDialing(deShortNumber, "IT", false))

        // NANPA numbers are dialed in international format from other NANPA regions.
        assertEquals("+16502530000", util.formatNumberForMobileDialing(US_NUMBER, "US", false))
        assertEquals("+16502530000", util.formatNumberForMobileDialing(US_NUMBER, "CA", false))
        assertEquals("+16502530000", util.formatNumberForMobileDialing(US_NUMBER, "BR", false))
        val usShortNumber = PhoneNumber(1, 911L)
        assertEquals("911", util.formatNumberForMobileDialing(usShortNumber, "US", false))
        assertEquals("", util.formatNumberForMobileDialing(usShortNumber, "CA", false))
        assertEquals("", util.formatNumberForMobileDialing(usShortNumber, "BR", false))

        // Australian short numbers with leading zeros.
        val auNumber = PhoneNumber(61, 0L, italianLeadingZero = true, numberOfLeadingZeros = 2)
        assertEquals("000", util.formatNumberForMobileDialing(auNumber, "AU", false))
        assertEquals("", util.formatNumberForMobileDialing(auNumber, "NZ", false))

        // An unknown country calling code yields the raw input, if any.
        assertEquals("", util.formatNumberForMobileDialing(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT, "US", false))
        assertEquals("2 12345", util.formatNumberForMobileDialing(UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT.copy(rawInput = "2 12345"), "US", false))
    }

    @Test
    fun formatByPattern() {
        var newNumFormat = NumberFormat(pattern = "(\\d{3})(\\d{3})(\\d{4})", format = "(\$1) \$2-\$3")
        assertEquals("(650) 253-0000", util.formatByPattern(US_NUMBER, NATIONAL, listOf(newNumFormat)))
        assertEquals("+1 (650) 253-0000", util.formatByPattern(US_NUMBER, INTERNATIONAL, listOf(newNumFormat)))
        assertEquals("tel:+1-650-712-9823", util.formatByPattern(PhoneNumber(1, 6507129823L), RFC3966, listOf(newNumFormat)))

        // $NP is replaced by the national prefix and $FG by the first group.
        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "\$NP (\$FG)", format = "\$1 \$2-\$3")
        assertEquals("1 (242) 365-1234", util.formatByPattern(BS_NUMBER, NATIONAL, listOf(newNumFormat)))
        assertEquals("+1 242 365-1234", util.formatByPattern(BS_NUMBER, INTERNATIONAL, listOf(newNumFormat)))

        newNumFormat = newNumFormat.copy(pattern = "(\\d{2})(\\d{5})(\\d{3})", format = "\$1-\$2 \$3")
        assertEquals("02-36618 300", util.formatByPattern(IT_NUMBER, NATIONAL, listOf(newNumFormat)))
        assertEquals("+39 02-36618 300", util.formatByPattern(IT_NUMBER, INTERNATIONAL, listOf(newNumFormat)))

        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "\$NP\$FG", pattern = "(\\d{2})(\\d{4})(\\d{4})", format = "\$1 \$2 \$3")
        assertEquals("020 7031 3000", util.formatByPattern(GB_NUMBER, NATIONAL, listOf(newNumFormat)))

        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "(\$NP\$FG)")
        assertEquals("(020) 7031 3000", util.formatByPattern(GB_NUMBER, NATIONAL, listOf(newNumFormat)))

        newNumFormat = newNumFormat.copy(nationalPrefixFormattingRule = "")
        assertEquals("20 7031 3000", util.formatByPattern(GB_NUMBER, NATIONAL, listOf(newNumFormat)))
        assertEquals("+44 20 7031 3000", util.formatByPattern(GB_NUMBER, INTERNATIONAL, listOf(newNumFormat)))

        // No pattern applies, so the number is left ungrouped.
        assertEquals("6502530000", util.formatByPattern(US_NUMBER, NATIONAL, emptyList()))
    }

    @Test
    fun formatE164Number() {
        assertEquals("+16502530000", util.format(US_NUMBER, E164))
        assertEquals("+4930123456", util.format(DE_NUMBER, E164))
        assertEquals("+80012345678", util.format(INTERNATIONAL_TOLL_FREE, E164))
    }

    @Test
    fun formatNumberWithExtension() {
        val nzNumber = NZ_NUMBER.copy(extension = "1234")
        // The default extension prefix.
        assertEquals("03-331 6005 ext. 1234", util.format(nzNumber, NATIONAL))
        assertEquals("tel:+64-3-331-6005;ext=1234", util.format(nzNumber, RFC3966))
        // The US has its own extension prefix in the test metadata.
        assertEquals("650 253 0000 extn. 4567", util.format(US_NUMBER.copy(extension = "4567"), NATIONAL))
        assertEquals("+16502530000", util.format(US_NUMBER.copy(extension = "4567"), E164))
    }

    @Test
    fun formatInOriginalFormat() {
        fun original(text: String, region: String) = util.formatInOriginalFormat(util.parse(text, region, keepRawInput = true), region)

        assertEquals("+44 20 8765 4321", original("+442087654321", "GB"))
        assertEquals("(020) 8765 4321", original("02087654321", "GB"))
        assertEquals("011 44 20 8765 4321", original("011442087654321", "US"))
        assertEquals("44 20 8765 4321", original("442087654321", "GB"))

        // Without raw input the national format is used.
        val number5 = util.parse("+442087654321", "GB")
        assertEquals("(020) 8765 4321", util.formatInOriginalFormat(number5, "GB"))

        // Invalid numbers with a formatting rule are formatted.
        assertEquals("734 567 8901", original("7345678901", "US"))
        // US is not a leading zero country, and the leading zero makes the number invalid.
        assertEquals("0734567 8901", original("0734567 8901", "US"))
        // The raw input is returned for an invalid number without a formatting rule.
        assertEquals("02-4567-8900", original("02-4567-8900", "KR"))

        assertEquals("011 800 1234 5678", original("01180012345678", "US"))
        assertEquals("+800 1234 5678", original("+80012345678", "KR"))

        // US local numbers are formatted, as there is a rule for them.
        assertEquals("253 0000", original("2530000", "US"))
        assertEquals("1 800 345 6789", original("18003456789", "US"))
        assertEquals("20 8765 4321", original("2087654321", "GB"))
        // The number was parsed without raw input, so the national format is used.
        assertEquals("(020) 8765 4321", util.formatInOriginalFormat(number5, "GB"))

        assertEquals("01 33 1234 5678", original("013312345678", "MX"))
        assertEquals("33 1234 5678", original("3312345678", "MX"))
        assertEquals("02 1234 5678", original("0212345678", "IT"))
        assertEquals("0077-7012", original("00777012", "JP"))
        assertEquals("0777012", original("0777012", "JP"))
        assertEquals("012 3121286979", original("012 3121286979", "BR"))

        // The default national prefix of this number is 01, but 044 was entered: keep the input.
        assertEquals("044(33)1234-5678", original("044(33)1234-5678", "MX"))
        assertEquals("045 33 1234 5678", original("045(33)1234-5678", "MX"))

        // 0012 is not the preferred international prefix of Australia, so the input is kept.
        assertEquals("0012 16502530000", original("0012 16502530000", "AU"))
        assertEquals("0011 1 650 253 0000", original("0011 16502530000", "AU"))

        // The star is kept.
        assertEquals("*1234", original("*1234", "JP"))
        assertEquals("1234", original("1234", "JP"))

        // A number that was not parsed keeps the national format.
        assertEquals("650253000", util.formatInOriginalFormat(US_SHORT_BY_ONE_NUMBER, "US"))
    }
}

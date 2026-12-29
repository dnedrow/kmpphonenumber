/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.NumberParseException
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream's `PhoneNumberUtilTest`: parsing.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamParsingTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun parseNationalNumber() {
        // National prefix attached.
        assertEquals(NZ_NUMBER, phoneUtil.parse("033316005", RegionCode.NZ))
        // Some fields are not filled in by parse, but only by parseAndKeepRawInput.
        // Upstream checks hasCountryCodeSource() and the UNSPECIFIED default; in the port an unset
        // country code source is null.
        assertNull(NZ_NUMBER.countryCodeSource)

        assertEquals(NZ_NUMBER, phoneUtil.parse("33316005", RegionCode.NZ))
        // National prefix attached and some formatting present.
        assertEquals(NZ_NUMBER, phoneUtil.parse("03-331 6005", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("03 331 6005", RegionCode.NZ))
        // Test parsing RFC3966 format with a phone context.
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:03-331-6005;phone-context=+64", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:331-6005;phone-context=+64-3", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:331-6005;phone-context=+64-3", RegionCode.US))
        assertEquals(NZ_NUMBER, phoneUtil.parse(
            "My number is tel:03-331-6005;phone-context=+64", RegionCode.NZ))
        // Test parsing RFC3966 format with optional user-defined parameters. The parameters will appear
        // after the context if present.
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:03-331-6005;phone-context=+64;a=%A1",
            RegionCode.NZ))
        // Test parsing RFC3966 with an ISDN subaddress.
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:03-331-6005;isub=12345;phone-context=+64",
            RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:+64-3-331-6005;isub=12345", RegionCode.NZ))
        // Test parsing RFC3966 with "tel:" missing.
        assertEquals(NZ_NUMBER, phoneUtil.parse("03-331-6005;phone-context=+64", RegionCode.NZ))
        // Testing international prefixes.
        // Should strip country calling code.
        assertEquals(NZ_NUMBER, phoneUtil.parse("0064 3 331 6005", RegionCode.NZ))
        // Try again, but this time we have an international number with Region Code US. It should
        // recognise the country calling code and parse accordingly.
        assertEquals(NZ_NUMBER, phoneUtil.parse("01164 3 331 6005", RegionCode.US))
        assertEquals(NZ_NUMBER, phoneUtil.parse("+64 3 331 6005", RegionCode.US))
        // We should ignore the leading plus here, since it is not followed by a valid country code but
        // instead is followed by the IDD for the US.
        assertEquals(NZ_NUMBER, phoneUtil.parse("+01164 3 331 6005", RegionCode.US))
        assertEquals(NZ_NUMBER, phoneUtil.parse("+0064 3 331 6005", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("+ 00 64 3 331 6005", RegionCode.NZ))

        assertEquals(US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=www.google.com", RegionCode.US))
        assertEquals(US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;isub=12345;phone-context=www.google.com", RegionCode.US))
        assertEquals(US_LOCAL_NUMBER,
            phoneUtil.parse("tel:2530000;isub=12345;phone-context=1234.com", RegionCode.US))

        val nzNumber = PhoneNumber(countryCode = 64, nationalNumber = 64123456L)
        assertEquals(nzNumber, phoneUtil.parse("64(0)64123456", RegionCode.NZ))
        // Check that using a "/" is fine in a phone number.
        assertEquals(DE_NUMBER, phoneUtil.parse("301/23456", RegionCode.DE))

        // Check it doesn't use the '1' as a country calling code when parsing if the phone number was
        // already possible.
        val usNumber = PhoneNumber(countryCode = 1, nationalNumber = 1234567890L)
        assertEquals(usNumber, phoneUtil.parse("123-456-7890", RegionCode.US))

        // Test star numbers. Although this is not strictly valid, we would like to make sure we can
        // parse the output we produce when formatting the number.
        assertEquals(JP_STAR_NUMBER, phoneUtil.parse("+81 *2345", RegionCode.JP))

        var shortNumber = PhoneNumber(countryCode = 64, nationalNumber = 12L)
        assertEquals(shortNumber, phoneUtil.parse("12", RegionCode.NZ))

        // Test for short-code with leading zero for a country which has 0 as national prefix. Ensure
        // it's not interpreted as national prefix if the remaining number length is local-only in
        // terms of length. Example: In GB, length 6-7 are only possible local-only.
        shortNumber = shortNumber.copy(
            countryCode = 44,
            nationalNumber = 123456,
            italianLeadingZero = true,
        )
        assertEquals(shortNumber, phoneUtil.parse("0123456", RegionCode.GB))
    }

    @Test
    fun parseNumberWithAlphaCharacters() {
        // Test case with alpha characters.
        val tollfreeNumber = PhoneNumber(countryCode = 64, nationalNumber = 800332005L)
        assertEquals(tollfreeNumber, phoneUtil.parse("0800 DDA 005", RegionCode.NZ))
        val premiumNumber = PhoneNumber(countryCode = 64, nationalNumber = 9003326005L)
        assertEquals(premiumNumber, phoneUtil.parse("0900 DDA 6005", RegionCode.NZ))
        // Not enough alpha characters for them to be considered intentional, so they are stripped.
        assertEquals(premiumNumber, phoneUtil.parse("0900 332 6005a", RegionCode.NZ))
        assertEquals(premiumNumber, phoneUtil.parse("0900 332 600a5", RegionCode.NZ))
        assertEquals(premiumNumber, phoneUtil.parse("0900 332 600A5", RegionCode.NZ))
        assertEquals(premiumNumber, phoneUtil.parse("0900 a332 600A5", RegionCode.NZ))
    }

    @Test
    fun parseMaliciousInput() {
        // Lots of leading + signs before the possible number.
        val maliciousNumber = StringBuilder(6000)
        for (i in 0 until 6000) {
            maliciousNumber.append('+')
        }
        maliciousNumber.append("12222-33-244 extensioB 343+")
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + maliciousNumber,
            ) {
                phoneUtil.parse(maliciousNumber.toString(), RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_LONG,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        val maliciousNumberWithAlmostExt = StringBuilder(6000)
        for (i in 0 until 350) {
            maliciousNumberWithAlmostExt.append("200")
        }
        maliciousNumberWithAlmostExt.append(" extensiOB 345")
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + maliciousNumberWithAlmostExt,
            ) {
                phoneUtil.parse(maliciousNumberWithAlmostExt.toString(), RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_LONG,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseRFC3966PhoneContextDomainname() {
        // Domain phone-contexts keep parsing, including labels with single or repeated hyphens.
        assertEquals(US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=www.google.com", RegionCode.US))
        assertEquals(US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=ex--ample.domain.com", RegionCode.US))

        // A long ambiguous domain is rejected. The old label pattern ([alnum]+((\-)*[alnum])*) made
        // backtracking engines in the JS and Python ports of this pattern spend minutes on this
        // input; Java's own matcher prunes it, this pins the rejection and the accepted language.
        val evilContext = StringBuilder(100)
        for (i in 0 until 25) {
            evilContext.append("aa.")
        }
        evilContext.append("aa!")
        run {
            assertFailsWith<NumberParseException>("This should not parse without throwing an exception.") {
                phoneUtil.parse("tel:253-0000;phone-context=" + evilContext, RegionCode.US)
            }
            // Expected this exception.
        }

        // The rewritten label matches alnum runs separated by one or more hyphens, but not labels
        // with leading/trailing hyphens or empty labels.
        val domainname = PhoneNumberUtil.RFC3966_DOMAINNAME_PATTERN
        assertTrue(domainname.matches("a.b.c"))
        assertTrue(domainname.matches("ab-cd.ef"))
        assertTrue(domainname.matches("a--b.c"))
        assertTrue(domainname.matches("example.com."))
        assertFalse(domainname.matches("aa.bb-"))
        assertFalse(domainname.matches("aa..bb"))
        assertFalse(domainname.matches("-aa.bb"))
        assertFalse(domainname.matches("a-.b"))

        // Valid top-level labels containing digits and hyphens (including Punycode TLDs).
        assertEquals(
            US_LOCAL_NUMBER, phoneUtil.parse("tel:253-0000;phone-context=example.c1", RegionCode.US))
        assertEquals(
            US_LOCAL_NUMBER, phoneUtil.parse("tel:253-0000;phone-context=example.b2b", RegionCode.US))
        assertEquals(
            US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=sub.example.a1-b2", RegionCode.US))
        assertEquals(
            US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=example.xn--p1ai", RegionCode.US))
        assertEquals(
            US_LOCAL_NUMBER, phoneUtil.parse("tel:253-0000;phone-context=a.b", RegionCode.US))
        assertEquals(
            US_LOCAL_NUMBER,
            phoneUtil.parse("tel:253-0000;phone-context=www.google.com.", RegionCode.US))
        // Top-level labels starting with or consisting solely of digits must be rejected.
        val invalidTopLabels = listOf(
            "tel:253-0000;phone-context=example.123",
            "tel:253-0000;phone-context=example.1a",
            "tel:253-0000;phone-context=example.-c1",
            "tel:253-0000;phone-context=example.c1-"
        )
        for (input in invalidTopLabels) {
            run {
                val e = assertFailsWith<NumberParseException>(
                    "Should have rejected invalid phone-context domain: " + input,
                ) {
                    phoneUtil.parse(input, RegionCode.US)
                }
                assertEquals(NumberParseException.ErrorType.NOT_A_NUMBER, e.errorType)
            }
        }
    }

    @Test
    fun parseWithInternationalPrefixes() {
        assertEquals(US_NUMBER, phoneUtil.parse("+1 (650) 253-0000", RegionCode.NZ))
        assertEquals(INTERNATIONAL_TOLL_FREE, phoneUtil.parse("011 800 1234 5678", RegionCode.US))
        assertEquals(US_NUMBER, phoneUtil.parse("1-650-253-0000", RegionCode.US))
        // Calling the US number from Singapore by using different service providers
        // 1st test: calling using SingTel IDD service (IDD is 001)
        assertEquals(US_NUMBER, phoneUtil.parse("0011-650-253-0000", RegionCode.SG))
        // 2nd test: calling using StarHub IDD service (IDD is 008)
        assertEquals(US_NUMBER, phoneUtil.parse("0081-650-253-0000", RegionCode.SG))
        // 3rd test: calling using SingTel V019 service (IDD is 019)
        assertEquals(US_NUMBER, phoneUtil.parse("0191-650-253-0000", RegionCode.SG))
        // Calling the US number from Poland
        assertEquals(US_NUMBER, phoneUtil.parse("0~01-650-253-0000", RegionCode.PL))
        // Using "++" at the start.
        assertEquals(US_NUMBER, phoneUtil.parse("++1 (650) 253-0000", RegionCode.PL))
    }

    @Test
    fun parseNonAscii() {
        // Using a full-width plus sign.
        assertEquals(US_NUMBER, phoneUtil.parse("\uFF0B1 (650) 253-0000", RegionCode.SG))
        // Using a soft hyphen U+00AD.
        assertEquals(US_NUMBER, phoneUtil.parse("1 (650) 253\u00AD-0000", RegionCode.US))
        // The whole number, including punctuation, is here represented in full-width form.
        assertEquals(US_NUMBER, phoneUtil.parse("\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09"
              + "\u3000\uFF12\uFF15\uFF13\uFF0D\uFF10\uFF10\uFF10\uFF10",
              RegionCode.SG))
        // Using U+30FC dash instead.
        assertEquals(US_NUMBER, phoneUtil.parse("\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09"
              + "\u3000\uFF12\uFF15\uFF13\u30FC\uFF10\uFF10\uFF10\uFF10",
              RegionCode.SG))

        // Using a very strange decimal digit range (Mongolian digits).
        assertEquals(US_NUMBER, phoneUtil.parse("\u1811 \u1816\u1815\u1810 "
              + "\u1812\u1815\u1813 \u1810\u1810\u1810\u1810",
              RegionCode.US))
    }

    @Test
    fun parseWithLeadingZero() {
        assertEquals(IT_NUMBER, phoneUtil.parse("+39 02-36618 300", RegionCode.NZ))
        assertEquals(IT_NUMBER, phoneUtil.parse("02-36618 300", RegionCode.IT))

        assertEquals(IT_MOBILE, phoneUtil.parse("345 678 901", RegionCode.IT))
    }

    @Test
    fun parseNationalNumberArgentina() {
        // Test parsing mobile numbers of Argentina.
        var arNumber = PhoneNumber(countryCode = 54, nationalNumber = 93435551212L)
        assertEquals(arNumber, phoneUtil.parse("+54 9 343 555 1212", RegionCode.AR))
        assertEquals(arNumber, phoneUtil.parse("0343 15 555 1212", RegionCode.AR))

        arNumber = PhoneNumber(countryCode = 54, nationalNumber = 93715654320L)
        assertEquals(arNumber, phoneUtil.parse("+54 9 3715 65 4320", RegionCode.AR))
        assertEquals(arNumber, phoneUtil.parse("03715 15 65 4320", RegionCode.AR))
        assertEquals(AR_MOBILE, phoneUtil.parse("911 876 54321", RegionCode.AR))

        // Test parsing fixed-line numbers of Argentina.
        assertEquals(AR_NUMBER, phoneUtil.parse("+54 11 8765 4321", RegionCode.AR))
        assertEquals(AR_NUMBER, phoneUtil.parse("011 8765 4321", RegionCode.AR))

        arNumber = PhoneNumber(countryCode = 54, nationalNumber = 3715654321L)
        assertEquals(arNumber, phoneUtil.parse("+54 3715 65 4321", RegionCode.AR))
        assertEquals(arNumber, phoneUtil.parse("03715 65 4321", RegionCode.AR))

        arNumber = PhoneNumber(countryCode = 54, nationalNumber = 2312340000L)
        assertEquals(arNumber, phoneUtil.parse("+54 23 1234 0000", RegionCode.AR))
        assertEquals(arNumber, phoneUtil.parse("023 1234 0000", RegionCode.AR))
    }

    @Test
    fun parseWithXInNumber() {
        // Test that having an 'x' in the phone number at the start is ok and that it just gets removed.
        assertEquals(AR_NUMBER, phoneUtil.parse("01187654321", RegionCode.AR))
        assertEquals(AR_NUMBER, phoneUtil.parse("(0) 1187654321", RegionCode.AR))
        assertEquals(AR_NUMBER, phoneUtil.parse("0 1187654321", RegionCode.AR))
        assertEquals(AR_NUMBER, phoneUtil.parse("(0xx) 1187654321", RegionCode.AR))
        val arFromUs = PhoneNumber(countryCode = 54, nationalNumber = 81429712L)
        // This test is intentionally constructed such that the number of digit after xx is larger than
        // 7, so that the number won't be mistakenly treated as an extension, as we allow extensions up
        // to 7 digits. This assumption is okay for now as all the countries where a carrier selection
        // code is written in the form of xx have a national significant number of length larger than 7.
        assertEquals(arFromUs, phoneUtil.parse("011xx5481429712", RegionCode.US))
    }

    @Test
    fun parseNumbersMexico() {
        // Test parsing fixed-line numbers of Mexico.
        var mxNumber = PhoneNumber(countryCode = 52, nationalNumber = 4499780001L)
        assertEquals(mxNumber, phoneUtil.parse("+52 (449)978-0001", RegionCode.MX))
        assertEquals(mxNumber, phoneUtil.parse("01 (449)978-0001", RegionCode.MX))
        assertEquals(mxNumber, phoneUtil.parse("(449)978-0001", RegionCode.MX))

        // Test parsing mobile numbers of Mexico.
        mxNumber = PhoneNumber(countryCode = 52, nationalNumber = 13312345678L)
        assertEquals(mxNumber, phoneUtil.parse("+52 1 33 1234-5678", RegionCode.MX))
        assertEquals(mxNumber, phoneUtil.parse("044 (33) 1234-5678", RegionCode.MX))
        assertEquals(mxNumber, phoneUtil.parse("045 33 1234-5678", RegionCode.MX))
    }

    @Test
    fun failedParseOnInvalidNumbers() {
        run {
            val sentencePhoneNumber = "This is not a phone number"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + sentencePhoneNumber,
            ) {
                phoneUtil.parse(sentencePhoneNumber, RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val sentencePhoneNumber = "1 Still not a number"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + sentencePhoneNumber,
            ) {
                phoneUtil.parse(sentencePhoneNumber, RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val sentencePhoneNumber = "1 MICROSOFT"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + sentencePhoneNumber,
            ) {
                phoneUtil.parse(sentencePhoneNumber, RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val sentencePhoneNumber = "12 MICROSOFT"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + sentencePhoneNumber,
            ) {
                phoneUtil.parse(sentencePhoneNumber, RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val tooLongPhoneNumber = "01495 72553301873 810104"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + tooLongPhoneNumber,
            ) {
                phoneUtil.parse(tooLongPhoneNumber, RegionCode.GB)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_LONG,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val plusMinusPhoneNumber = "+---"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + plusMinusPhoneNumber,
            ) {
                phoneUtil.parse(plusMinusPhoneNumber, RegionCode.DE)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val plusStar = "+***"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + plusStar,
            ) {
                phoneUtil.parse(plusStar, RegionCode.DE)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val plusStarPhoneNumber = "+*******91"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + plusStarPhoneNumber,
            ) {
                phoneUtil.parse(plusStarPhoneNumber, RegionCode.DE)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val tooShortPhoneNumber = "+49 0"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception " + tooShortPhoneNumber,
            ) {
                phoneUtil.parse(tooShortPhoneNumber, RegionCode.DE)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_SHORT_NSN,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val invalidCountryCode = "+210 3456 56789"
            val e = assertFailsWith<NumberParseException>(
                "This is not a recognised region code: should fail: " + invalidCountryCode,
            ) {
                phoneUtil.parse(invalidCountryCode, RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val plusAndIddAndInvalidCountryCode = "+ 00 210 3 331 6005"
            val e = assertFailsWith<NumberParseException>(
                "This should not parse without throwing an exception.",
            ) {
                phoneUtil.parse(plusAndIddAndInvalidCountryCode, RegionCode.NZ)
            }
            // Expected this exception. 00 is a correct IDD, but 210 is not a valid country code.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "123 456 7890"
            val e = assertFailsWith<NumberParseException>("'Unknown' region code not allowed: should fail.") {
                phoneUtil.parse(someNumber, RegionCode.ZZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "123 456 7890"
            val e = assertFailsWith<NumberParseException>("Deprecated region code not allowed: should fail.") {
                phoneUtil.parse(someNumber, "CS")
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "123 456 7890"
            val e = assertFailsWith<NumberParseException>("Null region code not allowed: should fail.") {
                phoneUtil.parse(someNumber, null)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "0044------"
            val e = assertFailsWith<NumberParseException>("No number provided, only region code: should fail") {
                phoneUtil.parse(someNumber, RegionCode.GB)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_SHORT_AFTER_IDD,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "0044"
            val e = assertFailsWith<NumberParseException>("No number provided, only region code: should fail") {
                phoneUtil.parse(someNumber, RegionCode.GB)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_SHORT_AFTER_IDD,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "011"
            val e = assertFailsWith<NumberParseException>("Only IDD provided - should fail.") {
                phoneUtil.parse(someNumber, RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_SHORT_AFTER_IDD,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val someNumber = "0119"
            val e = assertFailsWith<NumberParseException>("Only IDD provided and then 9 - should fail.") {
                phoneUtil.parse(someNumber, RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_SHORT_AFTER_IDD,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            val emptyNumber = ""
            // Invalid region.
            val e = assertFailsWith<NumberParseException>("Empty string - should fail.") {
                phoneUtil.parse(emptyNumber, RegionCode.ZZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        // Upstream also parses a null string here, with RegionCode.ZZ and with RegionCode.US, and
        // expects NOT_A_NUMBER rather than a null pointer exception. The port takes a non-null
        // CharSequence, so those two cases cannot be written.
        run {
            val domainRfcPhoneContext = "tel:555-1234;phone-context=www.google.com"
            val e = assertFailsWith<NumberParseException>("'Unknown' region code not allowed: should fail.") {
                phoneUtil.parse(domainRfcPhoneContext, RegionCode.ZZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            // This is invalid because no "+" sign is present as part of phone-context. This should not
            // succeed in being parsed.
            val invalidRfcPhoneContext = "tel:555-1234;phone-context=1-331"
            val e = assertFailsWith<NumberParseException>("phone-context is missing '+' sign: should fail.") {
                phoneUtil.parse(invalidRfcPhoneContext, RegionCode.ZZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
        run {
            // Only the phone-context symbol is present, but no data.
            val invalidRfcPhoneContext = ";phone-context="
            val e = assertFailsWith<NumberParseException>("phone-context can't be empty: should fail.") {
                phoneUtil.parse(invalidRfcPhoneContext, RegionCode.ZZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseNumbersWithPlusWithNoRegion() {
        // RegionCode.ZZ is allowed only if the number starts with a '+' - then the country calling code
        // can be calculated.
        assertEquals(NZ_NUMBER, phoneUtil.parse("+64 3 331 6005", RegionCode.ZZ))
        // Test with full-width plus.
        assertEquals(NZ_NUMBER, phoneUtil.parse("\uFF0B64 3 331 6005", RegionCode.ZZ))
        // Test with normal plus but leading characters that need to be stripped.
        assertEquals(NZ_NUMBER, phoneUtil.parse("Tel: +64 3 331 6005", RegionCode.ZZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("+64 3 331 6005", null))
        assertEquals(INTERNATIONAL_TOLL_FREE, phoneUtil.parse("+800 1234 5678", null))
        assertEquals(UNIVERSAL_PREMIUM_RATE, phoneUtil.parse("+979 123 456 789", null))

        // Test parsing RFC3966 format with a phone context.
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:03-331-6005;phone-context=+64", RegionCode.ZZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("  tel:03-331-6005;phone-context=+64", RegionCode.ZZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:03-331-6005;isub=12345;phone-context=+64",
            RegionCode.ZZ))

        val nzNumberWithRawInput = NZ_NUMBER.copy(
            rawInput = "+64 3 331 6005",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )
        assertEquals(nzNumberWithRawInput, phoneUtil.parse("+64 3 331 6005",
                                                                          RegionCode.ZZ, keepRawInput = true))
        // Null is also allowed for the region code in these cases.
        assertEquals(nzNumberWithRawInput, phoneUtil.parse("+64 3 331 6005", null, keepRawInput = true))
    }

    @Test
    fun parseNumberTooShortIfNationalPrefixStripped() {
        // Test that a number whose first digits happen to coincide with the national prefix does not
        // get them stripped if doing so would result in a number too short to be a possible (regular
        // length) phone number for that region.
        var byNumber = PhoneNumber(countryCode = 375, nationalNumber = 8123L)
        assertEquals(byNumber, phoneUtil.parse("8123", RegionCode.BY))
        byNumber = byNumber.copy(nationalNumber = 81234L)
        assertEquals(byNumber, phoneUtil.parse("81234", RegionCode.BY))

        // The prefix doesn't get stripped, since the input is a viable 6-digit number, whereas the
        // result of stripping is only 5 digits.
        byNumber = byNumber.copy(nationalNumber = 812345L)
        assertEquals(byNumber, phoneUtil.parse("812345", RegionCode.BY))

        // The prefix gets stripped, since only 6-digit numbers are possible.
        byNumber = byNumber.copy(nationalNumber = 123456L)
        assertEquals(byNumber, phoneUtil.parse("8123456", RegionCode.BY))
    }

    @Test
    fun parseExtensions() {
        val nzNumber = PhoneNumber(countryCode = 64, nationalNumber = 33316005L, extension = "3456")
        assertEquals(nzNumber, phoneUtil.parse("03 331 6005 ext 3456", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03-3316005x3456", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03-3316005 int.3456", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 #3456", RegionCode.NZ))
        // Test the following do not extract extensions:
        assertEquals(ALPHA_NUMERIC_NUMBER, phoneUtil.parse("1800 six-flags", RegionCode.US))
        assertEquals(ALPHA_NUMERIC_NUMBER, phoneUtil.parse("1800 SIX FLAGS", RegionCode.US))
        assertEquals(ALPHA_NUMERIC_NUMBER, phoneUtil.parse("0~0 1800 7493 5247", RegionCode.PL))
        assertEquals(ALPHA_NUMERIC_NUMBER, phoneUtil.parse("(1800) 7493.5247", RegionCode.US))
        // Check that the last instance of an extension token is matched.
        val extnNumber = ALPHA_NUMERIC_NUMBER.copy(extension = "1234")
        assertEquals(extnNumber, phoneUtil.parse("0~0 1800 7493 5247 ~1234", RegionCode.PL))
        // Verifying bug-fix where the last digit of a number was previously omitted if it was a 0 when
        // extracting the extension. Also verifying a few different cases of extensions.
        val ukNumber = PhoneNumber(
            countryCode = 44,
            nationalNumber = 2034567890L,
            extension = "456",
        )
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890x456", RegionCode.NZ))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890x456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890 x456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890 X456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890 X 456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890 X  456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890 x 456  ", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44 2034567890  X 456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("+44-2034567890;ext=456", RegionCode.GB))
        assertEquals(ukNumber, phoneUtil.parse("tel:2034567890;ext=456;phone-context=+44",
                                               RegionCode.ZZ))
        // Full-width extension, "extn" only.
        assertEquals(ukNumber, phoneUtil.parse("+442034567890\uFF45\uFF58\uFF54\uFF4E456",
                                               RegionCode.GB))
        // "xtn" only.
        assertEquals(ukNumber, phoneUtil.parse("+442034567890\uFF58\uFF54\uFF4E456",
                                               RegionCode.GB))
        // "xt" only.
        assertEquals(ukNumber, phoneUtil.parse("+442034567890\uFF58\uFF54456",
                                               RegionCode.GB))

        var usWithExtension = PhoneNumber(
            countryCode = 1,
            nationalNumber = 8009013355L,
            extension = "7246433",
        )
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355 x 7246433", RegionCode.US))
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355 , ext 7246433", RegionCode.US))
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355 ; 7246433", RegionCode.US))
        // To test an extension character without surrounding spaces.
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355;7246433", RegionCode.US))
        assertEquals(usWithExtension,
                     phoneUtil.parse("(800) 901-3355 ,extension 7246433", RegionCode.US))
        assertEquals(usWithExtension,
                     phoneUtil.parse("(800) 901-3355 ,extensi\u00F3n 7246433", RegionCode.US))
        // Repeat with the small letter o with acute accent created by combining characters.
        assertEquals(usWithExtension,
                     phoneUtil.parse("(800) 901-3355 ,extensio\u0301n 7246433", RegionCode.US))
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355 , 7246433", RegionCode.US))
        assertEquals(usWithExtension, phoneUtil.parse("(800) 901-3355 ext: 7246433", RegionCode.US))
        // Testing Russian extension \u0434\u043E\u0431 with variants found online.
        val ruWithExtension = PhoneNumber(
            countryCode = 7,
            nationalNumber = 4232022511L,
            extension = "100",
        )
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11, \u0434\u043E\u0431. 100", RegionCode.RU))
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11 \u0434\u043E\u0431. 100", RegionCode.RU))
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11, \u0434\u043E\u0431 100", RegionCode.RU))
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11 \u0434\u043E\u0431 100", RegionCode.RU))
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11\u0434\u043E\u0431100", RegionCode.RU))
        // In upper case
        assertEquals(ruWithExtension,
                     phoneUtil.parse("8 (423) 202-25-11, \u0414\u041E\u0411. 100", RegionCode.RU))

        // Test that if a number has two extensions specified, we ignore the second.
        val usWithTwoExtensionsNumber = PhoneNumber(
            countryCode = 1,
            nationalNumber = 2121231234L,
            extension = "508",
        )
        assertEquals(usWithTwoExtensionsNumber, phoneUtil.parse("(212)123-1234 x508/x1234",
                                                                RegionCode.US))
        assertEquals(usWithTwoExtensionsNumber, phoneUtil.parse("(212)123-1234 x508/ x1234",
                                                                RegionCode.US))
        assertEquals(usWithTwoExtensionsNumber, phoneUtil.parse("(212)123-1234 x508\\x1234",
                                                                RegionCode.US))

        // Test parsing numbers in the form (645) 123-1234-910# works, where the last 3 digits before
        // the # are an extension.
        usWithExtension = PhoneNumber(
            countryCode = 1,
            nationalNumber = 6451231234L,
            extension = "910",
        )
        assertEquals(usWithExtension, phoneUtil.parse("+1 (645) 123 1234-910#", RegionCode.US))
        // Retry with the same number in a slightly different format.
        assertEquals(usWithExtension, phoneUtil.parse("+1 (645) 123 1234 ext. 910#", RegionCode.US))
    }

    @Test
    fun parseHandlesLongExtensionsWithExplicitLabels() {
        // Test lower and upper limits of extension lengths for each type of label.
        var nzNumber = PhoneNumber(countryCode = 64, nationalNumber = 33316005L)

        // Firstly, when in RFC format: PhoneNumberUtil.extLimitAfterExplicitLabel
        nzNumber = nzNumber.copy(extension = "0")
        assertEquals(nzNumber, phoneUtil.parse("tel:+6433316005;ext=0", RegionCode.NZ))
        nzNumber = nzNumber.copy(extension = "01234567890123456789")
        assertEquals(
            nzNumber, phoneUtil.parse("tel:+6433316005;ext=01234567890123456789", RegionCode.NZ))
        // Extension too long.
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse as length of extension is higher than allowed: " + "tel:+6433316005;ext=012345678901234567890",
            ) {
                phoneUtil.parse("tel:+6433316005;ext=012345678901234567890", RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }

        // Explicit extension label: PhoneNumberUtil.extLimitAfterExplicitLabel
        nzNumber = nzNumber.copy(extension = "1")
        assertEquals(nzNumber, phoneUtil.parse("03 3316005ext:1", RegionCode.NZ))
        nzNumber = nzNumber.copy(extension = "12345678901234567890")
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 xtn:12345678901234567890", RegionCode.NZ))
        assertEquals(
            nzNumber, phoneUtil.parse("03 3316005 extension\t12345678901234567890", RegionCode.NZ))
        assertEquals(
            nzNumber, phoneUtil.parse("03 3316005 xtensio:12345678901234567890", RegionCode.NZ))
        assertEquals(
            nzNumber, phoneUtil.parse("03 3316005 xtensi\u00F3n, 12345678901234567890#", RegionCode.NZ))
        assertEquals(
            nzNumber, phoneUtil.parse("03 3316005extension.12345678901234567890", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 \u0434\u043E\u0431:12345678901234567890", RegionCode.NZ))
        // Extension too long.
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse as length of extension is higher than allowed: " + "03 3316005 extension 123456789012345678901",
            ) {
                phoneUtil.parse("03 3316005 extension 123456789012345678901", RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_LONG,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseHandlesLongExtensionsWithAutoDiallingLabels() {
        // Secondly, cases of auto-dialling and other standard extension labels,
        // PhoneNumberUtil.extLimitAfterLikelyLabel
        val usNumberUserInput = PhoneNumber(
            countryCode = 1,
            nationalNumber = 2679000000L,
            extension = "123456789012345",
        )
        assertEquals(
            usNumberUserInput, phoneUtil.parse("+12679000000,,123456789012345#", RegionCode.US))
        assertEquals(
            usNumberUserInput, phoneUtil.parse("+12679000000;123456789012345#", RegionCode.US))
        val ukNumberUserInput = PhoneNumber(
            countryCode = 44,
            nationalNumber = 2034000000L,
            extension = "123456789",
        )
        assertEquals(ukNumberUserInput, phoneUtil.parse("+442034000000,,123456789#", RegionCode.GB))
        // Extension too long.
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse as length of extension is higher than allowed: " + "+12679000000,,1234567890123456#",
            ) {
                phoneUtil.parse("+12679000000,,1234567890123456#", RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseHandlesShortExtensionsWithAmbiguousChar() {
        var nzNumber = PhoneNumber(countryCode = 64, nationalNumber = 33316005L)

        // Thirdly, for single and non-standard cases:
        // PhoneNumberUtil.extLimitAfterAmbiguousChar
        nzNumber = nzNumber.copy(extension = "123456789")
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 x 123456789", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 x. 123456789", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 #123456789#", RegionCode.NZ))
        assertEquals(nzNumber, phoneUtil.parse("03 3316005 ~ 123456789", RegionCode.NZ))
        // Extension too long.
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse as length of extension is higher than allowed: " + "03 3316005 ~ 1234567890",
            ) {
                phoneUtil.parse("03 3316005 ~ 1234567890", RegionCode.NZ)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.TOO_LONG,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseHandlesShortExtensionsWhenNotSureOfLabel() {
        // Lastly, when no explicit extension label present, but denoted by tailing #:
        // PhoneNumberUtil.extLimitWhenNotSure
        var usNumber = PhoneNumber(
            countryCode = 1,
            nationalNumber = 1234567890L,
            extension = "666666",
        )
        assertEquals(usNumber, phoneUtil.parse("+1123-456-7890 666666#", RegionCode.US))
        usNumber = usNumber.copy(extension = "6")
        assertEquals(usNumber, phoneUtil.parse("+11234567890-6#", RegionCode.US))
        // Extension too long.
        run {
            val e = assertFailsWith<NumberParseException>(
                "This should not parse as length of extension is higher than allowed: " + "+1123-456-7890 7777777#",
            ) {
                phoneUtil.parse("+1123-456-7890 7777777#", RegionCode.US)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }
    }

    @Test
    fun parseAndKeepRaw() {
        val alphaNumericNumber = ALPHA_NUMERIC_NUMBER.copy(
            rawInput = "800 six-flags",
            countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY,
        )
        assertEquals(alphaNumericNumber,
                     phoneUtil.parse("800 six-flags", RegionCode.US, keepRawInput = true))

        var shorterAlphaNumber = PhoneNumber(
            countryCode = 1,
            nationalNumber = 8007493524L,
            rawInput = "1800 six-flag",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN,
        )
        assertEquals(shorterAlphaNumber,
                     phoneUtil.parse("1800 six-flag", RegionCode.US, keepRawInput = true))

        shorterAlphaNumber = shorterAlphaNumber.copy(
            rawInput = "+1800 six-flag",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )
        assertEquals(shorterAlphaNumber,
                     phoneUtil.parse("+1800 six-flag", RegionCode.NZ, keepRawInput = true))

        shorterAlphaNumber = shorterAlphaNumber.copy(
            rawInput = "001800 six-flag",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_IDD,
        )
        assertEquals(shorterAlphaNumber,
                     phoneUtil.parse("001800 six-flag", RegionCode.NZ, keepRawInput = true))

        // Invalid region code supplied.
        run {
            val e = assertFailsWith<NumberParseException>("Deprecated region code not allowed: should fail.") {
                phoneUtil.parse("123 456 7890", "CS", keepRawInput = true)
            }
            // Expected this exception.
            assertEquals(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                e.errorType,
                "Wrong error type stored in exception.",
            )
        }

        val koreanNumber = PhoneNumber(
            countryCode = 82,
            nationalNumber = 22123456,
            rawInput = "08122123456",
            countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY,
            preferredDomesticCarrierCode = "81",
        )
        assertEquals(koreanNumber, phoneUtil.parse("08122123456", RegionCode.KR, keepRawInput = true))
    }

    @Test
    fun parseItalianLeadingZeros() {
        // Test the number "011".
        val oneZero = PhoneNumber(countryCode = 61, nationalNumber = 11L, italianLeadingZero = true)
        assertEquals(oneZero, phoneUtil.parse("011", RegionCode.AU))

        // Test the number "001".
        val twoZeros = PhoneNumber(
            countryCode = 61,
            nationalNumber = 1,
            italianLeadingZero = true,
            numberOfLeadingZeros = 2,
        )
        assertEquals(twoZeros, phoneUtil.parse("001", RegionCode.AU))

        // Test the number "000". This number has 2 leading zeros.
        val stillTwoZeros = PhoneNumber(
            countryCode = 61,
            nationalNumber = 0L,
            italianLeadingZero = true,
            numberOfLeadingZeros = 2,
        )
        assertEquals(stillTwoZeros, phoneUtil.parse("000", RegionCode.AU))

        // Test the number "0000". This number has 3 leading zeros.
        val threeZeros = PhoneNumber(
            countryCode = 61,
            nationalNumber = 0L,
            italianLeadingZero = true,
            numberOfLeadingZeros = 3,
        )
        assertEquals(threeZeros, phoneUtil.parse("0000", RegionCode.AU))
    }

    @Test
    fun parseWithPhoneContext() {
        // context    = ";phone-context=" descriptor
        // descriptor = domainname / global-number-digits

        // Valid global-phone-digits
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:033316005;phone-context=+64", RegionCode.ZZ))
        assertEquals(
            NZ_NUMBER,
            phoneUtil.parse(
                "tel:033316005;phone-context=+64;{this isn't part of phone-context anymore!}",
                RegionCode.ZZ))
        val nzFromPhoneContext = PhoneNumber(countryCode = 64, nationalNumber = 3033316005L)
        assertEquals(
            nzFromPhoneContext,
            phoneUtil.parse("tel:033316005;phone-context=+64-3", RegionCode.ZZ))
        val brFromPhoneContext = PhoneNumber(countryCode = 55, nationalNumber = 5033316005L)
        assertEquals(
            brFromPhoneContext,
            phoneUtil.parse("tel:033316005;phone-context=+(555)", RegionCode.ZZ))
        val usFromPhoneContext = PhoneNumber(countryCode = 1, nationalNumber = 23033316005L)
        assertEquals(
            usFromPhoneContext,
            phoneUtil.parse("tel:033316005;phone-context=+-1-2.3()", RegionCode.ZZ))

        // Valid domainname
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:033316005;phone-context=abc.nz", RegionCode.NZ))
        assertEquals(
            NZ_NUMBER,
            phoneUtil.parse("tel:033316005;phone-context=www.PHONE-numb3r.com", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:033316005;phone-context=a", RegionCode.NZ))
        assertEquals(
            NZ_NUMBER, phoneUtil.parse("tel:033316005;phone-context=3phone.J.", RegionCode.NZ))
        assertEquals(NZ_NUMBER, phoneUtil.parse("tel:033316005;phone-context=a--z", RegionCode.NZ))

        // Invalid descriptor
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=+")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=64")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=++64")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=+abc")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=.")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=3phone")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=a-.nz")
        assertThrowsForInvalidPhoneContext("tel:033316005;phone-context=a{b}c")
    }

    private fun assertThrowsForInvalidPhoneContext(numberToParse: String) {
        assertEquals(
            NumberParseException.ErrorType.NOT_A_NUMBER,
            assertFailsWith<NumberParseException> {
                phoneUtil.parse(numberToParse, RegionCode.ZZ)
            }
                .errorType)
    }
}

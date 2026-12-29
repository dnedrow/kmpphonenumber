/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.MatchType
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.TestNumbers.NZ_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream's `PhoneNumberUtilTest`: number matching.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamMatchingTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun isNumberMatchMatches() {
        // Test simple matches where formatting is different, or leading zeros, or country calling code
        // has been specified.
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331 6005", "+64 03 331 6005"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+800 1234 5678", "+80012345678"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 03 331-6005", "+64 03331 6005"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+643 331-6005", "+64033316005"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+643 331-6005", "+6433316005"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "+6433316005"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "tel:+64-3-331-6005;isub=123"))
        // Test alpha numbers.
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+1800 siX-Flags", "+1 800 7493 5247"))
        // Test numbers with extensions.
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005 extn 1234", "+6433316005#1234"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005 ext. 1234", "+6433316005;1234"))
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch("+7 423 202-25-11 ext 100",
                                             "+7 4232022511 \u0434\u043E\u0431. 100"))
        // Test proto buffers.
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(NZ_NUMBER, "+6403 331 6005"))

        var nzNumber = NZ_NUMBER.copy(extension = "3456")
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(nzNumber, "+643 331 6005 ext 3456"))
        // Check empty extensions are ignored.
        nzNumber = nzNumber.copy(extension = "")
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(nzNumber, "+6403 331 6005"))
        // Check variant with two proto buffers.
        assertEquals(
            MatchType.EXACT_MATCH,
            phoneUtil.isNumberMatch(nzNumber, NZ_NUMBER),
            "Number " + nzNumber.toString() + " did not match " + NZ_NUMBER.toString(),
        )
    }

    @Test
    fun isNumberMatchShortMatchIfDiffNumLeadingZeros() {
        var nzNumberOne = PhoneNumber(
            countryCode = 64,
            nationalNumber = 33316005L,
            italianLeadingZero = true,
        )
        var nzNumberTwo = PhoneNumber(
            countryCode = 64,
            nationalNumber = 33316005L,
            italianLeadingZero = true,
            numberOfLeadingZeros = 2,
        )
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch(nzNumberOne, nzNumberTwo))

        nzNumberOne = nzNumberOne.copy(italianLeadingZero = false, numberOfLeadingZeros = 1)
        nzNumberTwo = nzNumberTwo.copy(italianLeadingZero = true, numberOfLeadingZeros = 1)
        // Since one doesn't have the "italian_leading_zero" set to true, we ignore the number of
        // leading zeros present (1 is in any case the default value).
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch(nzNumberOne, nzNumberTwo))
    }

    @Test
    fun isNumberMatchAcceptsProtoDefaultsAsMatch() {
        val nzNumberOne = PhoneNumber(
            countryCode = 64,
            nationalNumber = 33316005L,
            italianLeadingZero = true,
        )
        // The default for number_of_leading_zeros is 1, so it shouldn't normally be set, however if it
        // is it should be considered equivalent.
        val nzNumberTwo = PhoneNumber(
            countryCode = 64,
            nationalNumber = 33316005L,
            italianLeadingZero = true,
            numberOfLeadingZeros = 1,
        )
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(nzNumberOne, nzNumberTwo))
    }

    @Test
    fun isNumberMatchMatchesDiffLeadingZerosIfItalianLeadingZeroFalse() {
        val nzNumberOne = PhoneNumber(countryCode = 64, nationalNumber = 33316005L)
        // The default for number_of_leading_zeros is 1, so it shouldn't normally be set, however if it
        // is it should be considered equivalent.
        var nzNumberTwo = PhoneNumber(
            countryCode = 64,
            nationalNumber = 33316005L,
            numberOfLeadingZeros = 1,
        )
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(nzNumberOne, nzNumberTwo))

        // Even if it is set to ten, it is still equivalent because in both cases
        // italian_leading_zero is not true.
        nzNumberTwo = nzNumberTwo.copy(numberOfLeadingZeros = 10)
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(nzNumberOne, nzNumberTwo))
    }

    @Test
    fun isNumberMatchIgnoresSomeFields() {
        // Check raw_input, country_code_source and preferred_domestic_carrier_code are ignored.
        val brNumberOne = PhoneNumber(
            countryCode = 55,
            nationalNumber = 3121286979L,
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
            preferredDomesticCarrierCode = "12",
            rawInput = "012 3121286979",
        )
        val brNumberTwo = PhoneNumber(
            countryCode = 55,
            nationalNumber = 3121286979L,
            countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY,
            preferredDomesticCarrierCode = "14",
            rawInput = "143121286979",
        )
        assertEquals(MatchType.EXACT_MATCH,
                     phoneUtil.isNumberMatch(brNumberOne, brNumberTwo))
    }

    @Test
    fun isNumberMatchNonMatches() {
        // Non-matches.
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("03 331 6005", "03 331 6006"))
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("+800 1234 5678", "+1 800 1234 5678"))
        // Different country calling code, partial number match.
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "+16433316005"))
        // Different country calling code, same number.
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "+6133316005"))
        // Extension different, all else the same.
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005 extn 1234", "0116433316005#1235"))
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch(
                         "+64 3 331-6005 extn 1234", "tel:+64-3-331-6005;ext=1235"))
        // NSN matches, but extension is different - not the same number.
        assertEquals(MatchType.NO_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005 ext.1235", "3 331 6005#1234"))

        // Invalid numbers that can't be parsed.
        assertEquals(MatchType.NOT_A_NUMBER,
                     phoneUtil.isNumberMatch("4", "3 331 6043"))
        assertEquals(MatchType.NOT_A_NUMBER,
                     phoneUtil.isNumberMatch("+43", "+64 3 331 6005"))
        assertEquals(MatchType.NOT_A_NUMBER,
                     phoneUtil.isNumberMatch("+43", "64 3 331 6005"))
        assertEquals(MatchType.NOT_A_NUMBER,
                     phoneUtil.isNumberMatch("Dog", "64 3 331 6005"))
    }

    @Test
    fun isNumberMatchNsnMatches() {
        // NSN matches.
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "03 331 6005"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch(
                         "+64 3 331-6005", "tel:03-331-6005;isub=1234;phone-context=abc.nz"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch(NZ_NUMBER, "03 331 6005"))
        // Here the second number possibly starts with the country calling code for New Zealand,
        // although we are unsure.
        val unchangedNzNumber = NZ_NUMBER.copy()
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch(unchangedNzNumber, "(64-3) 331 6005"))
        // Check the phone number proto was not edited during the method call.
        assertEquals(NZ_NUMBER, unchangedNzNumber)

        // Here, the 1 might be a national prefix, if we compare it to the US number, so the resultant
        // match is an NSN match.
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch(US_NUMBER, "1-650-253-0000"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch(US_NUMBER, "6502530000"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch("+1 650-253 0000", "1 650 253 0000"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch("1 650-253 0000", "1 650 253 0000"))
        assertEquals(MatchType.NSN_MATCH,
                     phoneUtil.isNumberMatch("1 650-253 0000", "+1 650 253 0000"))
        // For this case, the match will be a short NSN match, because we cannot assume that the 1 might
        // be a national prefix, so don't remove it when parsing.
        val randomNumber = PhoneNumber(countryCode = 41, nationalNumber = 6502530000L)
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch(randomNumber, "1-650-253-0000"))
    }

    @Test
    fun isNumberMatchShortNsnMatches() {
        // Short NSN matches with the country not specified for either one or both numbers.
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "tel:331-6005;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005",
                         "tel:331-6005;isub=1234;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005",
                         "tel:331-6005;isub=1234;phone-context=abc.nz;a=%A1"))
        // We did not know that the "0" was a national prefix since neither number has a country code,
        // so this is considered a SHORT_NSN_MATCH.
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("3 331-6005", "03 331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("3 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("3 331-6005", "tel:331-6005;phone-context=abc.nz"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("3 331-6005", "+64 331 6005"))
        // Short NSN match with the country specified.
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("03 331-6005", "331 6005"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("1 234 345 6789", "345 6789"))
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+1 (234) 345 6789", "345 6789"))
        // NSN matches, country calling code omitted for one number, extension missing for one.
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch("+64 3 331-6005", "3 331 6005#1234"))
        // One has Italian leading zero, one does not.
        var italianNumberOne = PhoneNumber(
            countryCode = 39,
            nationalNumber = 1234L,
            italianLeadingZero = true,
        )
        var italianNumberTwo = PhoneNumber(countryCode = 39, nationalNumber = 1234L)
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch(italianNumberOne, italianNumberTwo))
        // One has an extension, the other has an extension of "".
        italianNumberOne = italianNumberOne.copy(extension = "1234", italianLeadingZero = false)
        italianNumberTwo = italianNumberTwo.copy(extension = "")
        assertEquals(MatchType.SHORT_NSN_MATCH,
                     phoneUtil.isNumberMatch(italianNumberOne, italianNumberTwo))
    }
}

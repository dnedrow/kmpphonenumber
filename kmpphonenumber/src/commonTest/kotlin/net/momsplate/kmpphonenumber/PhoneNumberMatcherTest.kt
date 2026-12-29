/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.PhoneNumberMatcher
import net.momsplate.kmpphonenumber.testing.RegionCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests for [PhoneNumberMatcher], against upstream's test metadata; cases and expected values
 * are upstream's.
 */
class PhoneNumberMatcherTest {
    private val phoneUtil = testUtil

    @Test
    fun testContainsMoreThanOneSlashInNationalNumber() {
        // A date should return true.
        var number = PhoneNumber(1, 0L, countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY)
        var candidate = "1/05/2013"
        assertTrue(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        // Here, the country code source thinks it started with a country calling code, but this is not
        // the same as the part before the slash, so it's still true.
        number = PhoneNumber(274, 0L, countryCodeSource = CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN)
        candidate = "27/4/2013"
        assertTrue(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        // Now it should be false, because the first slash is after the country calling code.
        number = PhoneNumber(49, 0L, countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN)
        candidate = "49/69/2013"
        assertFalse(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        number = PhoneNumber(49, 0L, countryCodeSource = CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN)
        candidate = "+49/69/2013"
        assertFalse(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        candidate = "+ 49/69/2013"
        assertFalse(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        candidate = "+ 49/69/20/13"
        assertTrue(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))

        // Here, the first group is not assumed to be the country calling code, even though it is the
        // same as it, so this should return true.
        number = PhoneNumber(49, 0L, countryCodeSource = CountryCodeSource.FROM_DEFAULT_COUNTRY)
        candidate = "49/69/2013"
        assertTrue(PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidate))
    }

    @Test
    fun testAllNumberGroupsRemainGroupedCountryCodeNotInCandidate() {
        // Constructed case: the country code source claims the candidate began with an explicit
        // country calling code, but the literal digits of that code ("44") do not actually occur in
        // the candidate text, so the search for the groups must start at the beginning.
        val number = PhoneNumber(44, 0L, countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN)
        val candidate = StringBuilder("020 7031 3000")
        val formattedNumberGroups = listOf("020", "7031", "3000")
        assertTrue(PhoneNumberMatcher.allNumberGroupsRemainGrouped(phoneUtil, number, candidate, formattedNumberGroups))
    }

    /** See `PhoneNumberUtilTest.testParseNationalNumber`. */
    @Test
    fun testFindNationalNumber() {
        // same cases as in testParseNationalNumber
        doTestFindInContext("033316005", RegionCode.NZ)
        // ("33316005", RegionCode.NZ) is omitted since the national prefix is obligatory for these
        // types of numbers in New Zealand.
        // National prefix attached and some formatting present.
        doTestFindInContext("03-331 6005", RegionCode.NZ)
        doTestFindInContext("03 331 6005", RegionCode.NZ)
        // Testing international prefixes.
        // Should strip country code.
        doTestFindInContext("0064 3 331 6005", RegionCode.NZ)
        // Try again, but this time we have an international number with Region Code US. It should
        // recognize the country code and parse accordingly.
        doTestFindInContext("01164 3 331 6005", RegionCode.US)
        doTestFindInContext("+64 3 331 6005", RegionCode.US)

        doTestFindInContext("64(0)64123456", RegionCode.NZ)
        // Check that using a "/" is fine in a phone number.
        // Note that real Polish numbers do *not* start with a 0.
        doTestFindInContext("0123/456789", RegionCode.PL)
        doTestFindInContext("123-456-7890", RegionCode.US)
    }

    /** See `PhoneNumberUtilTest.testParseWithInternationalPrefixes`. */
    @Test
    fun testFindWithInternationalPrefixes() {
        doTestFindInContext("+1 (650) 333-6000", RegionCode.NZ)
        doTestFindInContext("1-650-333-6000", RegionCode.US)
        // Calling the US number from Singapore by using different service providers
        // 1st test: calling using SingTel IDD service (IDD is 001)
        doTestFindInContext("0011-650-333-6000", RegionCode.SG)
        // 2nd test: calling using StarHub IDD service (IDD is 008)
        doTestFindInContext("0081-650-333-6000", RegionCode.SG)
        // 3rd test: calling using SingTel V019 service (IDD is 019)
        doTestFindInContext("0191-650-333-6000", RegionCode.SG)
        // Calling the US number from Poland
        doTestFindInContext("0~01-650-333-6000", RegionCode.PL)
        // Using "++" at the start.
        doTestFindInContext("++1 (650) 333-6000", RegionCode.PL)
        // Using a full-width plus sign.
        doTestFindInContext("\uFF0B1 (650) 333-6000", RegionCode.SG)
        // The whole number, including punctuation, is here represented in full-width form.
        doTestFindInContext(
            "\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09" +
                "\u3000\uFF13\uFF13\uFF13\uFF0D\uFF16\uFF10\uFF10\uFF10",
            RegionCode.SG,
        )
    }

    /** See `PhoneNumberUtilTest.testParseWithLeadingZero`. */
    @Test
    fun testFindWithLeadingZero() {
        doTestFindInContext("+39 02-36618 300", RegionCode.NZ)
        doTestFindInContext("02-36618 300", RegionCode.IT)
        doTestFindInContext("312 345 678", RegionCode.IT)
    }

    /** See `PhoneNumberUtilTest.testParseNationalNumberArgentina`. */
    @Test
    fun testFindNationalNumberArgentina() {
        // Test parsing mobile numbers of Argentina.
        doTestFindInContext("+54 9 343 555 1212", RegionCode.AR)
        doTestFindInContext("0343 15 555 1212", RegionCode.AR)

        doTestFindInContext("+54 9 3715 65 4320", RegionCode.AR)
        doTestFindInContext("03715 15 65 4320", RegionCode.AR)

        // Test parsing fixed-line numbers of Argentina.
        doTestFindInContext("+54 11 3797 0000", RegionCode.AR)
        doTestFindInContext("011 3797 0000", RegionCode.AR)

        doTestFindInContext("+54 3715 65 4321", RegionCode.AR)
        doTestFindInContext("03715 65 4321", RegionCode.AR)

        doTestFindInContext("+54 23 1234 0000", RegionCode.AR)
        doTestFindInContext("023 1234 0000", RegionCode.AR)
    }

    /** See `PhoneNumberUtilTest.testParseWithXInNumber`. */
    @Test
    fun testFindWithXInNumber() {
        doTestFindInContext("(0xx) 123456789", RegionCode.AR)
        // A case where x denotes both carrier codes and extension symbol.
        doTestFindInContext("(0xx) 123456789 x 1234", RegionCode.AR)

        // This test is intentionally constructed such that the number of digit after xx is larger than
        // 7, so that the number won't be mistakenly treated as an extension, as we allow extensions up
        // to 7 digits. This assumption is okay for now as all the countries where a carrier selection
        // code is written in the form of xx have a national significant number of length larger than 7.
        doTestFindInContext("011xx5481429712", RegionCode.US)
    }

    /** See `PhoneNumberUtilTest.testParseNumbersMexico`. */
    @Test
    fun testFindNumbersMexico() {
        // Test parsing fixed-line numbers of Mexico.
        doTestFindInContext("+52 (449)978-0001", RegionCode.MX)
        doTestFindInContext("01 (449)978-0001", RegionCode.MX)
        doTestFindInContext("(449)978-0001", RegionCode.MX)

        // Test parsing mobile numbers of Mexico.
        doTestFindInContext("+52 1 33 1234-5678", RegionCode.MX)
        doTestFindInContext("044 (33) 1234-5678", RegionCode.MX)
        doTestFindInContext("045 33 1234-5678", RegionCode.MX)
    }

    /** See `PhoneNumberUtilTest.testParseNumbersWithPlusWithNoRegion`. */
    @Test
    fun testFindNumbersWithPlusWithNoRegion() {
        // RegionCode.ZZ is allowed only if the number starts with a '+' - then the country code can be
        // calculated.
        doTestFindInContext("+64 3 331 6005", RegionCode.ZZ)
        // Null is also allowed for the region code in these cases.
        doTestFindInContext("+64 3 331 6005", null)
    }

    /** See `PhoneNumberUtilTest.testParseExtensions`. */
    @Test
    fun testFindExtensions() {
        doTestFindInContext("03 331 6005 ext 3456", RegionCode.NZ)
        doTestFindInContext("03-3316005x3456", RegionCode.NZ)
        doTestFindInContext("03-3316005 int.3456", RegionCode.NZ)
        doTestFindInContext("03 3316005 #3456", RegionCode.NZ)
        doTestFindInContext("0~0 1800 7493 524", RegionCode.PL)
        doTestFindInContext("(1800) 7493.524", RegionCode.US)
        // Check that the last instance of an extension token is matched.
        doTestFindInContext("0~0 1800 7493 524 ~1234", RegionCode.PL)
        // Verifying bug-fix where the last digit of a number was previously omitted if it was a 0 when
        // extracting the extension. Also verifying a few different cases of extensions.
        doTestFindInContext("+44 2034567890x456", RegionCode.NZ)
        doTestFindInContext("+44 2034567890x456", RegionCode.GB)
        doTestFindInContext("+44 2034567890 x456", RegionCode.GB)
        doTestFindInContext("+44 2034567890 X456", RegionCode.GB)
        doTestFindInContext("+44 2034567890 X 456", RegionCode.GB)
        doTestFindInContext("+44 2034567890 X  456", RegionCode.GB)
        doTestFindInContext("+44 2034567890  X 456", RegionCode.GB)

        doTestFindInContext("(800) 901-3355 x 7246433", RegionCode.US)
        doTestFindInContext("(800) 901-3355 , ext 7246433", RegionCode.US)
        doTestFindInContext("(800) 901-3355 ,extension 7246433", RegionCode.US)
        // The next test differs from PhoneNumberUtil -> when matching we don't consider a lone comma to
        // indicate an extension, although we accept it when parsing.
        doTestFindInContext("(800) 901-3355 ,x 7246433", RegionCode.US)
        doTestFindInContext("(800) 901-3355 ext: 7246433", RegionCode.US)
    }

    @Test
    fun testFindInterspersedWithSpace() {
        doTestFindInContext("0 3   3 3 1   6 0 0 5", RegionCode.NZ)
    }

    /** Test matching behavior when starting in the middle of a phone number. */
    @Test
    fun testIntermediateParsePositions() {
        val text = "Call 033316005  or 032316005!"
        //          |    |    |    |    |    |
        //          0    5   10   15   20   25

        // Iterate over all possible indices.
        for (i in 0..5) {
            assertEqualRange(text, i, 5, 14)
        }
        // 7 and 8 digits in a row are still parsed as number.
        assertEqualRange(text, 6, 6, 14)
        assertEqualRange(text, 7, 7, 14)
        // Anything smaller is skipped to the second instance.
        for (i in 8..19) {
            assertEqualRange(text, i, 19, 28)
        }
    }

    @Test
    fun testFourMatchesInARow() {
        val number1 = "415-666-7777"
        val number2 = "800-443-1223"
        val number3 = "212-443-1223"
        val number4 = "650-443-1223"
        val text = "$number1 - $number2 - $number3 - $number4"

        val iterator = phoneUtil.findNumbers(text, RegionCode.US).iterator()
        var match = iterator.nextOrNull()
        assertMatchProperties(match, text, number1, RegionCode.US)

        match = iterator.nextOrNull()
        assertMatchProperties(match, text, number2, RegionCode.US)

        match = iterator.nextOrNull()
        assertMatchProperties(match, text, number3, RegionCode.US)

        match = iterator.nextOrNull()
        assertMatchProperties(match, text, number4, RegionCode.US)
    }

    @Test
    fun testMatchesFoundWithMultipleSpaces() {
        val number1 = "(415) 666-7777"
        val number2 = "(800) 443-1223"
        val text = "$number1 $number2"

        val iterator = phoneUtil.findNumbers(text, RegionCode.US).iterator()
        var match = iterator.nextOrNull()
        assertMatchProperties(match, text, number1, RegionCode.US)

        match = iterator.nextOrNull()
        assertMatchProperties(match, text, number2, RegionCode.US)
    }

    @Test
    fun testMatchWithSurroundingZipcodes() {
        var number = "415-666-7777"
        val zipPreceding = "My address is CA 34215 - $number is my number."

        var iterator = phoneUtil.findNumbers(zipPreceding, RegionCode.US).iterator()
        val match = iterator.nextOrNull()
        assertMatchProperties(match, zipPreceding, number, RegionCode.US)

        // Now repeat, but this time the phone number has spaces in it. It should still be found.
        number = "(415) 666 7777"

        val zipFollowing = "My number is $number. 34215 is my zip-code."
        iterator = phoneUtil.findNumbers(zipFollowing, RegionCode.US).iterator()
        val matchWithSpaces = iterator.nextOrNull()
        assertMatchProperties(matchWithSpaces, zipFollowing, number, RegionCode.US)
    }

    @Test
    fun testIsLatinLetter() {
        assertTrue(PhoneNumberMatcher.isLatinLetter('c'))
        assertTrue(PhoneNumberMatcher.isLatinLetter('C'))
        assertTrue(PhoneNumberMatcher.isLatinLetter('\u00C9'))
        assertTrue(PhoneNumberMatcher.isLatinLetter('\u0301')) // Combining acute accent
        // Punctuation, digits and white-space are not considered "latin letters".
        assertFalse(PhoneNumberMatcher.isLatinLetter(':'))
        assertFalse(PhoneNumberMatcher.isLatinLetter('5'))
        assertFalse(PhoneNumberMatcher.isLatinLetter('-'))
        assertFalse(PhoneNumberMatcher.isLatinLetter('.'))
        assertFalse(PhoneNumberMatcher.isLatinLetter(' '))
        assertFalse(PhoneNumberMatcher.isLatinLetter('\u6211')) // Chinese character
        assertFalse(PhoneNumberMatcher.isLatinLetter('\u306E')) // Hiragana letter no
    }

    @Test
    fun testMatchesWithSurroundingLatinChars() {
        val possibleOnlyContexts = ArrayList<NumberContext>()
        possibleOnlyContexts.add(NumberContext("abc", "def"))
        possibleOnlyContexts.add(NumberContext("abc", ""))
        possibleOnlyContexts.add(NumberContext("", "def"))
        // Latin capital letter e with an acute accent.
        possibleOnlyContexts.add(NumberContext("\u00C9", ""))
        // e with an acute accent decomposed (with combining mark).
        possibleOnlyContexts.add(NumberContext("e\u0301", ""))

        // Numbers should not be considered valid, if they are surrounded by Latin characters, but
        // should be considered possible.
        findMatchesInContexts(possibleOnlyContexts, false, true)
    }

    @Test
    fun testMoneyNotSeenAsPhoneNumber() {
        val possibleOnlyContexts = ArrayList<NumberContext>()
        possibleOnlyContexts.add(NumberContext("\$", ""))
        possibleOnlyContexts.add(NumberContext("", "\$"))
        possibleOnlyContexts.add(NumberContext("\u00A3", "")) // Pound sign
        possibleOnlyContexts.add(NumberContext("\u00A5", "")) // Yen sign
        findMatchesInContexts(possibleOnlyContexts, false, true)
    }

    @Test
    fun testPercentageNotSeenAsPhoneNumber() {
        val possibleOnlyContexts = ArrayList<NumberContext>()
        possibleOnlyContexts.add(NumberContext("", "%"))
        // Numbers followed by % should be dropped.
        findMatchesInContexts(possibleOnlyContexts, false, true)
    }

    @Test
    fun testPhoneNumberWithLeadingOrTrailingMoneyMatches() {
        // Because of the space after the 20 (or before the 100) these dollar amounts should not stop
        // the actual number from being found.
        val contexts = ArrayList<NumberContext>()
        contexts.add(NumberContext("\$20 ", ""))
        contexts.add(NumberContext("", " 100\$"))
        findMatchesInContexts(contexts, true, true)
    }

    @Test
    fun testMatchesWithSurroundingLatinCharsAndLeadingPunctuation() {
        // Contexts with trailing characters. Leading characters are okay here since the numbers we will
        // insert start with punctuation, but trailing characters are still not allowed.
        val possibleOnlyContexts = ArrayList<NumberContext>()
        possibleOnlyContexts.add(NumberContext("abc", "def"))
        possibleOnlyContexts.add(NumberContext("", "def"))
        possibleOnlyContexts.add(NumberContext("", "\u00C9"))

        // Numbers should not be considered valid, if they have trailing Latin characters, but should be
        // considered possible.
        val numberWithPlus = "+14156667777"
        val numberWithBrackets = "(415)6667777"
        findMatchesInContexts(possibleOnlyContexts, false, true, RegionCode.US, numberWithPlus)
        findMatchesInContexts(possibleOnlyContexts, false, true, RegionCode.US, numberWithBrackets)

        val validContexts = ArrayList<NumberContext>()
        validContexts.add(NumberContext("abc", ""))
        validContexts.add(NumberContext("\u00C9", ""))
        validContexts.add(NumberContext("\u00C9", ".")) // Trailing punctuation.
        validContexts.add(NumberContext("\u00C9", " def")) // Trailing white-space.

        // Numbers should be considered valid, since they start with punctuation.
        findMatchesInContexts(validContexts, true, true, RegionCode.US, numberWithPlus)
        findMatchesInContexts(validContexts, true, true, RegionCode.US, numberWithBrackets)
    }

    @Test
    fun testMatchesWithSurroundingChineseChars() {
        val validContexts = ArrayList<NumberContext>()
        validContexts.add(NumberContext("\u6211\u7684\u7535\u8BDD\u53F7\u7801\u662F", ""))
        validContexts.add(NumberContext("", "\u662F\u6211\u7684\u7535\u8BDD\u53F7\u7801"))
        validContexts.add(NumberContext("\u8BF7\u62E8\u6253", "\u6211\u5728\u660E\u5929"))

        // Numbers should be considered valid, since they are surrounded by Chinese.
        findMatchesInContexts(validContexts, true, true)
    }

    @Test
    fun testMatchesWithSurroundingPunctuation() {
        val validContexts = ArrayList<NumberContext>()
        validContexts.add(NumberContext("My number-", "")) // At end of text.
        validContexts.add(NumberContext("", ".Nice day.")) // At start of text.
        validContexts.add(NumberContext("Tel:", ".")) // Punctuation surrounds number.
        validContexts.add(NumberContext("Tel: ", " on Saturdays.")) // White-space is also fine.

        // Numbers should be considered valid, since they are surrounded by punctuation.
        findMatchesInContexts(validContexts, true, true)
    }

    @Test
    fun testMatchesMultiplePhoneNumbersSeparatedByPhoneNumberPunctuation() {
        val text = "Call 650-253-4561 -- 455-234-3451"
        val region = RegionCode.US

        val number1 = PhoneNumber(checkNotNull(phoneUtil.getCountryCodeForRegion(region)), 6502534561L)
        val match1 = PhoneNumberMatch(5, "650-253-4561", number1)

        val number2 = PhoneNumber(checkNotNull(phoneUtil.getCountryCodeForRegion(region)), 4552343451L)
        val match2 = PhoneNumberMatch(21, "455-234-3451", number2)

        val matches = phoneUtil.findNumbers(text, region).iterator()
        assertEquals(match1, matches.next())
        assertEquals(match2, matches.next())
    }

    @Test
    fun testDoesNotMatchMultiplePhoneNumbersSeparatedWithNoWhiteSpace() {
        // No white-space found between numbers - neither is found.
        val text = "Call 650-253-4561--455-234-3451"
        val region = RegionCode.US

        assertTrue(hasNoMatches(phoneUtil.findNumbers(text, region)))
    }

    /**
     * Helper method which tests the contexts provided and ensures that:
     * - if isValid is true, they all find a test number inserted in the middle when leniency of
     *   matching is set to VALID; else no test number should be extracted at that leniency level
     * - if isPossible is true, they all find a test number inserted in the middle when leniency of
     *   matching is set to POSSIBLE; else no test number should be extracted at that leniency level
     */
    private fun findMatchesInContexts(
        contexts: List<NumberContext>,
        isValid: Boolean,
        isPossible: Boolean,
        region: String = RegionCode.US,
        number: String = "415-666-7777",
    ) {
        if (isValid) {
            doTestInContext(number, region, contexts, Leniency.VALID)
        } else {
            for (context in contexts) {
                val text = context.leadingText + number + context.trailingText
                assertTrue(hasNoMatches(phoneUtil.findNumbers(text, region)), "Should not have found a number in $text")
            }
        }
        if (isPossible) {
            doTestInContext(number, region, contexts, Leniency.POSSIBLE)
        } else {
            for (context in contexts) {
                val text = context.leadingText + number + context.trailingText
                assertTrue(
                    hasNoMatches(phoneUtil.findNumbers(text, region, Leniency.POSSIBLE, Long.MAX_VALUE)),
                    "Should not have found a number in $text",
                )
            }
        }
    }

    @Test
    fun testNonMatchingBracketsAreInvalid() {
        // The digits up to the ", " form a valid US number, but it shouldn't be matched as one since
        // there was a non-matching bracket present.
        assertTrue(hasNoMatches(phoneUtil.findNumbers("80.585 [79.964, 81.191]", RegionCode.US)))

        // The trailing "]" is thrown away before parsing, so the resultant number, while a valid US
        // number, does not have matching brackets.
        assertTrue(hasNoMatches(phoneUtil.findNumbers("80.585 [79.964]", RegionCode.US)))

        assertTrue(hasNoMatches(phoneUtil.findNumbers("80.585 ((79.964)", RegionCode.US)))

        // This case has too many sets of brackets to be valid.
        assertTrue(hasNoMatches(phoneUtil.findNumbers("(80).(585) (79).(9)64", RegionCode.US)))
    }

    @Test
    fun testNoMatchIfRegionIsNull() {
        // Fail on non-international prefix if region code is null.
        assertTrue(hasNoMatches(phoneUtil.findNumbers("Random text body - number is 0331 6005, see you there", null)))
    }

    @Test
    fun testNoMatchInEmptyString() {
        assertTrue(hasNoMatches(phoneUtil.findNumbers("", RegionCode.US)))
        assertTrue(hasNoMatches(phoneUtil.findNumbers("  ", RegionCode.US)))
    }

    @Test
    fun testNoMatchIfNoNumber() {
        assertTrue(hasNoMatches(phoneUtil.findNumbers("Random text body - number is foobar, see you there", RegionCode.US)))
    }

    @Test
    fun testSequences() {
        // Test multiple occurrences.
        val text = "Call 033316005  or 032316005!"
        val region = RegionCode.NZ

        val number1 = PhoneNumber(checkNotNull(phoneUtil.getCountryCodeForRegion(region)), 33316005L)
        val match1 = PhoneNumberMatch(5, "033316005", number1)

        val number2 = PhoneNumber(checkNotNull(phoneUtil.getCountryCodeForRegion(region)), 32316005L)
        val match2 = PhoneNumberMatch(19, "032316005", number2)

        val matches = phoneUtil.findNumbers(text, region, Leniency.POSSIBLE, Long.MAX_VALUE).iterator()

        assertEquals(match1, matches.next())
        assertEquals(match2, matches.next())
    }

    // Upstream searches null text here; text cannot be null in this API, so the region is the
    // only null left to cover.
    @Test
    fun testNullInput() {
        assertTrue(hasNoMatches(phoneUtil.findNumbers("", RegionCode.US)))
        assertTrue(hasNoMatches(phoneUtil.findNumbers("", null)))
    }

    @Test
    fun testMaxMatches() {
        // Set up text with 100 valid phone numbers.
        val numbers = StringBuilder()
        for (i in 0 until 100) {
            numbers.append("My info: 415-666-7777,")
        }

        // Matches all 100. Max only applies to failed cases.
        val number = phoneUtil.parse("+14156667777", null)
        val expected = List(100) { number }

        val matches = phoneUtil.findNumbers(numbers.toString(), RegionCode.US, Leniency.VALID, 10)
        val actual = ArrayList<PhoneNumber>(100)
        for (match in matches) {
            actual.add(match.number)
        }
        assertEquals(expected, actual)
    }

    @Test
    fun testMaxMatchesInvalid() {
        // Set up text with 10 invalid phone numbers followed by 100 valid.
        val numbers = StringBuilder()
        for (i in 0 until 10) {
            numbers.append("My address 949-8945-0")
        }
        for (i in 0 until 100) {
            numbers.append("My info: 415-666-7777,")
        }

        val matches = phoneUtil.findNumbers(numbers.toString(), RegionCode.US, Leniency.VALID, 10)
        assertFalse(matches.iterator().hasNext())
    }

    @Test
    fun testMaxMatchesMixed() {
        // Set up text with 100 valid numbers inside an invalid number.
        val numbers = StringBuilder()
        for (i in 0 until 100) {
            numbers.append("My info: 415-666-7777 123 fake street")
        }

        // Only matches the first 10 despite there being 100 numbers due to max matches.
        val number = phoneUtil.parse("+14156667777", null)
        val expected = List(10) { number }

        val matches = phoneUtil.findNumbers(numbers.toString(), RegionCode.US, Leniency.VALID, 10)
        val actual = ArrayList<PhoneNumber>(100)
        for (match in matches) {
            actual.add(match.number)
        }
        assertEquals(expected, actual)
    }

    @Test
    fun negativeMaxTriesIsRejected() {
        val matches = phoneUtil.findNumbers("+14156667777", RegionCode.US, Leniency.VALID, -1)
        assertFailsWith<IllegalArgumentException> { matches.iterator() }
    }

    @Test
    fun testNonPlusPrefixedNumbersNotFoundForInvalidRegion() {
        // Does not start with a "+", we won't match it.
        val matches = phoneUtil.findNumbers("1 456 764 156", RegionCode.ZZ)
        val iterator = matches.iterator()

        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
        assertFalse(iterator.hasNext())
    }

    @Test
    fun testEmptyIteration() {
        val matches = phoneUtil.findNumbers("", RegionCode.ZZ)
        val iterator = matches.iterator()

        assertFalse(iterator.hasNext())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
        assertFalse(iterator.hasNext())
    }

    @Test
    fun testSingleIteration() {
        val matches = phoneUtil.findNumbers("+14156667777", RegionCode.ZZ)

        // With hasNext() -> next().
        var iterator = matches.iterator()
        // Double hasNext() to ensure it does not advance.
        assertTrue(iterator.hasNext())
        assertTrue(iterator.hasNext())
        assertNotNull(iterator.next())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
        assertFalse(iterator.hasNext())

        // With next() only.
        iterator = matches.iterator()
        assertNotNull(iterator.next())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
    }

    @Test
    fun testDoubleIteration() {
        val matches = phoneUtil.findNumbers("+14156667777 foobar +14156667777 ", RegionCode.ZZ)

        // With hasNext() -> next().
        var iterator = matches.iterator()
        // Double hasNext() to ensure it does not advance.
        assertTrue(iterator.hasNext())
        assertTrue(iterator.hasNext())
        assertNotNull(iterator.next())
        assertTrue(iterator.hasNext())
        assertTrue(iterator.hasNext())
        assertNotNull(iterator.next())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
        assertFalse(iterator.hasNext())

        // With next() only.
        iterator = matches.iterator()
        assertNotNull(iterator.next())
        assertNotNull(iterator.next())
        assertFailsWith<NoSuchElementException>("Violation of the Iterator contract.") { iterator.next() }
    }

    // Upstream checks here that the iterator rejects removal, interleaved with these steps. The
    // iterator of this API is read-only, so only the steps remain.
    @Test
    fun testRemovalNotSupported() {
        val matches = phoneUtil.findNumbers("+14156667777", RegionCode.ZZ)

        val iterator = matches.iterator()
        assertTrue(iterator.hasNext())
        assertNotNull(iterator.next())
        assertFalse(iterator.hasNext())
    }

    @Test
    fun testTimeStampsSuffixAndLargeInput() {
        val textWithTimestampAndNumber = "2014-01-02 08:00 and 2014-01-02 08:59 Call 415-666-7777"
        val iterator = phoneUtil.findNumbers(textWithTimestampAndNumber, RegionCode.US).iterator()
        val match = iterator.nextOrNull()
        assertMatchProperties(match, textWithTimestampAndNumber, "415-666-7777", RegionCode.US)
        assertFalse(iterator.hasNext())

        // Timestamp-like candidates at the end of the input, with fewer than 3 trailing chars, or
        // with a non-matching suffix are still returned.
        assertMatchProperties(
            phoneUtil.findNumbers("2012-01-02 08", RegionCode.US).iterator().next(),
            "2012-01-02 08",
            "2012-01-02 08",
            RegionCode.US,
        )
        assertMatchProperties(
            phoneUtil.findNumbers("2012-01-02 08:", RegionCode.US).iterator().next(),
            "2012-01-02 08:",
            "2012-01-02 08",
            RegionCode.US,
        )
        assertMatchProperties(
            phoneUtil.findNumbers("2012-01-02 08:0", RegionCode.US).iterator().next(),
            "2012-01-02 08:0",
            "2012-01-02 08",
            RegionCode.US,
        )
        assertMatchProperties(
            phoneUtil.findNumbers("2012-01-02 08:60", RegionCode.US).iterator().next(),
            "2012-01-02 08:60",
            "2012-01-02 08",
            RegionCode.US,
        )
        assertMatchProperties(
            phoneUtil.findNumbers("2012-01-02 08 PM", RegionCode.US).iterator().next(),
            "2012-01-02 08 PM",
            "2012-01-02 08",
            RegionCode.US,
        )

        // Many timestamp-like candidates in a large input.
        val repeatedTimestamps = StringBuilder(20000 * 18 + 20)
        for (i in 0 until 20000) {
            repeatedTimestamps.append("2014-01-02 08:00, ")
        }
        repeatedTimestamps.append("415-666-7777")
        val largeText = repeatedTimestamps.toString()
        val largeTextIterator = phoneUtil.findNumbers(largeText, RegionCode.US).iterator()
        val largeTextMatch = largeTextIterator.nextOrNull()
        assertMatchProperties(largeTextMatch, largeText, "415-666-7777", RegionCode.US)
        assertFalse(largeTextIterator.hasNext())
    }

    /**
     * Asserts that the expected match is non-null, and that the raw string and expected number
     * are set appropriately.
     */
    private fun assertMatchProperties(match: PhoneNumberMatch?, text: String, number: String, region: String?) {
        val expectedResult = phoneUtil.parse(number, region)
        assertNotNull(match, "Did not find a number in '$text'; expected $number")
        assertEquals(expectedResult, match.number)
        assertEquals(number, match.rawString)
    }

    /**
     * Asserts that another number can be found in [text] starting at [index], and that its
     * corresponding range is `[start, end)`.
     */
    private fun assertEqualRange(text: CharSequence, index: Int, start: Int, end: Int) {
        val sub = text.subSequence(index, text.length)
        val matches = phoneUtil.findNumbers(sub, RegionCode.NZ, Leniency.POSSIBLE, Long.MAX_VALUE).iterator()
        assertTrue(matches.hasNext())
        val match = matches.next()
        assertEquals(start - index, match.start)
        assertEquals(end - index, match.end)
        assertEquals(sub.subSequence(match.start, match.end).toString(), match.rawString)
    }

    /**
     * Tests numbers found by [PhoneNumberUtil.findNumbers] in various textual contexts.
     *
     * @param number the number to test
     * @param defaultCountry the corresponding region code to use
     */
    private fun doTestFindInContext(number: String, defaultCountry: String?) {
        findPossibleInContext(number, defaultCountry)

        val parsed = phoneUtil.parse(number, defaultCountry)
        if (phoneUtil.isValidNumber(parsed)) {
            findValidInContext(number, defaultCountry)
        }
    }

    /** Tests valid numbers in contexts that should pass for [Leniency.POSSIBLE]. */
    private fun findPossibleInContext(number: String, defaultCountry: String?) {
        val contextPairs = ArrayList<NumberContext>()
        contextPairs.add(NumberContext("", "")) // no context
        contextPairs.add(NumberContext("   ", "\t")) // whitespace only
        contextPairs.add(NumberContext("Hello ", "")) // no context at end
        contextPairs.add(NumberContext("", " to call me!")) // no context at start
        contextPairs.add(NumberContext("Hi there, call ", " to reach me!")) // no context at start
        contextPairs.add(NumberContext("Hi there, call ", ", or don't")) // with commas
        // Three examples without whitespace around the number.
        contextPairs.add(NumberContext("Hi call", ""))
        contextPairs.add(NumberContext("", "forme"))
        contextPairs.add(NumberContext("Hi call", "forme"))
        // With other small numbers.
        contextPairs.add(NumberContext("It's cheap! Call ", " before 6:30"))
        // With a second number later.
        contextPairs.add(NumberContext("Call ", " or +1800-123-4567!"))
        contextPairs.add(NumberContext("Call me on June 2 at", "")) // with a Month-Day date
        // With publication pages.
        contextPairs.add(NumberContext("As quoted by Alfonso 12-15 (2009), you may call me at ", ""))
        contextPairs.add(NumberContext("As quoted by Alfonso et al. 12-15 (2009), you may call me at ", ""))
        // With dates, written in the American style.
        contextPairs.add(NumberContext("As I said on 03/10/2011, you may call me at ", ""))
        // With trailing numbers after a comma. The 45 should not be considered an extension.
        contextPairs.add(NumberContext("", ", 45 days a year"))
        // When matching we don't consider semicolon along with legitimate extension symbol to indicate
        // an extension. The 7246433 should not be considered an extension.
        contextPairs.add(NumberContext("", ";x 7246433"))
        // With a postfix stripped off as it looks like the start of another number.
        contextPairs.add(NumberContext("Call ", "/x12 more"))

        doTestInContext(number, defaultCountry, contextPairs, Leniency.POSSIBLE)
    }

    /**
     * Tests valid numbers in contexts that fail for [Leniency.POSSIBLE] but are valid for
     * [Leniency.VALID].
     */
    private fun findValidInContext(number: String, defaultCountry: String?) {
        val contextPairs = ArrayList<NumberContext>()
        // With other small numbers.
        contextPairs.add(NumberContext("It's only 9.99! Call ", " to buy"))
        // With a number Day.Month.Year date.
        contextPairs.add(NumberContext("Call me on 21.6.1984 at ", ""))
        // With a number Month/Day date.
        contextPairs.add(NumberContext("Call me on 06/21 at ", ""))
        // With a number Day.Month date.
        contextPairs.add(NumberContext("Call me on 21.6. at ", ""))
        // With a number Month/Day/Year date.
        contextPairs.add(NumberContext("Call me on 06/21/84 at ", ""))

        doTestInContext(number, defaultCountry, contextPairs, Leniency.VALID)
    }

    private fun doTestInContext(number: String, defaultCountry: String?, contextPairs: List<NumberContext>, leniency: Leniency) {
        for (context in contextPairs) {
            val prefix = context.leadingText
            val text = prefix + number + context.trailingText

            val start = prefix.length
            val end = start + number.length
            val iterator = phoneUtil.findNumbers(text, defaultCountry, leniency, Long.MAX_VALUE).iterator()

            val match = iterator.nextOrNull()
            assertNotNull(match, "Did not find a number in '$text'; expected '$number'")

            val extracted = text.subSequence(match.start, match.end)
            assertTrue(
                start == match.start && end == match.end,
                "Unexpected phone region in '$text'; extracted '$extracted'",
            )
            assertTrue(number.contentEquals(extracted))
            assertTrue(match.rawString.contentEquals(extracted))

            ensureTermination(text, defaultCountry, leniency)
        }
    }

    /**
     * Exhaustively searches for phone numbers from each index within [text] to test that finding
     * matches always terminates.
     */
    private fun ensureTermination(text: String, defaultCountry: String?, leniency: Leniency) {
        for (index in 0..text.length) {
            val sub = text.substring(index)
            val matches = StringBuilder()
            // Iterates over all matches.
            for (match in phoneUtil.findNumbers(sub, defaultCountry, leniency, Long.MAX_VALUE)) {
                matches.append(", ").append(match.toString())
            }
        }
    }
}

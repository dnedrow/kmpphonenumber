/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.RegionCode
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The leniency cases of upstream's `PhoneNumberMatcherTest`, against upstream's test metadata;
 * cases and expected values are upstream's.
 */
class PhoneNumberMatcherLeniencyTest {
    private val phoneUtil = testUtil

    /** Strings with number-like things that shouldn't be found under any level. */
    private val impossibleCases = listOf(
        NumberTest("12345", RegionCode.US),
        NumberTest("23456789", RegionCode.US),
        NumberTest("234567890112", RegionCode.US),
        NumberTest("650+253+1234", RegionCode.US),
        NumberTest("3/10/1984", RegionCode.CA),
        NumberTest("03/27/2011", RegionCode.US),
        NumberTest("31/8/2011", RegionCode.US),
        NumberTest("1/12/2011", RegionCode.US),
        NumberTest("10/12/82", RegionCode.DE),
        NumberTest("650x2531234", RegionCode.US),
        NumberTest("2012-01-02 08:00", RegionCode.US),
        NumberTest("2012/01/02 08:00", RegionCode.US),
        NumberTest("20120102 08:00", RegionCode.US),
        NumberTest("2014-04-12 04:04 PM", RegionCode.US),
        NumberTest("2014-04-12 &nbsp;04:04 PM", RegionCode.US),
        NumberTest("2014-04-12 &nbsp;04:04 PM", RegionCode.US),
        NumberTest("2014-04-12  04:04 PM", RegionCode.US),
    )

    /** Strings with number-like things that should only be found under "possible". */
    private val possibleOnlyCases = listOf(
        // US numbers cannot start with 7 in the test metadata to be valid.
        NumberTest("7121115678", RegionCode.US),
        // 'X' should not be found in numbers at leniencies stricter than POSSIBLE, unless it represents
        // a carrier code or extension.
        NumberTest("1650 x 253 - 1234", RegionCode.US),
        NumberTest("650 x 253 - 1234", RegionCode.US),
        NumberTest("6502531x234", RegionCode.US),
        NumberTest("(20) 3346 1234", RegionCode.GB), // Non-optional NP omitted
    )

    /**
     * Strings with number-like things that should only be found up to and including the "valid"
     * leniency level.
     */
    private val validCases = listOf(
        NumberTest("65 02 53 00 00", RegionCode.US),
        NumberTest("6502 538365", RegionCode.US),
        NumberTest("650//253-1234", RegionCode.US), // 2 slashes are illegal at higher levels
        NumberTest("650/253/1234", RegionCode.US),
        NumberTest("9002309. 158", RegionCode.US),
        NumberTest("12 7/8 - 14 12/34 - 5", RegionCode.US),
        NumberTest("12.1 - 23.71 - 23.45", RegionCode.US),
        NumberTest("800 234 1 111x1111", RegionCode.US),
        NumberTest("1979-2011 100", RegionCode.US),
        NumberTest("+494949-4-94", RegionCode.DE), // National number in wrong format
        NumberTest("\uFF14\uFF11\uFF15\uFF16\uFF16\uFF16\uFF16-\uFF17\uFF17\uFF17", RegionCode.US),
        NumberTest("2012-0102 08", RegionCode.US), // Very strange formatting.
        NumberTest("2012-01-02 08", RegionCode.US),
        // Breakdown assistance number with unexpected formatting.
        NumberTest("1800-1-0-10 22", RegionCode.AU),
        NumberTest("030-3-2 23 12 34", RegionCode.DE),
        NumberTest("03 0 -3 2 23 12 34", RegionCode.DE),
        NumberTest("(0)3 0 -3 2 23 12 34", RegionCode.DE),
        NumberTest("0 3 0 -3 2 23 12 34", RegionCode.DE),
        // Fits an alternate pattern, but the leading digits don't match.
        NumberTest("+52 332 123 23 23", RegionCode.MX),
    )

    /**
     * Strings with number-like things that should only be found up to and including the
     * "strict_grouping" leniency level.
     */
    private val strictGroupingCases = listOf(
        NumberTest("(415) 6667777", RegionCode.US),
        NumberTest("415-6667777", RegionCode.US),
        // Should be found by strict grouping but not exact grouping, as the last two groups are
        // formatted together as a block.
        NumberTest("0800-2491234", RegionCode.DE),
        // Doesn't match any formatting in the test file, but almost matches an alternate format (the
        // last two groups have been squashed together here).
        NumberTest("0900-1 123123", RegionCode.DE),
        NumberTest("(0)900-1 123123", RegionCode.DE),
        NumberTest("0 900-1 123123", RegionCode.DE),
        // NDC also found as part of the country calling code; this shouldn't ruin the grouping
        // expectations.
        NumberTest("+33 3 34 2312", RegionCode.FR),
    )

    /** Strings with number-like things that should be found at all levels. */
    private val exactGroupingCases = listOf(
        NumberTest("\uFF14\uFF11\uFF15\uFF16\uFF16\uFF16\uFF17\uFF17\uFF17\uFF17", RegionCode.US),
        NumberTest("\uFF14\uFF11\uFF15-\uFF16\uFF16\uFF16-\uFF17\uFF17\uFF17\uFF17", RegionCode.US),
        NumberTest("4156667777", RegionCode.US),
        NumberTest("4156667777 x 123", RegionCode.US),
        NumberTest("415-666-7777", RegionCode.US),
        NumberTest("415/666-7777", RegionCode.US),
        NumberTest("415-666-7777 ext. 503", RegionCode.US),
        NumberTest("1 415 666 7777 x 123", RegionCode.US),
        NumberTest("+1 415-666-7777", RegionCode.US),
        NumberTest("+494949 49", RegionCode.DE),
        NumberTest("+49-49-34", RegionCode.DE),
        NumberTest("+49-4931-49", RegionCode.DE),
        NumberTest("04931-49", RegionCode.DE), // With National Prefix
        NumberTest("+49-494949", RegionCode.DE), // One group with country code
        NumberTest("+49-494949 ext. 49", RegionCode.DE),
        NumberTest("+49494949 ext. 49", RegionCode.DE),
        NumberTest("0494949", RegionCode.DE),
        NumberTest("0494949 ext. 49", RegionCode.DE),
        NumberTest("01 (33) 3461 2234", RegionCode.MX), // Optional NP present
        NumberTest("(33) 3461 2234", RegionCode.MX), // Optional NP omitted
        NumberTest("1800-10-10 22", RegionCode.AU), // Breakdown assistance number.
        // Doesn't match any formatting in the test file, but matches an alternate format exactly.
        NumberTest("0900-1 123 123", RegionCode.DE),
        NumberTest("(0)900-1 123 123", RegionCode.DE),
        NumberTest("0 900-1 123 123", RegionCode.DE),
        NumberTest("+33 3 34 23 12", RegionCode.FR),
    )

    @Test
    fun testMatchesWithPossibleLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(strictGroupingCases)
        testCases.addAll(exactGroupingCases)
        testCases.addAll(validCases)
        testCases.addAll(possibleOnlyCases)
        doTestNumberMatchesForLeniency(testCases, Leniency.POSSIBLE)
    }

    @Test
    fun testNonMatchesWithPossibleLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(impossibleCases)
        doTestNumberNonMatchesForLeniency(testCases, Leniency.POSSIBLE)
    }

    @Test
    fun testMatchesWithValidLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(strictGroupingCases)
        testCases.addAll(exactGroupingCases)
        testCases.addAll(validCases)
        doTestNumberMatchesForLeniency(testCases, Leniency.VALID)
    }

    @Test
    fun testNonMatchesWithValidLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(impossibleCases)
        testCases.addAll(possibleOnlyCases)
        doTestNumberNonMatchesForLeniency(testCases, Leniency.VALID)
    }

    @Test
    fun testMatchesWithStrictGroupingLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(strictGroupingCases)
        testCases.addAll(exactGroupingCases)
        doTestNumberMatchesForLeniency(testCases, Leniency.STRICT_GROUPING)
    }

    @Test
    fun testNonMatchesWithStrictGroupLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(impossibleCases)
        testCases.addAll(possibleOnlyCases)
        testCases.addAll(validCases)
        doTestNumberNonMatchesForLeniency(testCases, Leniency.STRICT_GROUPING)
    }

    @Test
    fun testMatchesWithExactGroupingLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(exactGroupingCases)
        doTestNumberMatchesForLeniency(testCases, Leniency.EXACT_GROUPING)
    }

    @Test
    fun testNonMatchesExactGroupLeniency() {
        val testCases = ArrayList<NumberTest>()
        testCases.addAll(impossibleCases)
        testCases.addAll(possibleOnlyCases)
        testCases.addAll(validCases)
        testCases.addAll(strictGroupingCases)
        doTestNumberNonMatchesForLeniency(testCases, Leniency.EXACT_GROUPING)
    }

    private fun doTestNumberMatchesForLeniency(testCases: List<NumberTest>, leniency: Leniency) {
        val noMatchFound = ArrayList<String>()
        val wrongMatchFound = ArrayList<String>()
        for (test in testCases) {
            val iterator = findNumbersForLeniency(test.rawString, test.region, leniency)
            val match = iterator.nextOrNull()
            if (match == null) {
                noMatchFound.add("No match found in $test for leniency: $leniency")
            } else if (test.rawString != match.rawString) {
                wrongMatchFound.add("Found wrong match in test $test. Found ${match.rawString}")
            }
        }
        assertEquals(emptyList(), noMatchFound)
        assertEquals(emptyList(), wrongMatchFound)
    }

    private fun doTestNumberNonMatchesForLeniency(testCases: List<NumberTest>, leniency: Leniency) {
        val matchFound = ArrayList<String>()
        for (test in testCases) {
            val iterator = findNumbersForLeniency(test.rawString, test.region, leniency)
            val match = iterator.nextOrNull()
            if (match != null) {
                matchFound.add("Match found in $test for leniency: $leniency")
            }
        }
        assertEquals(emptyList(), matchFound)
    }

    private fun findNumbersForLeniency(text: String, defaultCountry: String, leniency: Leniency): Iterator<PhoneNumberMatch> =
        phoneUtil.findNumbers(text, defaultCountry, leniency, Long.MAX_VALUE).iterator()
}

/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream as-you-type formatter tests for long IDDs and NDDs, short numbers and late prefix extraction.
 *
 * These tests run against the test metadata, not the bundled metadata, so they illustrate and
 * test functionality rather than guard against regressions in real numbering plans.
 */
class AsYouTypeFormatterPrefixesTest {
    private val phoneUtil = PhoneNumberUtil(testMetadataSource)

    @Test
    fun testAYTFLongIDD_AU() {
        val formatter = phoneUtil.getAsYouTypeFormatter("AU")
        // 0011 1 650 253 2250
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("001", formatter.inputDigit('1'))
        assertEquals("0011", formatter.inputDigit('1'))
        assertEquals("0011 1 ", formatter.inputDigit('1'))
        assertEquals("0011 1 6", formatter.inputDigit('6'))
        assertEquals("0011 1 65", formatter.inputDigit('5'))
        assertEquals("0011 1 650", formatter.inputDigit('0'))
        assertEquals("0011 1 650 2", formatter.inputDigit('2'))
        assertEquals("0011 1 650 25", formatter.inputDigit('5'))
        assertEquals("0011 1 650 253", formatter.inputDigit('3'))
        assertEquals("0011 1 650 253 2", formatter.inputDigit('2'))
        assertEquals("0011 1 650 253 22", formatter.inputDigit('2'))
        assertEquals("0011 1 650 253 222", formatter.inputDigit('2'))
        assertEquals("0011 1 650 253 2222", formatter.inputDigit('2'))

        // 0011 81 3332 2 5678
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("001", formatter.inputDigit('1'))
        assertEquals("0011", formatter.inputDigit('1'))
        assertEquals("00118", formatter.inputDigit('8'))
        assertEquals("0011 81 ", formatter.inputDigit('1'))
        assertEquals("0011 81 3", formatter.inputDigit('3'))
        assertEquals("0011 81 33", formatter.inputDigit('3'))
        assertEquals("0011 81 33 3", formatter.inputDigit('3'))
        assertEquals("0011 81 3332", formatter.inputDigit('2'))
        assertEquals("0011 81 3332 2", formatter.inputDigit('2'))
        assertEquals("0011 81 3332 2 5", formatter.inputDigit('5'))
        assertEquals("0011 81 3332 2 56", formatter.inputDigit('6'))
        assertEquals("0011 81 3332 2 567", formatter.inputDigit('7'))
        assertEquals("0011 81 3332 2 5678", formatter.inputDigit('8'))

        // 0011 244 250 253 222
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("001", formatter.inputDigit('1'))
        assertEquals("0011", formatter.inputDigit('1'))
        assertEquals("00112", formatter.inputDigit('2'))
        assertEquals("001124", formatter.inputDigit('4'))
        assertEquals("0011 244 ", formatter.inputDigit('4'))
        assertEquals("0011 244 2", formatter.inputDigit('2'))
        assertEquals("0011 244 25", formatter.inputDigit('5'))
        assertEquals("0011 244 250", formatter.inputDigit('0'))
        assertEquals("0011 244 250 2", formatter.inputDigit('2'))
        assertEquals("0011 244 250 25", formatter.inputDigit('5'))
        assertEquals("0011 244 250 253", formatter.inputDigit('3'))
        assertEquals("0011 244 250 253 2", formatter.inputDigit('2'))
        assertEquals("0011 244 250 253 22", formatter.inputDigit('2'))
        assertEquals("0011 244 250 253 222", formatter.inputDigit('2'))
    }

    @Test
    fun testAYTFLongIDD_KR() {
        val formatter = phoneUtil.getAsYouTypeFormatter("KR")
        // 00300 1 650 253 2222
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("003", formatter.inputDigit('3'))
        assertEquals("0030", formatter.inputDigit('0'))
        assertEquals("00300", formatter.inputDigit('0'))
        assertEquals("00300 1 ", formatter.inputDigit('1'))
        assertEquals("00300 1 6", formatter.inputDigit('6'))
        assertEquals("00300 1 65", formatter.inputDigit('5'))
        assertEquals("00300 1 650", formatter.inputDigit('0'))
        assertEquals("00300 1 650 2", formatter.inputDigit('2'))
        assertEquals("00300 1 650 25", formatter.inputDigit('5'))
        assertEquals("00300 1 650 253", formatter.inputDigit('3'))
        assertEquals("00300 1 650 253 2", formatter.inputDigit('2'))
        assertEquals("00300 1 650 253 22", formatter.inputDigit('2'))
        assertEquals("00300 1 650 253 222", formatter.inputDigit('2'))
        assertEquals("00300 1 650 253 2222", formatter.inputDigit('2'))
    }

    @Test
    fun testAYTFLongNDD_KR() {
        val formatter = phoneUtil.getAsYouTypeFormatter("KR")
        // 08811-9876-7890
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("08", formatter.inputDigit('8'))
        assertEquals("088", formatter.inputDigit('8'))
        assertEquals("0881", formatter.inputDigit('1'))
        assertEquals("08811", formatter.inputDigit('1'))
        assertEquals("08811-9", formatter.inputDigit('9'))
        assertEquals("08811-98", formatter.inputDigit('8'))
        assertEquals("08811-987", formatter.inputDigit('7'))
        assertEquals("08811-9876", formatter.inputDigit('6'))
        assertEquals("08811-9876-7", formatter.inputDigit('7'))
        assertEquals("08811-9876-78", formatter.inputDigit('8'))
        assertEquals("08811-9876-789", formatter.inputDigit('9'))
        assertEquals("08811-9876-7890", formatter.inputDigit('0'))

        // 08500 11-9876-7890
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("08", formatter.inputDigit('8'))
        assertEquals("085", formatter.inputDigit('5'))
        assertEquals("0850", formatter.inputDigit('0'))
        assertEquals("08500 ", formatter.inputDigit('0'))
        assertEquals("08500 1", formatter.inputDigit('1'))
        assertEquals("08500 11", formatter.inputDigit('1'))
        assertEquals("08500 11-9", formatter.inputDigit('9'))
        assertEquals("08500 11-98", formatter.inputDigit('8'))
        assertEquals("08500 11-987", formatter.inputDigit('7'))
        assertEquals("08500 11-9876", formatter.inputDigit('6'))
        assertEquals("08500 11-9876-7", formatter.inputDigit('7'))
        assertEquals("08500 11-9876-78", formatter.inputDigit('8'))
        assertEquals("08500 11-9876-789", formatter.inputDigit('9'))
        assertEquals("08500 11-9876-7890", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTFLongNDD_SG() {
        val formatter = phoneUtil.getAsYouTypeFormatter("SG")
        // 777777 9876 7890
        assertEquals("7", formatter.inputDigit('7'))
        assertEquals("77", formatter.inputDigit('7'))
        assertEquals("777", formatter.inputDigit('7'))
        assertEquals("7777", formatter.inputDigit('7'))
        assertEquals("77777", formatter.inputDigit('7'))
        assertEquals("777777 ", formatter.inputDigit('7'))
        assertEquals("777777 9", formatter.inputDigit('9'))
        assertEquals("777777 98", formatter.inputDigit('8'))
        assertEquals("777777 987", formatter.inputDigit('7'))
        assertEquals("777777 9876", formatter.inputDigit('6'))
        assertEquals("777777 9876 7", formatter.inputDigit('7'))
        assertEquals("777777 9876 78", formatter.inputDigit('8'))
        assertEquals("777777 9876 789", formatter.inputDigit('9'))
        assertEquals("777777 9876 7890", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTFShortNumberFormattingFix_AU() {
        // For Australia, the national prefix is not optional when formatting.
        val formatter = phoneUtil.getAsYouTypeFormatter("AU")

        // 1234567890 - For leading digit 1, the national prefix formatting rule has first group only.
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("12", formatter.inputDigit('2'))
        assertEquals("123", formatter.inputDigit('3'))
        assertEquals("1234", formatter.inputDigit('4'))
        assertEquals("1234 5", formatter.inputDigit('5'))
        assertEquals("1234 56", formatter.inputDigit('6'))
        assertEquals("1234 567", formatter.inputDigit('7'))
        assertEquals("1234 567 8", formatter.inputDigit('8'))
        assertEquals("1234 567 89", formatter.inputDigit('9'))
        assertEquals("1234 567 890", formatter.inputDigit('0'))

        // +61 1234 567 890 - Test the same number, but with the country code.
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+6", formatter.inputDigit('6'))
        assertEquals("+61 ", formatter.inputDigit('1'))
        assertEquals("+61 1", formatter.inputDigit('1'))
        assertEquals("+61 12", formatter.inputDigit('2'))
        assertEquals("+61 123", formatter.inputDigit('3'))
        assertEquals("+61 1234", formatter.inputDigit('4'))
        assertEquals("+61 1234 5", formatter.inputDigit('5'))
        assertEquals("+61 1234 56", formatter.inputDigit('6'))
        assertEquals("+61 1234 567", formatter.inputDigit('7'))
        assertEquals("+61 1234 567 8", formatter.inputDigit('8'))
        assertEquals("+61 1234 567 89", formatter.inputDigit('9'))
        assertEquals("+61 1234 567 890", formatter.inputDigit('0'))

        // 212345678 - For leading digit 2, the national prefix formatting rule puts the national prefix
        // before the first group.
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("02", formatter.inputDigit('2'))
        assertEquals("021", formatter.inputDigit('1'))
        assertEquals("02 12", formatter.inputDigit('2'))
        assertEquals("02 123", formatter.inputDigit('3'))
        assertEquals("02 1234", formatter.inputDigit('4'))
        assertEquals("02 1234 5", formatter.inputDigit('5'))
        assertEquals("02 1234 56", formatter.inputDigit('6'))
        assertEquals("02 1234 567", formatter.inputDigit('7'))
        assertEquals("02 1234 5678", formatter.inputDigit('8'))

        // 212345678 - Test the same number, but without the leading 0.
        formatter.clear()
        assertEquals("2", formatter.inputDigit('2'))
        assertEquals("21", formatter.inputDigit('1'))
        assertEquals("212", formatter.inputDigit('2'))
        assertEquals("2123", formatter.inputDigit('3'))
        assertEquals("21234", formatter.inputDigit('4'))
        assertEquals("212345", formatter.inputDigit('5'))
        assertEquals("2123456", formatter.inputDigit('6'))
        assertEquals("21234567", formatter.inputDigit('7'))
        assertEquals("212345678", formatter.inputDigit('8'))

        // +61 2 1234 5678 - Test the same number, but with the country code.
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+6", formatter.inputDigit('6'))
        assertEquals("+61 ", formatter.inputDigit('1'))
        assertEquals("+61 2", formatter.inputDigit('2'))
        assertEquals("+61 21", formatter.inputDigit('1'))
        assertEquals("+61 2 12", formatter.inputDigit('2'))
        assertEquals("+61 2 123", formatter.inputDigit('3'))
        assertEquals("+61 2 1234", formatter.inputDigit('4'))
        assertEquals("+61 2 1234 5", formatter.inputDigit('5'))
        assertEquals("+61 2 1234 56", formatter.inputDigit('6'))
        assertEquals("+61 2 1234 567", formatter.inputDigit('7'))
        assertEquals("+61 2 1234 5678", formatter.inputDigit('8'))
    }

    @Test
    fun testAYTFShortNumberFormattingFix_KR() {
        // For Korea, the national prefix is not optional when formatting, and the national prefix
        // formatting rule doesn't consist of only the first group.
        val formatter = phoneUtil.getAsYouTypeFormatter("KR")

        // 111
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("11", formatter.inputDigit('1'))
        assertEquals("111", formatter.inputDigit('1'))

        // 114
        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("11", formatter.inputDigit('1'))
        assertEquals("114", formatter.inputDigit('4'))

        // 13121234 - Test a mobile number without the national prefix. Even though it is not an
        // emergency number, it should be formatted as a block.
        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("13", formatter.inputDigit('3'))
        assertEquals("131", formatter.inputDigit('1'))
        assertEquals("1312", formatter.inputDigit('2'))
        assertEquals("13121", formatter.inputDigit('1'))
        assertEquals("131212", formatter.inputDigit('2'))
        assertEquals("1312123", formatter.inputDigit('3'))
        assertEquals("13121234", formatter.inputDigit('4'))

        // +82 131-2-1234 - Test the same number, but with the country code.
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+82 ", formatter.inputDigit('2'))
        assertEquals("+82 1", formatter.inputDigit('1'))
        assertEquals("+82 13", formatter.inputDigit('3'))
        assertEquals("+82 131", formatter.inputDigit('1'))
        assertEquals("+82 131-2", formatter.inputDigit('2'))
        assertEquals("+82 131-2-1", formatter.inputDigit('1'))
        assertEquals("+82 131-2-12", formatter.inputDigit('2'))
        assertEquals("+82 131-2-123", formatter.inputDigit('3'))
        assertEquals("+82 131-2-1234", formatter.inputDigit('4'))
    }

    @Test
    fun testAYTFShortNumberFormattingFix_MX() {
        // For Mexico, the national prefix is optional when formatting.
        val formatter = phoneUtil.getAsYouTypeFormatter("MX")

        // 911
        assertEquals("9", formatter.inputDigit('9'))
        assertEquals("91", formatter.inputDigit('1'))
        assertEquals("911", formatter.inputDigit('1'))

        // 800 123 4567 - Test a toll-free number, which should have a formatting rule applied to it
        // even though it doesn't begin with the national prefix.
        formatter.clear()
        assertEquals("8", formatter.inputDigit('8'))
        assertEquals("80", formatter.inputDigit('0'))
        assertEquals("800", formatter.inputDigit('0'))
        assertEquals("800 1", formatter.inputDigit('1'))
        assertEquals("800 12", formatter.inputDigit('2'))
        assertEquals("800 123", formatter.inputDigit('3'))
        assertEquals("800 123 4", formatter.inputDigit('4'))
        assertEquals("800 123 45", formatter.inputDigit('5'))
        assertEquals("800 123 456", formatter.inputDigit('6'))
        assertEquals("800 123 4567", formatter.inputDigit('7'))

        // +52 800 123 4567 - Test the same number, but with the country code.
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+52 ", formatter.inputDigit('2'))
        assertEquals("+52 8", formatter.inputDigit('8'))
        assertEquals("+52 80", formatter.inputDigit('0'))
        assertEquals("+52 800", formatter.inputDigit('0'))
        assertEquals("+52 800 1", formatter.inputDigit('1'))
        assertEquals("+52 800 12", formatter.inputDigit('2'))
        assertEquals("+52 800 123", formatter.inputDigit('3'))
        assertEquals("+52 800 123 4", formatter.inputDigit('4'))
        assertEquals("+52 800 123 45", formatter.inputDigit('5'))
        assertEquals("+52 800 123 456", formatter.inputDigit('6'))
        assertEquals("+52 800 123 4567", formatter.inputDigit('7'))
    }

    @Test
    fun testAYTFNoNationalPrefix() {
        val formatter = phoneUtil.getAsYouTypeFormatter("IT")

        assertEquals("3", formatter.inputDigit('3'))
        assertEquals("33", formatter.inputDigit('3'))
        assertEquals("333", formatter.inputDigit('3'))
        assertEquals("333 3", formatter.inputDigit('3'))
        assertEquals("333 33", formatter.inputDigit('3'))
        assertEquals("333 333", formatter.inputDigit('3'))
    }

    @Test
    fun testAYTFNoNationalPrefixFormattingRule() {
        val formatter = phoneUtil.getAsYouTypeFormatter("AO")

        assertEquals("3", formatter.inputDigit('3'))
        assertEquals("33", formatter.inputDigit('3'))
        assertEquals("333", formatter.inputDigit('3'))
        assertEquals("333 3", formatter.inputDigit('3'))
        assertEquals("333 33", formatter.inputDigit('3'))
        assertEquals("333 333", formatter.inputDigit('3'))
    }

    @Test
    fun testAYTFShortNumberFormattingFix_US() {
        // For the US, an initial 1 is treated specially.
        val formatter = phoneUtil.getAsYouTypeFormatter("US")

        // 101 - Test that the initial 1 is not treated as a national prefix.
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("10", formatter.inputDigit('0'))
        assertEquals("101", formatter.inputDigit('1'))

        // 112 - Test that the initial 1 is not treated as a national prefix.
        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("11", formatter.inputDigit('1'))
        assertEquals("112", formatter.inputDigit('2'))

        // 122 - Test that the initial 1 is treated as a national prefix.
        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("12", formatter.inputDigit('2'))
        assertEquals("1 22", formatter.inputDigit('2'))
    }

    @Test
    fun testAYTFClearNDDAfterIDDExtraction() {
        val formatter = phoneUtil.getAsYouTypeFormatter("KR")

        // Check that when we have successfully extracted an IDD, the previously extracted NDD is
        // cleared since it is no longer valid.
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("007", formatter.inputDigit('7'))
        assertEquals("0070", formatter.inputDigit('0'))
        assertEquals("00700", formatter.inputDigit('0'))
        assertEquals("0", formatter.extractedNationalPrefix)

        // Once the IDD "00700" has been extracted, it no longer makes sense for the initial "0" to be
        // treated as an NDD.
        assertEquals("00700 1 ", formatter.inputDigit('1'))
        assertEquals("", formatter.extractedNationalPrefix)

        assertEquals("00700 1 2", formatter.inputDigit('2'))
        assertEquals("00700 1 23", formatter.inputDigit('3'))
        assertEquals("00700 1 234", formatter.inputDigit('4'))
        assertEquals("00700 1 234 5", formatter.inputDigit('5'))
        assertEquals("00700 1 234 56", formatter.inputDigit('6'))
        assertEquals("00700 1 234 567", formatter.inputDigit('7'))
        assertEquals("00700 1 234 567 8", formatter.inputDigit('8'))
        assertEquals("00700 1 234 567 89", formatter.inputDigit('9'))
        assertEquals("00700 1 234 567 890", formatter.inputDigit('0'))
        assertEquals("00700 1 234 567 8901", formatter.inputDigit('1'))
        assertEquals("00700123456789012", formatter.inputDigit('2'))
        assertEquals("007001234567890123", formatter.inputDigit('3'))
        assertEquals("0070012345678901234", formatter.inputDigit('4'))
        assertEquals("00700123456789012345", formatter.inputDigit('5'))
        assertEquals("007001234567890123456", formatter.inputDigit('6'))
        assertEquals("0070012345678901234567", formatter.inputDigit('7'))
    }

    @Test
    fun testAYTFNumberPatternsBecomingInvalidShouldNotResultInDigitLoss() {
        val formatter = phoneUtil.getAsYouTypeFormatter("CN")

        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+86 ", formatter.inputDigit('6'))
        assertEquals("+86 9", formatter.inputDigit('9'))
        assertEquals("+86 98", formatter.inputDigit('8'))
        assertEquals("+86 988", formatter.inputDigit('8'))
        assertEquals("+86 988 1", formatter.inputDigit('1'))
        // Now the number pattern is no longer valid because there are multiple leading digit patterns
        // when we try again to extract a country code we should ensure we use the last leading digit
        // pattern, rather than the first one such that it *thinks* it's found a valid formatting rule
        // again.
        // https://github.com/google/libphonenumber/issues/437
        assertEquals("+8698812", formatter.inputDigit('2'))
        assertEquals("+86988123", formatter.inputDigit('3'))
        assertEquals("+869881234", formatter.inputDigit('4'))
        assertEquals("+8698812345", formatter.inputDigit('5'))
    }

    @Test
    fun testAYTFAndRememberPositionAfterLateIddExtraction() {
        val formatter = phoneUtil.getAsYouTypeFormatter("CL")

        // Matches CL's 11-digit domestic format before the 4-digit IDD "1230" is extracted.
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("12", formatter.inputDigit('2'))
        assertEquals("123", formatter.inputDigit('3'))
        assertEquals("1230", formatter.inputDigit('0'))
        assertEquals("1230 4", formatter.inputDigit('4'))
        assertEquals("1230 49", formatter.inputDigit('9'))
        assertEquals("1230 492", formatter.inputDigit('2'))
        assertEquals("1230 492 0", formatter.inputDigit('0'))
        assertEquals("1230 492 01", formatter.inputDigit('1'))
        assertEquals("1230 492 012", formatter.inputDigit('2'))
        assertEquals("1230 492 0123", formatter.inputDigit('3'))
        // Overflows the 11-digit domestic format.
        assertEquals("123049201234", formatter.inputDigit('4'))
        // Extracts IDD "1230" and DE country code "49", matching DE's single variable-length format
        // immediately without populating formattingTemplate.
        assertEquals("1230 49 201 2345", formatter.inputDigitAndRememberPosition('5'))
        assertEquals(16, formatter.rememberedPosition)
        // Subsequent digits must keep formatting enabled and preserve the adjusted remembered position.
        assertEquals("1230 49 201 23456", formatter.inputDigitAndRememberPosition('6'))
        assertEquals(17, formatter.rememberedPosition)
        assertEquals("1230 49 201 234567", formatter.inputDigit('7'))
        assertEquals(17, formatter.rememberedPosition)
        assertEquals("1230 49 201 2345678", formatter.inputDigit('8'))
        assertEquals("1230 49 201 23456789", formatter.inputDigit('9'))
        // Exceeds DE's 11-digit maximum format length; reverts to unformatted input and raw index.
        assertEquals("123049201234567890", formatter.inputDigit('0'))
        assertEquals(14, formatter.rememberedPosition)
    }
}

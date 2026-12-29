/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream as-you-type formatter tests: invalid regions, US numbers and caret positions, GB numbers.
 *
 * These tests run against the test metadata, not the bundled metadata, so they illustrate and
 * test functionality rather than guard against regressions in real numbering plans.
 */
class AsYouTypeFormatterTest {
    private val phoneUtil = PhoneNumberUtil(testMetadataSource)

    @Test
    fun testInvalidRegion() {
        val formatter = phoneUtil.getAsYouTypeFormatter("ZZ")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+4", formatter.inputDigit('4'))
        assertEquals("+48 ", formatter.inputDigit('8'))
        assertEquals("+48 8", formatter.inputDigit('8'))
        assertEquals("+48 88", formatter.inputDigit('8'))
        assertEquals("+48 88 1", formatter.inputDigit('1'))
        assertEquals("+48 88 12", formatter.inputDigit('2'))
        assertEquals("+48 88 123", formatter.inputDigit('3'))
        assertEquals("+48 88 123 1", formatter.inputDigit('1'))
        assertEquals("+48 88 123 12", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("65", formatter.inputDigit('5'))
        assertEquals("650", formatter.inputDigit('0'))
        assertEquals("6502", formatter.inputDigit('2'))
        assertEquals("65025", formatter.inputDigit('5'))
        assertEquals("650253", formatter.inputDigit('3'))
    }

    @Test
    fun testInvalidPlusSign() {
        val formatter = phoneUtil.getAsYouTypeFormatter("ZZ")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+4", formatter.inputDigit('4'))
        assertEquals("+48 ", formatter.inputDigit('8'))
        assertEquals("+48 8", formatter.inputDigit('8'))
        assertEquals("+48 88", formatter.inputDigit('8'))
        assertEquals("+48 88 1", formatter.inputDigit('1'))
        assertEquals("+48 88 12", formatter.inputDigit('2'))
        assertEquals("+48 88 123", formatter.inputDigit('3'))
        assertEquals("+48 88 123 1", formatter.inputDigit('1'))
        // A plus sign can only appear at the beginning of the number; otherwise, no formatting is
        // applied.
        assertEquals("+48881231+", formatter.inputDigit('+'))
        assertEquals("+48881231+2", formatter.inputDigit('2'))
    }

    @Test
    fun testTooLongNumberMatchingMultipleLeadingDigits() {
        // See https://github.com/google/libphonenumber/issues/36
        // The bug occurred last time for countries which have two formatting rules with exactly the
        // same leading digits pattern but differ in length.
        val formatter = phoneUtil.getAsYouTypeFormatter("ZZ")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+81 ", formatter.inputDigit('1'))
        assertEquals("+81 9", formatter.inputDigit('9'))
        assertEquals("+81 90", formatter.inputDigit('0'))
        assertEquals("+81 90 1", formatter.inputDigit('1'))
        assertEquals("+81 90 12", formatter.inputDigit('2'))
        assertEquals("+81 90 123", formatter.inputDigit('3'))
        assertEquals("+81 90 1234", formatter.inputDigit('4'))
        assertEquals("+81 90 1234 5", formatter.inputDigit('5'))
        assertEquals("+81 90 1234 56", formatter.inputDigit('6'))
        assertEquals("+81 90 1234 567", formatter.inputDigit('7'))
        assertEquals("+81 90 1234 5678", formatter.inputDigit('8'))
        assertEquals("+81 90 12 345 6789", formatter.inputDigit('9'))
        assertEquals("+81901234567890", formatter.inputDigit('0'))
        assertEquals("+819012345678901", formatter.inputDigit('1'))
    }

    @Test
    fun testCountryWithSpaceInNationalPrefixFormattingRule() {
        val formatter = phoneUtil.getAsYouTypeFormatter("BY")
        assertEquals("8", formatter.inputDigit('8'))
        assertEquals("88", formatter.inputDigit('8'))
        assertEquals("881", formatter.inputDigit('1'))
        assertEquals("8 819", formatter.inputDigit('9'))
        assertEquals("8 8190", formatter.inputDigit('0'))
        // The formatting rule for 5 digit numbers states that no space should be present after the
        // national prefix.
        assertEquals("881 901", formatter.inputDigit('1'))
        assertEquals("8 819 012", formatter.inputDigit('2'))
        // Too long, no formatting rule applies.
        assertEquals("88190123", formatter.inputDigit('3'))
    }

    @Test
    fun testCountryWithSpaceInNationalPrefixFormattingRuleAndLongNdd() {
        val formatter = phoneUtil.getAsYouTypeFormatter("BY")
        assertEquals("9", formatter.inputDigit('9'))
        assertEquals("99", formatter.inputDigit('9'))
        assertEquals("999", formatter.inputDigit('9'))
        assertEquals("9999", formatter.inputDigit('9'))
        assertEquals("99999 ", formatter.inputDigit('9'))
        assertEquals("99999 1", formatter.inputDigit('1'))
        assertEquals("99999 12", formatter.inputDigit('2'))
        assertEquals("99999 123", formatter.inputDigit('3'))
        assertEquals("99999 1234", formatter.inputDigit('4'))
        assertEquals("99999 12 345", formatter.inputDigit('5'))
    }

    @Test
    fun testAYTFUS() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("65", formatter.inputDigit('5'))
        assertEquals("650", formatter.inputDigit('0'))
        assertEquals("650 2", formatter.inputDigit('2'))
        assertEquals("650 25", formatter.inputDigit('5'))
        assertEquals("650 253", formatter.inputDigit('3'))
        // Note this is how a US local number (without area code) should be formatted.
        assertEquals("650 2532", formatter.inputDigit('2'))
        assertEquals("650 253 22", formatter.inputDigit('2'))
        assertEquals("650 253 222", formatter.inputDigit('2'))
        assertEquals("650 253 2222", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("16", formatter.inputDigit('6'))
        assertEquals("1 65", formatter.inputDigit('5'))
        assertEquals("1 650", formatter.inputDigit('0'))
        assertEquals("1 650 2", formatter.inputDigit('2'))
        assertEquals("1 650 25", formatter.inputDigit('5'))
        assertEquals("1 650 253", formatter.inputDigit('3'))
        assertEquals("1 650 253 2", formatter.inputDigit('2'))
        assertEquals("1 650 253 22", formatter.inputDigit('2'))
        assertEquals("1 650 253 222", formatter.inputDigit('2'))
        assertEquals("1 650 253 2222", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011 ", formatter.inputDigit('1'))
        assertEquals("011 4", formatter.inputDigit('4'))
        assertEquals("011 44 ", formatter.inputDigit('4'))
        assertEquals("011 44 6", formatter.inputDigit('6'))
        assertEquals("011 44 61", formatter.inputDigit('1'))
        assertEquals("011 44 6 12", formatter.inputDigit('2'))
        assertEquals("011 44 6 123", formatter.inputDigit('3'))
        assertEquals("011 44 6 123 1", formatter.inputDigit('1'))
        assertEquals("011 44 6 123 12", formatter.inputDigit('2'))
        assertEquals("011 44 6 123 123", formatter.inputDigit('3'))
        assertEquals("011 44 6 123 123 1", formatter.inputDigit('1'))
        assertEquals("011 44 6 123 123 12", formatter.inputDigit('2'))
        assertEquals("011 44 6 123 123 123", formatter.inputDigit('3'))

        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011 ", formatter.inputDigit('1'))
        assertEquals("011 5", formatter.inputDigit('5'))
        assertEquals("011 54 ", formatter.inputDigit('4'))
        assertEquals("011 54 9", formatter.inputDigit('9'))
        assertEquals("011 54 91", formatter.inputDigit('1'))
        assertEquals("011 54 9 11", formatter.inputDigit('1'))
        assertEquals("011 54 9 11 2", formatter.inputDigit('2'))
        assertEquals("011 54 9 11 23", formatter.inputDigit('3'))
        assertEquals("011 54 9 11 231", formatter.inputDigit('1'))
        assertEquals("011 54 9 11 2312", formatter.inputDigit('2'))
        assertEquals("011 54 9 11 2312 1", formatter.inputDigit('1'))
        assertEquals("011 54 9 11 2312 12", formatter.inputDigit('2'))
        assertEquals("011 54 9 11 2312 123", formatter.inputDigit('3'))
        assertEquals("011 54 9 11 2312 1234", formatter.inputDigit('4'))

        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011 ", formatter.inputDigit('1'))
        assertEquals("011 2", formatter.inputDigit('2'))
        assertEquals("011 24", formatter.inputDigit('4'))
        assertEquals("011 244 ", formatter.inputDigit('4'))
        assertEquals("011 244 2", formatter.inputDigit('2'))
        assertEquals("011 244 28", formatter.inputDigit('8'))
        assertEquals("011 244 280", formatter.inputDigit('0'))
        assertEquals("011 244 280 0", formatter.inputDigit('0'))
        assertEquals("011 244 280 00", formatter.inputDigit('0'))
        assertEquals("011 244 280 000", formatter.inputDigit('0'))
        assertEquals("011 244 280 000 0", formatter.inputDigit('0'))
        assertEquals("011 244 280 000 00", formatter.inputDigit('0'))
        assertEquals("011 244 280 000 000", formatter.inputDigit('0'))

        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+4", formatter.inputDigit('4'))
        assertEquals("+48 ", formatter.inputDigit('8'))
        assertEquals("+48 8", formatter.inputDigit('8'))
        assertEquals("+48 88", formatter.inputDigit('8'))
        assertEquals("+48 88 1", formatter.inputDigit('1'))
        assertEquals("+48 88 12", formatter.inputDigit('2'))
        assertEquals("+48 88 123", formatter.inputDigit('3'))
        assertEquals("+48 88 123 1", formatter.inputDigit('1'))
        assertEquals("+48 88 123 12", formatter.inputDigit('2'))
        assertEquals("+48 88 123 12 1", formatter.inputDigit('1'))
        assertEquals("+48 88 123 12 12", formatter.inputDigit('2'))
    }

    @Test
    fun testAYTFUSFullWidthCharacters() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("\uFF16", formatter.inputDigit('\uFF16'))
        assertEquals("\uFF16\uFF15", formatter.inputDigit('\uFF15'))
        assertEquals("650", formatter.inputDigit('\uFF10'))
        assertEquals("650 2", formatter.inputDigit('\uFF12'))
        assertEquals("650 25", formatter.inputDigit('\uFF15'))
        assertEquals("650 253", formatter.inputDigit('\uFF13'))
        assertEquals("650 2532", formatter.inputDigit('\uFF12'))
        assertEquals("650 253 22", formatter.inputDigit('\uFF12'))
        assertEquals("650 253 222", formatter.inputDigit('\uFF12'))
        assertEquals("650 253 2222", formatter.inputDigit('\uFF12'))
    }

    @Test
    fun testAYTFUSMobileShortCode() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("*", formatter.inputDigit('*'))
        assertEquals("*1", formatter.inputDigit('1'))
        assertEquals("*12", formatter.inputDigit('2'))
        assertEquals("*121", formatter.inputDigit('1'))
        assertEquals("*121#", formatter.inputDigit('#'))
    }

    @Test
    fun testAYTFUSVanityNumber() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("8", formatter.inputDigit('8'))
        assertEquals("80", formatter.inputDigit('0'))
        assertEquals("800", formatter.inputDigit('0'))
        assertEquals("800 ", formatter.inputDigit(' '))
        assertEquals("800 M", formatter.inputDigit('M'))
        assertEquals("800 MY", formatter.inputDigit('Y'))
        assertEquals("800 MY ", formatter.inputDigit(' '))
        assertEquals("800 MY A", formatter.inputDigit('A'))
        assertEquals("800 MY AP", formatter.inputDigit('P'))
        assertEquals("800 MY APP", formatter.inputDigit('P'))
        assertEquals("800 MY APPL", formatter.inputDigit('L'))
        assertEquals("800 MY APPLE", formatter.inputDigit('E'))
    }

    @Test
    fun testAYTFAndRememberPositionUS() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        assertEquals("1", formatter.inputDigitAndRememberPosition('1'))
        assertEquals(1, formatter.rememberedPosition)
        assertEquals("16", formatter.inputDigit('6'))
        assertEquals("1 65", formatter.inputDigit('5'))
        assertEquals(1, formatter.rememberedPosition)
        assertEquals("1 650", formatter.inputDigitAndRememberPosition('0'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("1 650 2", formatter.inputDigit('2'))
        assertEquals("1 650 25", formatter.inputDigit('5'))
        // Note the remembered position for digit "0" changes from 4 to 5, because a space is now
        // inserted in the front.
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("1 650 253", formatter.inputDigit('3'))
        assertEquals("1 650 253 2", formatter.inputDigit('2'))
        assertEquals("1 650 253 22", formatter.inputDigit('2'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("1 650 253 222", formatter.inputDigitAndRememberPosition('2'))
        assertEquals(13, formatter.rememberedPosition)
        assertEquals("1 650 253 2222", formatter.inputDigit('2'))
        assertEquals(13, formatter.rememberedPosition)
        assertEquals("165025322222", formatter.inputDigit('2'))
        assertEquals(10, formatter.rememberedPosition)
        assertEquals("1650253222222", formatter.inputDigit('2'))
        assertEquals(10, formatter.rememberedPosition)

        formatter.clear()
        assertEquals("1", formatter.inputDigit('1'))
        assertEquals("16", formatter.inputDigitAndRememberPosition('6'))
        assertEquals(2, formatter.rememberedPosition)
        assertEquals("1 65", formatter.inputDigit('5'))
        assertEquals("1 650", formatter.inputDigit('0'))
        assertEquals(3, formatter.rememberedPosition)
        assertEquals("1 650 2", formatter.inputDigit('2'))
        assertEquals("1 650 25", formatter.inputDigit('5'))
        assertEquals(3, formatter.rememberedPosition)
        assertEquals("1 650 253", formatter.inputDigit('3'))
        assertEquals("1 650 253 2", formatter.inputDigit('2'))
        assertEquals("1 650 253 22", formatter.inputDigit('2'))
        assertEquals(3, formatter.rememberedPosition)
        assertEquals("1 650 253 222", formatter.inputDigit('2'))
        assertEquals("1 650 253 2222", formatter.inputDigit('2'))
        assertEquals("165025322222", formatter.inputDigit('2'))
        assertEquals(2, formatter.rememberedPosition)
        assertEquals("1650253222222", formatter.inputDigit('2'))
        assertEquals(2, formatter.rememberedPosition)

        formatter.clear()
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("65", formatter.inputDigit('5'))
        assertEquals("650", formatter.inputDigit('0'))
        assertEquals("650 2", formatter.inputDigit('2'))
        assertEquals("650 25", formatter.inputDigit('5'))
        assertEquals("650 253", formatter.inputDigit('3'))
        assertEquals("650 2532", formatter.inputDigitAndRememberPosition('2'))
        assertEquals(8, formatter.rememberedPosition)
        assertEquals("650 253 22", formatter.inputDigit('2'))
        assertEquals(9, formatter.rememberedPosition)
        assertEquals("650 253 222", formatter.inputDigit('2'))
        // No more formatting when semicolon is entered.
        assertEquals("650253222;", formatter.inputDigit(';'))
        assertEquals(7, formatter.rememberedPosition)
        assertEquals("650253222;2", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("6", formatter.inputDigit('6'))
        assertEquals("65", formatter.inputDigit('5'))
        assertEquals("650", formatter.inputDigit('0'))
        // No more formatting when users choose to do their own formatting.
        assertEquals("650-", formatter.inputDigit('-'))
        assertEquals("650-2", formatter.inputDigitAndRememberPosition('2'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("650-25", formatter.inputDigit('5'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("650-253", formatter.inputDigit('3'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("650-253-", formatter.inputDigit('-'))
        assertEquals("650-253-2", formatter.inputDigit('2'))
        assertEquals("650-253-22", formatter.inputDigit('2'))
        assertEquals("650-253-222", formatter.inputDigit('2'))
        assertEquals("650-253-2222", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011 ", formatter.inputDigit('1'))
        assertEquals("011 4", formatter.inputDigitAndRememberPosition('4'))
        assertEquals("011 48 ", formatter.inputDigit('8'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("011 48 8", formatter.inputDigit('8'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("011 48 88", formatter.inputDigit('8'))
        assertEquals("011 48 88 1", formatter.inputDigit('1'))
        assertEquals("011 48 88 12", formatter.inputDigit('2'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("011 48 88 123", formatter.inputDigit('3'))
        assertEquals("011 48 88 123 1", formatter.inputDigit('1'))
        assertEquals("011 48 88 123 12", formatter.inputDigit('2'))
        assertEquals("011 48 88 123 12 1", formatter.inputDigit('1'))
        assertEquals("011 48 88 123 12 12", formatter.inputDigit('2'))

        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+1", formatter.inputDigit('1'))
        assertEquals("+1 6", formatter.inputDigitAndRememberPosition('6'))
        assertEquals("+1 65", formatter.inputDigit('5'))
        assertEquals("+1 650", formatter.inputDigit('0'))
        assertEquals(4, formatter.rememberedPosition)
        assertEquals("+1 650 2", formatter.inputDigit('2'))
        assertEquals(4, formatter.rememberedPosition)
        assertEquals("+1 650 25", formatter.inputDigit('5'))
        assertEquals("+1 650 253", formatter.inputDigitAndRememberPosition('3'))
        assertEquals("+1 650 253 2", formatter.inputDigit('2'))
        assertEquals("+1 650 253 22", formatter.inputDigit('2'))
        assertEquals("+1 650 253 222", formatter.inputDigit('2'))
        assertEquals(10, formatter.rememberedPosition)

        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+1", formatter.inputDigit('1'))
        assertEquals("+1 6", formatter.inputDigitAndRememberPosition('6'))
        assertEquals("+1 65", formatter.inputDigit('5'))
        assertEquals("+1 650", formatter.inputDigit('0'))
        assertEquals(4, formatter.rememberedPosition)
        assertEquals("+1 650 2", formatter.inputDigit('2'))
        assertEquals(4, formatter.rememberedPosition)
        assertEquals("+1 650 25", formatter.inputDigit('5'))
        assertEquals("+1 650 253", formatter.inputDigit('3'))
        assertEquals("+1 650 253 2", formatter.inputDigit('2'))
        assertEquals("+1 650 253 22", formatter.inputDigit('2'))
        assertEquals("+1 650 253 222", formatter.inputDigit('2'))
        assertEquals("+1650253222;", formatter.inputDigit(';'))
        assertEquals(3, formatter.rememberedPosition)
    }

    @Test
    fun testAYTFGBFixedLine() {
        val formatter = phoneUtil.getAsYouTypeFormatter("GB")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("02", formatter.inputDigit('2'))
        assertEquals("020", formatter.inputDigit('0'))
        assertEquals("020 7", formatter.inputDigitAndRememberPosition('7'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("020 70", formatter.inputDigit('0'))
        assertEquals("020 703", formatter.inputDigit('3'))
        assertEquals(5, formatter.rememberedPosition)
        assertEquals("020 7031", formatter.inputDigit('1'))
        assertEquals("020 7031 3", formatter.inputDigit('3'))
        assertEquals("020 7031 30", formatter.inputDigit('0'))
        assertEquals("020 7031 300", formatter.inputDigit('0'))
        assertEquals("020 7031 3000", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTFGBTollFree() {
        val formatter = phoneUtil.getAsYouTypeFormatter("GB")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("08", formatter.inputDigit('8'))
        assertEquals("080", formatter.inputDigit('0'))
        assertEquals("080 7", formatter.inputDigit('7'))
        assertEquals("080 70", formatter.inputDigit('0'))
        assertEquals("080 703", formatter.inputDigit('3'))
        assertEquals("080 7031", formatter.inputDigit('1'))
        assertEquals("080 7031 3", formatter.inputDigit('3'))
        assertEquals("080 7031 30", formatter.inputDigit('0'))
        assertEquals("080 7031 300", formatter.inputDigit('0'))
        assertEquals("080 7031 3000", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTFGBPremiumRate() {
        val formatter = phoneUtil.getAsYouTypeFormatter("GB")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("09", formatter.inputDigit('9'))
        assertEquals("090", formatter.inputDigit('0'))
        assertEquals("090 7", formatter.inputDigit('7'))
        assertEquals("090 70", formatter.inputDigit('0'))
        assertEquals("090 703", formatter.inputDigit('3'))
        assertEquals("090 7031", formatter.inputDigit('1'))
        assertEquals("090 7031 3", formatter.inputDigit('3'))
        assertEquals("090 7031 30", formatter.inputDigit('0'))
        assertEquals("090 7031 300", formatter.inputDigit('0'))
        assertEquals("090 7031 3000", formatter.inputDigit('0'))
    }
}

/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream as-you-type formatter tests for NZ, DE, AR, KR, MX, toll-free and multiple leading digit patterns.
 *
 * These tests run against the test metadata, not the bundled metadata, so they illustrate and
 * test functionality rather than guard against regressions in real numbering plans.
 */
class AsYouTypeFormatterRegionsTest {
    private val phoneUtil = PhoneNumberUtil(testMetadataSource)

    @Test
    fun testAYTFNZMobile() {
        val formatter = phoneUtil.getAsYouTypeFormatter("NZ")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("02", formatter.inputDigit('2'))
        assertEquals("021", formatter.inputDigit('1'))
        assertEquals("02-11", formatter.inputDigit('1'))
        assertEquals("02-112", formatter.inputDigit('2'))
        // Note the unittest is using fake metadata which might produce non-ideal results.
        assertEquals("02-112 3", formatter.inputDigit('3'))
        assertEquals("02-112 34", formatter.inputDigit('4'))
        assertEquals("02-112 345", formatter.inputDigit('5'))
        assertEquals("02-112 3456", formatter.inputDigit('6'))
    }

    @Test
    fun testAYTFDE() {
        val formatter = phoneUtil.getAsYouTypeFormatter("DE")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("03", formatter.inputDigit('3'))
        assertEquals("030", formatter.inputDigit('0'))
        assertEquals("030/1", formatter.inputDigit('1'))
        assertEquals("030/12", formatter.inputDigit('2'))
        assertEquals("030/123", formatter.inputDigit('3'))
        assertEquals("030/1234", formatter.inputDigit('4'))

        // 04134 1234
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("04", formatter.inputDigit('4'))
        assertEquals("041", formatter.inputDigit('1'))
        assertEquals("041 3", formatter.inputDigit('3'))
        assertEquals("041 34", formatter.inputDigit('4'))
        assertEquals("04134 1", formatter.inputDigit('1'))
        assertEquals("04134 12", formatter.inputDigit('2'))
        assertEquals("04134 123", formatter.inputDigit('3'))
        assertEquals("04134 1234", formatter.inputDigit('4'))

        // 08021 2345
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("08", formatter.inputDigit('8'))
        assertEquals("080", formatter.inputDigit('0'))
        assertEquals("080 2", formatter.inputDigit('2'))
        assertEquals("080 21", formatter.inputDigit('1'))
        assertEquals("08021 2", formatter.inputDigit('2'))
        assertEquals("08021 23", formatter.inputDigit('3'))
        assertEquals("08021 234", formatter.inputDigit('4'))
        assertEquals("08021 2345", formatter.inputDigit('5'))

        // 00 1 650 253 2250
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("00", formatter.inputDigit('0'))
        assertEquals("00 1 ", formatter.inputDigit('1'))
        assertEquals("00 1 6", formatter.inputDigit('6'))
        assertEquals("00 1 65", formatter.inputDigit('5'))
        assertEquals("00 1 650", formatter.inputDigit('0'))
        assertEquals("00 1 650 2", formatter.inputDigit('2'))
        assertEquals("00 1 650 25", formatter.inputDigit('5'))
        assertEquals("00 1 650 253", formatter.inputDigit('3'))
        assertEquals("00 1 650 253 2", formatter.inputDigit('2'))
        assertEquals("00 1 650 253 22", formatter.inputDigit('2'))
        assertEquals("00 1 650 253 222", formatter.inputDigit('2'))
        assertEquals("00 1 650 253 2222", formatter.inputDigit('2'))
    }

    @Test
    fun testAYTFAR() {
        val formatter = phoneUtil.getAsYouTypeFormatter("AR")
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011", formatter.inputDigit('1'))
        assertEquals("011 7", formatter.inputDigit('7'))
        assertEquals("011 70", formatter.inputDigit('0'))
        assertEquals("011 703", formatter.inputDigit('3'))
        assertEquals("011 7031", formatter.inputDigit('1'))
        assertEquals("011 7031-3", formatter.inputDigit('3'))
        assertEquals("011 7031-30", formatter.inputDigit('0'))
        assertEquals("011 7031-300", formatter.inputDigit('0'))
        assertEquals("011 7031-3000", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTFARMobile() {
        val formatter = phoneUtil.getAsYouTypeFormatter("AR")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+54 ", formatter.inputDigit('4'))
        assertEquals("+54 9", formatter.inputDigit('9'))
        assertEquals("+54 91", formatter.inputDigit('1'))
        assertEquals("+54 9 11", formatter.inputDigit('1'))
        assertEquals("+54 9 11 2", formatter.inputDigit('2'))
        assertEquals("+54 9 11 23", formatter.inputDigit('3'))
        assertEquals("+54 9 11 231", formatter.inputDigit('1'))
        assertEquals("+54 9 11 2312", formatter.inputDigit('2'))
        assertEquals("+54 9 11 2312 1", formatter.inputDigit('1'))
        assertEquals("+54 9 11 2312 12", formatter.inputDigit('2'))
        assertEquals("+54 9 11 2312 123", formatter.inputDigit('3'))
        assertEquals("+54 9 11 2312 1234", formatter.inputDigit('4'))
    }

    @Test
    fun testAYTFKR() {
        // +82 51 234 5678
        val formatter = phoneUtil.getAsYouTypeFormatter("KR")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+82 ", formatter.inputDigit('2'))
        assertEquals("+82 5", formatter.inputDigit('5'))
        assertEquals("+82 51", formatter.inputDigit('1'))
        assertEquals("+82 51-2", formatter.inputDigit('2'))
        assertEquals("+82 51-23", formatter.inputDigit('3'))
        assertEquals("+82 51-234", formatter.inputDigit('4'))
        assertEquals("+82 51-234-5", formatter.inputDigit('5'))
        assertEquals("+82 51-234-56", formatter.inputDigit('6'))
        assertEquals("+82 51-234-567", formatter.inputDigit('7'))
        assertEquals("+82 51-234-5678", formatter.inputDigit('8'))

        // +82 2 531 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+82 ", formatter.inputDigit('2'))
        assertEquals("+82 2", formatter.inputDigit('2'))
        assertEquals("+82 25", formatter.inputDigit('5'))
        assertEquals("+82 2-53", formatter.inputDigit('3'))
        assertEquals("+82 2-531", formatter.inputDigit('1'))
        assertEquals("+82 2-531-5", formatter.inputDigit('5'))
        assertEquals("+82 2-531-56", formatter.inputDigit('6'))
        assertEquals("+82 2-531-567", formatter.inputDigit('7'))
        assertEquals("+82 2-531-5678", formatter.inputDigit('8'))

        // +82 2 3665 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+82 ", formatter.inputDigit('2'))
        assertEquals("+82 2", formatter.inputDigit('2'))
        assertEquals("+82 23", formatter.inputDigit('3'))
        assertEquals("+82 2-36", formatter.inputDigit('6'))
        assertEquals("+82 2-366", formatter.inputDigit('6'))
        assertEquals("+82 2-3665", formatter.inputDigit('5'))
        assertEquals("+82 2-3665-5", formatter.inputDigit('5'))
        assertEquals("+82 2-3665-56", formatter.inputDigit('6'))
        assertEquals("+82 2-3665-567", formatter.inputDigit('7'))
        assertEquals("+82 2-3665-5678", formatter.inputDigit('8'))

        // 02-114
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("02", formatter.inputDigit('2'))
        assertEquals("021", formatter.inputDigit('1'))
        assertEquals("02-11", formatter.inputDigit('1'))
        assertEquals("02-114", formatter.inputDigit('4'))

        // 02-1300
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("02", formatter.inputDigit('2'))
        assertEquals("021", formatter.inputDigit('1'))
        assertEquals("02-13", formatter.inputDigit('3'))
        assertEquals("02-130", formatter.inputDigit('0'))
        assertEquals("02-1300", formatter.inputDigit('0'))

        // 011-456-7890
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011", formatter.inputDigit('1'))
        assertEquals("011-4", formatter.inputDigit('4'))
        assertEquals("011-45", formatter.inputDigit('5'))
        assertEquals("011-456", formatter.inputDigit('6'))
        assertEquals("011-456-7", formatter.inputDigit('7'))
        assertEquals("011-456-78", formatter.inputDigit('8'))
        assertEquals("011-456-789", formatter.inputDigit('9'))
        assertEquals("011-456-7890", formatter.inputDigit('0'))

        // 011-9876-7890
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011", formatter.inputDigit('1'))
        assertEquals("011-9", formatter.inputDigit('9'))
        assertEquals("011-98", formatter.inputDigit('8'))
        assertEquals("011-987", formatter.inputDigit('7'))
        assertEquals("011-9876", formatter.inputDigit('6'))
        assertEquals("011-9876-7", formatter.inputDigit('7'))
        assertEquals("011-9876-78", formatter.inputDigit('8'))
        assertEquals("011-9876-789", formatter.inputDigit('9'))
        assertEquals("011-9876-7890", formatter.inputDigit('0'))
    }

    @Test
    fun testAYTF_MX() {
        val formatter = phoneUtil.getAsYouTypeFormatter("MX")

        // +52 800 123 4567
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

        // +529011234567, proactively ensuring that no formatting is applied, where a format is chosen
        // that would otherwise have led to some digits being dropped.
        formatter.clear()
        assertEquals("9", formatter.inputDigit('9'))
        assertEquals("90", formatter.inputDigit('0'))
        assertEquals("901", formatter.inputDigit('1'))
        assertEquals("9011", formatter.inputDigit('1'))
        assertEquals("90112", formatter.inputDigit('2'))
        assertEquals("901123", formatter.inputDigit('3'))
        assertEquals("9011234", formatter.inputDigit('4'))
        assertEquals("90112345", formatter.inputDigit('5'))
        assertEquals("901123456", formatter.inputDigit('6'))
        assertEquals("9011234567", formatter.inputDigit('7'))

        // +52 55 1234 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+52 ", formatter.inputDigit('2'))
        assertEquals("+52 5", formatter.inputDigit('5'))
        assertEquals("+52 55", formatter.inputDigit('5'))
        assertEquals("+52 55 1", formatter.inputDigit('1'))
        assertEquals("+52 55 12", formatter.inputDigit('2'))
        assertEquals("+52 55 123", formatter.inputDigit('3'))
        assertEquals("+52 55 1234", formatter.inputDigit('4'))
        assertEquals("+52 55 1234 5", formatter.inputDigit('5'))
        assertEquals("+52 55 1234 56", formatter.inputDigit('6'))
        assertEquals("+52 55 1234 567", formatter.inputDigit('7'))
        assertEquals("+52 55 1234 5678", formatter.inputDigit('8'))

        // +52 212 345 6789
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+52 ", formatter.inputDigit('2'))
        assertEquals("+52 2", formatter.inputDigit('2'))
        assertEquals("+52 21", formatter.inputDigit('1'))
        assertEquals("+52 212", formatter.inputDigit('2'))
        assertEquals("+52 212 3", formatter.inputDigit('3'))
        assertEquals("+52 212 34", formatter.inputDigit('4'))
        assertEquals("+52 212 345", formatter.inputDigit('5'))
        assertEquals("+52 212 345 6", formatter.inputDigit('6'))
        assertEquals("+52 212 345 67", formatter.inputDigit('7'))
        assertEquals("+52 212 345 678", formatter.inputDigit('8'))
        assertEquals("+52 212 345 6789", formatter.inputDigit('9'))

        // +52 1 55 1234 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+52 ", formatter.inputDigit('2'))
        assertEquals("+52 1", formatter.inputDigit('1'))
        assertEquals("+52 15", formatter.inputDigit('5'))
        assertEquals("+52 1 55", formatter.inputDigit('5'))
        assertEquals("+52 1 55 1", formatter.inputDigit('1'))
        assertEquals("+52 1 55 12", formatter.inputDigit('2'))
        assertEquals("+52 1 55 123", formatter.inputDigit('3'))
        assertEquals("+52 1 55 1234", formatter.inputDigit('4'))
        assertEquals("+52 1 55 1234 5", formatter.inputDigit('5'))
        assertEquals("+52 1 55 1234 56", formatter.inputDigit('6'))
        assertEquals("+52 1 55 1234 567", formatter.inputDigit('7'))
        assertEquals("+52 1 55 1234 5678", formatter.inputDigit('8'))

        // +52 1 541 234 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+5", formatter.inputDigit('5'))
        assertEquals("+52 ", formatter.inputDigit('2'))
        assertEquals("+52 1", formatter.inputDigit('1'))
        assertEquals("+52 15", formatter.inputDigit('5'))
        assertEquals("+52 1 54", formatter.inputDigit('4'))
        assertEquals("+52 1 541", formatter.inputDigit('1'))
        assertEquals("+52 1 541 2", formatter.inputDigit('2'))
        assertEquals("+52 1 541 23", formatter.inputDigit('3'))
        assertEquals("+52 1 541 234", formatter.inputDigit('4'))
        assertEquals("+52 1 541 234 5", formatter.inputDigit('5'))
        assertEquals("+52 1 541 234 56", formatter.inputDigit('6'))
        assertEquals("+52 1 541 234 567", formatter.inputDigit('7'))
        assertEquals("+52 1 541 234 5678", formatter.inputDigit('8'))
    }

    @Test
    fun testAYTF_International_Toll_Free() {
        val formatter = phoneUtil.getAsYouTypeFormatter("US")
        // +800 1234 5678
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+80", formatter.inputDigit('0'))
        assertEquals("+800 ", formatter.inputDigit('0'))
        assertEquals("+800 1", formatter.inputDigit('1'))
        assertEquals("+800 12", formatter.inputDigit('2'))
        assertEquals("+800 123", formatter.inputDigit('3'))
        assertEquals("+800 1234", formatter.inputDigit('4'))
        assertEquals("+800 1234 5", formatter.inputDigit('5'))
        assertEquals("+800 1234 56", formatter.inputDigit('6'))
        assertEquals("+800 1234 567", formatter.inputDigit('7'))
        assertEquals("+800 1234 5678", formatter.inputDigit('8'))
        assertEquals("+800123456789", formatter.inputDigit('9'))
    }

    @Test
    fun testAYTFMultipleLeadingDigitPatterns() {
        // +81 50 2345 6789
        val formatter = phoneUtil.getAsYouTypeFormatter("JP")
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+81 ", formatter.inputDigit('1'))
        assertEquals("+81 5", formatter.inputDigit('5'))
        assertEquals("+81 50", formatter.inputDigit('0'))
        assertEquals("+81 50 2", formatter.inputDigit('2'))
        assertEquals("+81 50 23", formatter.inputDigit('3'))
        assertEquals("+81 50 234", formatter.inputDigit('4'))
        assertEquals("+81 50 2345", formatter.inputDigit('5'))
        assertEquals("+81 50 2345 6", formatter.inputDigit('6'))
        assertEquals("+81 50 2345 67", formatter.inputDigit('7'))
        assertEquals("+81 50 2345 678", formatter.inputDigit('8'))
        assertEquals("+81 50 2345 6789", formatter.inputDigit('9'))

        // +81 222 12 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+81 ", formatter.inputDigit('1'))
        assertEquals("+81 2", formatter.inputDigit('2'))
        assertEquals("+81 22", formatter.inputDigit('2'))
        assertEquals("+81 22 2", formatter.inputDigit('2'))
        assertEquals("+81 22 21", formatter.inputDigit('1'))
        assertEquals("+81 2221 2", formatter.inputDigit('2'))
        assertEquals("+81 222 12 5", formatter.inputDigit('5'))
        assertEquals("+81 222 12 56", formatter.inputDigit('6'))
        assertEquals("+81 222 12 567", formatter.inputDigit('7'))
        assertEquals("+81 222 12 5678", formatter.inputDigit('8'))

        // 011113
        formatter.clear()
        assertEquals("0", formatter.inputDigit('0'))
        assertEquals("01", formatter.inputDigit('1'))
        assertEquals("011", formatter.inputDigit('1'))
        assertEquals("011 1", formatter.inputDigit('1'))
        assertEquals("011 11", formatter.inputDigit('1'))
        assertEquals("011113", formatter.inputDigit('3'))

        // +81 3332 2 5678
        formatter.clear()
        assertEquals("+", formatter.inputDigit('+'))
        assertEquals("+8", formatter.inputDigit('8'))
        assertEquals("+81 ", formatter.inputDigit('1'))
        assertEquals("+81 3", formatter.inputDigit('3'))
        assertEquals("+81 33", formatter.inputDigit('3'))
        assertEquals("+81 33 3", formatter.inputDigit('3'))
        assertEquals("+81 3332", formatter.inputDigit('2'))
        assertEquals("+81 3332 2", formatter.inputDigit('2'))
        assertEquals("+81 3332 2 5", formatter.inputDigit('5'))
        assertEquals("+81 3332 2 56", formatter.inputDigit('6'))
        assertEquals("+81 3332 2 567", formatter.inputDigit('7'))
        assertEquals("+81 3332 2 5678", formatter.inputDigit('8'))
    }
}

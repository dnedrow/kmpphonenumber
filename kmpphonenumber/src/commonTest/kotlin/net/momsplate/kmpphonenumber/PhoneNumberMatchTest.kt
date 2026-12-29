/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PhoneNumberMatchTest {
    /**
     * Equality and hash code must be based on the covered range and corresponding phone number.
     * Range and number correctness are tested by [PhoneNumberMatcherTest].
     */
    @Test
    fun testValueTypeSemantics() {
        val number = PhoneNumber(0, 0L)
        val match1 = PhoneNumberMatch(10, "1 800 234 45 67", number)
        val match2 = PhoneNumberMatch(10, "1 800 234 45 67", number)

        assertEquals(match1, match2)
        assertEquals(match1.hashCode(), match2.hashCode())
        assertEquals(match1.start, match2.start)
        assertEquals(match1.end, match2.end)
        assertEquals(match1.number, match2.number)
        assertEquals(match1.rawString, match2.rawString)
        assertEquals("1 800 234 45 67", match1.rawString)
    }

    @Test
    fun testIllegalArguments() {
        assertFailsWith<IllegalArgumentException> { PhoneNumberMatch(-110, "1 800 234 45 67", PhoneNumber(0, 0L)) }
    }

    @Test
    fun endAndTextForm() {
        val match = PhoneNumberMatch(10, "1 800 234 45 67", PhoneNumber(0, 0L))
        assertEquals(25, match.end)
        assertEquals("PhoneNumberMatch [10,25) 1 800 234 45 67", match.toString())
    }
}

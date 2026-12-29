/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.PhoneNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Tests for the PhoneNumber object itself (upstream's `PhonenumberTest`).
 */
class PhoneNumberTest {

    @Test
    fun equalSimpleNumber() {
        val numberA = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L)

        val numberB = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L)

        assertEquals(numberA, numberB)
        assertEquals(numberA.hashCode(), numberB.hashCode())
    }

    @Test
    fun equalWithItalianLeadingZeroSetToDefault() {
        val numberA = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L, italianLeadingZero = false)

        val numberB = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L)

        // These should still be equal, since the default value for this field is false.
        assertEquals(numberA, numberB)
        assertEquals(numberA.hashCode(), numberB.hashCode())
    }

    @Test
    fun equalWithCountryCodeSourceSet() {
        // Upstream leaves the country code and national number unset, which reads as 0.
        val numberA = PhoneNumber(
            countryCode = 0,
            nationalNumber = 0,
            rawInput = "+1 650 253 00 00",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )
        val numberB = PhoneNumber(
            countryCode = 0,
            nationalNumber = 0,
            rawInput = "+1 650 253 00 00",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )
        assertEquals(numberA, numberB)
        assertEquals(numberA.hashCode(), numberB.hashCode())
    }

    @Test
    fun nonEqualWithItalianLeadingZeroSetToTrue() {
        val numberA = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L, italianLeadingZero = true)

        val numberB = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L)

        assertFalse(numberA.equals(numberB))
        assertFalse(numberA.hashCode() == numberB.hashCode())
    }

    @Test
    fun nonEqualWithDifferingRawInput() {
        val numberA = PhoneNumber(
            countryCode = 1,
            nationalNumber = 6502530000L,
            rawInput = "+1 650 253 00 00",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )

        // Although these numbers would pass an isNumberMatch test, they are not considered "equal" as
        // objects, since their raw input is different.
        val numberB = PhoneNumber(
            countryCode = 1,
            nationalNumber = 6502530000L,
            rawInput = "+1-650-253-00-00",
            countryCodeSource = CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN,
        )

        assertFalse(numberA.equals(numberB))
        assertFalse(numberA.hashCode() == numberB.hashCode())
    }

    @Test
    fun nonEqualWithPreferredDomesticCarrierCodeSetToDefault() {
        val numberA = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L, preferredDomesticCarrierCode = "")

        val numberB = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L)

        assertFalse(numberA.equals(numberB))
        // Upstream also asserts that the hash codes differ, because its hash code mixes in whether
        // the carrier code was set. A data class hashes the property values only, and an empty
        // string and null both hash to 0, so that assertion does not hold for the port (nor does
        // the hashCode contract require it).
    }

    @Test
    fun equalWithPreferredDomesticCarrierCodeSetToDefault() {
        val numberA = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L, preferredDomesticCarrierCode = "")

        val numberB = PhoneNumber(countryCode = 1, nationalNumber = 6502530000L, preferredDomesticCarrierCode = "")

        assertEquals(numberA, numberB)
        assertEquals(numberA.hashCode(), numberB.hashCode())
    }
}

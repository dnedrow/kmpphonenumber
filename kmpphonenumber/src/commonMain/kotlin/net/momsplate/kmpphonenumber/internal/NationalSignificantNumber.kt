/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.PhoneNumber

/** Leading zeros beyond this many are ignored, so that a hostile value cannot exhaust memory. */
private const val MAX_LEADING_ZEROS = 10

/**
 * Returns the national significant number of [number]: its national number preceded by any
 * leading zeros it carries, without a national prefix or formatting.
 */
internal fun nationalSignificantNumberOf(number: PhoneNumber): String {
    // Leading zeros are part of the number itself, not a national prefix.
    if (!number.italianLeadingZero || number.numberOfLeadingZeros <= 0) return number.nationalNumber.toString()
    return "0".repeat(minOf(number.numberOfLeadingZeros, MAX_LEADING_ZEROS)) + number.nationalNumber
}

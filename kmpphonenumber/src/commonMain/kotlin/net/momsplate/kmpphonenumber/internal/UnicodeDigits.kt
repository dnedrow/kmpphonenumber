package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.internal.metadata.generated.DECIMAL_DIGIT_ZEROS

/**
 * Decimal digits of every script in the Basic Multilingual Plane.
 *
 * Platform notions of "digit" differ in which Unicode version they follow, and regex classes such
 * as `\d` and `\p{Nd}` differ between engines. The library therefore uses one table, generated at
 * build time, for both character tests and regular expression classes.
 */
internal object UnicodeDigits {
    /** Zero digits in ascending order; each starts a block of ten consecutive digits. */
    private val zeros: CharArray = DECIMAL_DIGIT_ZEROS.toCharArray()

    /**
     * Character class contents matching any decimal digit, for use inside `[...]`, equivalent to
     * `\p{Nd}` restricted to the Basic Multilingual Plane.
     */
    val regexClass: String = buildString {
        for (zero in zeros) append(zero).append('-').append(zero + 9)
    }

    /** Returns the numeric value of [c] if it is a decimal digit in any script, or -1. */
    fun digitValue(c: Char): Int {
        if (c in '0'..'9') return c - '0'
        if (c < zeros[1]) return -1
        var low = 1
        var high = zeros.size - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            val zero = zeros[middle]
            when {
                c < zero -> high = middle - 1
                c > zero + 9 -> low = middle + 1
                else -> return c - zero
            }
        }
        return -1
    }

    fun isDigit(c: Char): Boolean = digitValue(c) >= 0
}

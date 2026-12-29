/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

/**
 * A phone number found in text by [PhoneNumberUtil.findNumbers].
 *
 * For the text `Call me at +1 425 882-8080 for details.` searched with region `US`, the match
 * has [start] 11, [end] 26, [rawString] `+1 425 882-8080`, and [number] equal to the result of
 * parsing [rawString].
 *
 * @property start Index of the first character of the match within the searched text.
 * @property rawString The matched text, exactly as it appears in the searched text.
 * @property number The phone number the matched text was parsed into.
 * @throws IllegalArgumentException if [start] is negative
 */
public data class PhoneNumberMatch(val start: Int, val rawString: String, val number: PhoneNumber) {
    init {
        require(start >= 0) { "Start index must be >= 0." }
    }

    /** Index after the last character of the match within the searched text. */
    public val end: Int get() = start + rawString.length

    override fun toString(): String = "PhoneNumberMatch [$start,$end) $rawString"
}

/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.prefixmapper

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi

/** An immutable map from phone number prefixes to descriptions, queried by longest matching prefix. */
@InternalPhoneNumberApi
public class PhonePrefixMap private constructor(
    private val prefixes: IntArray,
    private val descriptions: Array<String>,
    /** The distinct digit counts of [prefixes], longest first. */
    private val lengths: IntArray,
) {
    /** Number of prefixes in the map. */
    public val size: Int get() = prefixes.size

    /**
     * Returns the description of the longest prefix of [number], or null if no prefix matches.
     * [number] is a country calling code followed by a national significant number.
     */
    public fun lookup(number: Long): String? {
        val digits = number.toString()
        for (length in lengths) {
            if (digits.length < length) continue
            val index = indexOf(digits.substring(0, length).toInt())
            if (index >= 0) return descriptions[index]
        }
        return null
    }

    /** Binary search; the standard library's is not available for primitive arrays on every target. */
    private fun indexOf(prefix: Int): Int {
        var low = 0
        var high = prefixes.size - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            val candidate = prefixes[middle]
            when {
                candidate < prefix -> low = middle + 1
                candidate > prefix -> high = middle - 1
                else -> return middle
            }
        }
        return -1
    }

    public companion object {
        /**
         * Decodes newline-separated `prefix|description` records in ascending prefix order. A
         * record without a `|` has the same description as the record before it.
         */
        public fun decode(encoded: String): PhonePrefixMap {
            if (encoded.isEmpty()) return PhonePrefixMap(IntArray(0), emptyArray(), IntArray(0))
            val records = encoded.split('\n')
            val prefixes = IntArray(records.size)
            val descriptions = ArrayList<String>(records.size)
            val lengths = mutableSetOf<Int>()
            var previous = ""
            records.forEachIndexed { index, record ->
                val separator = record.indexOf('|')
                val prefix = if (separator < 0) record else record.substring(0, separator)
                if (separator >= 0) previous = record.substring(separator + 1)
                prefixes[index] = prefix.toInt()
                descriptions += previous
                lengths += prefix.length
            }
            return PhonePrefixMap(prefixes, descriptions.toTypedArray(), lengths.sortedDescending().toIntArray())
        }
    }
}

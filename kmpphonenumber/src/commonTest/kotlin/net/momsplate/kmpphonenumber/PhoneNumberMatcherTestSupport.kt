/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

/**
 * The context of a number under test: the phone number to be found is inserted between
 * [leadingText] and [trailingText].
 */
internal class NumberContext(val leadingText: String, val trailingText: String)

/** A number under test and the region for which it should be valid. */
internal class NumberTest(val rawString: String, val region: String) {
    override fun toString(): String = "$rawString ($region)"
}

internal fun <T> Iterator<T>.nextOrNull(): T? = if (hasNext()) next() else null

internal fun hasNoMatches(matches: Sequence<PhoneNumberMatch>): Boolean = !matches.iterator().hasNext()

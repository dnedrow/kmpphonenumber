/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.PhoneNumber

/**
 * Mutable scratch copy of a [PhoneNumber], used while parsing, where upstream fills in a number
 * field by field. Never shared between calls.
 */
internal class PhoneNumberBuilder {
    var countryCode: Int = 0
    var nationalNumber: Long = 0
    var extension: String? = null
    var italianLeadingZero: Boolean = false
    var numberOfLeadingZeros: Int = 1
    var rawInput: String? = null
    var countryCodeSource: CountryCodeSource? = null
    var preferredDomesticCarrierCode: String? = null

    fun build(): PhoneNumber = PhoneNumber(
        countryCode = countryCode,
        nationalNumber = nationalNumber,
        extension = extension,
        italianLeadingZero = italianLeadingZero,
        numberOfLeadingZeros = numberOfLeadingZeros,
        rawInput = rawInput,
        countryCodeSource = countryCodeSource,
        preferredDomesticCarrierCode = preferredDomesticCarrierCode,
    )
}

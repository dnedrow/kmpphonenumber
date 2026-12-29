/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.carrier

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.carrier.generated.GeneratedCarrierData
import net.momsplate.kmpphonenumber.prefixmapper.PrefixDescriptions
import net.momsplate.kmpphonenumber.prefixmapper.RawPrefixData

/**
 * Reports the carrier a phone number was originally assigned to, using only data bundled with
 * the library.
 *
 * The data describes number ranges as first allocated. Where numbers can be ported between
 * carriers, a number may no longer belong to the carrier reported for its range; use
 * [getSafeDisplayName] when the name will be shown to users.
 */
@OptIn(InternalPhoneNumberApi::class)
public class PhoneNumberToCarrierMapper internal constructor(
    private val phoneUtil: PhoneNumberUtil,
    data: RawPrefixData,
) {
    private val descriptions = PrefixDescriptions(data)

    /**
     * Returns the name, in [language], of the carrier [number] was originally assigned to, or an
     * empty string if none is known.
     *
     * The number is assumed to be valid and suitable for carrier lookup, which mobile and pager
     * numbers are. Use [getNameForNumber] to have that checked.
     */
    public fun getNameForValidNumber(number: PhoneNumber, language: LanguageTag): String =
        descriptions.descriptionFor(number, phoneUtil.getNationalSignificantNumber(number), language)

    /**
     * As [getNameForValidNumber], but returns an empty string unless the number is a valid mobile,
     * fixed-line-or-mobile, or pager number.
     */
    public fun getNameForNumber(number: PhoneNumber, language: LanguageTag): String =
        if (isMobile(phoneUtil.getNumberType(number))) getNameForValidNumber(number, language) else ""

    /**
     * Returns the carrier name only when it is safe to show to users: the number is valid and its
     * region does not support mobile number portability. Otherwise returns an empty string.
     */
    public fun getSafeDisplayName(number: PhoneNumber, language: LanguageTag): String =
        if (phoneUtil.isMobileNumberPortableRegion(phoneUtil.getRegionCodeForNumber(number))) "" else getNameForNumber(number, language)

    /** Whether numbers of [numberType] support carrier lookup. */
    private fun isMobile(numberType: PhoneNumberType): Boolean =
        numberType == PhoneNumberType.MOBILE ||
            numberType == PhoneNumberType.FIXED_LINE_OR_MOBILE ||
            numberType == PhoneNumberType.PAGER

    public companion object {
        /** Shared instance backed by the bundled carrier data. */
        public val default: PhoneNumberToCarrierMapper by lazy {
            PhoneNumberToCarrierMapper(PhoneNumberUtil.default, GeneratedCarrierData)
        }
    }
}

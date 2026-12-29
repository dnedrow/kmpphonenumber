/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.geocoder

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.NumberParseException
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.geocoder.generated.GeneratedGeocodingData
import net.momsplate.kmpphonenumber.prefixmapper.PrefixDescriptions
import net.momsplate.kmpphonenumber.prefixmapper.RawPrefixData

/**
 * Describes where a phone number is from, using only data bundled with the library.
 *
 * A description is the most specific place known for the number, such as a city or state, or
 * failing that the name of its country. Country names come from the CLDR release reported by
 * [cldrVersion]; they are available in the languages that have place data and in English
 * otherwise.
 */
@OptIn(InternalPhoneNumberApi::class)
public class PhoneNumberOfflineGeocoder internal constructor(
    private val phoneUtil: PhoneNumberUtil,
    data: RawPrefixData,
) {
    private val descriptions = PrefixDescriptions(data)

    /**
     * Returns the display name of the country [number] is from, or an empty string if it could be
     * from several countries.
     */
    private fun getCountryNameForNumber(number: PhoneNumber, language: LanguageTag): String {
        val regionCodes = phoneUtil.getRegionCodesForCountryCode(number.countryCode)
        if (regionCodes.size == 1) return getRegionDisplayName(regionCodes[0], language)
        var regionWhereNumberIsValid: String? = null
        for (regionCode in regionCodes) {
            if (phoneUtil.isValidNumberForRegion(number, regionCode)) {
                // Valid for a second region: the country is ambiguous, so say nothing.
                if (regionWhereNumberIsValid != null) return ""
                regionWhereNumberIsValid = regionCode
            }
        }
        return getRegionDisplayName(regionWhereNumberIsValid, language)
    }

    private fun getRegionDisplayName(regionCode: String?, language: LanguageTag): String =
        if (regionCode == null || regionCode == UNKNOWN_REGION || regionCode == PhoneNumberUtil.REGION_CODE_FOR_NON_GEO_ENTITY) {
            ""
        } else {
            CountryNames.nameOf(regionCode, language)
        }

    /**
     * Returns a description of [number] in [language]: the place it is from if known, otherwise
     * the name of its country.
     *
     * The number is assumed to be valid and suitable for geocoding, which fixed-line and mobile
     * numbers are. Use [getDescriptionForNumber] to have that checked.
     *
     * @return the description, or an empty string if the number could be from several countries
     *   or its country calling code is invalid
     */
    public fun getDescriptionForValidNumber(number: PhoneNumber, language: LanguageTag): String {
        val mobileToken = PhoneNumberUtil.getCountryMobileToken(number.countryCode)
        val nationalNumber = phoneUtil.getNationalSignificantNumber(number)
        val areaDescription = if (mobileToken != null && nationalNumber.startsWith(mobileToken)) {
            // In some countries, such as Argentina, mobile numbers carry a token before the
            // national destination code, which must be removed before geocoding.
            val withoutToken = nationalNumber.substring(mobileToken.length)
            val region = phoneUtil.getRegionCodeForCountryCode(number.countryCode)
            val copiedNumber = try {
                phoneUtil.parse(withoutToken, region)
            } catch (_: NumberParseException) {
                number
            }
            descriptions.descriptionFor(copiedNumber, phoneUtil.getNationalSignificantNumber(copiedNumber), language)
        } else {
            descriptions.descriptionFor(number, nationalNumber, language)
        }
        return areaDescription.ifEmpty { getCountryNameForNumber(number, language) }
    }

    /**
     * As [getDescriptionForValidNumber], but tailored to a user in [userRegion]. A number from the
     * user's own region is described by place only; a number from elsewhere by its country name.
     *
     * For example, a user in the United States sees "Mountain View, CA" for a number that a user
     * in the United Kingdom sees as "United States".
     *
     * @param userRegion the user's two-letter uppercase CLDR region code
     */
    public fun getDescriptionForValidNumber(number: PhoneNumber, language: LanguageTag, userRegion: String): String {
        val regionCode = phoneUtil.getRegionCodeForNumber(number)
        if (userRegion == regionCode) return getDescriptionForValidNumber(number, language)
        return getRegionDisplayName(regionCode, language)
    }

    /**
     * As [getDescriptionForValidNumber], but checks the number first.
     *
     * @return the description, or an empty string if the number is invalid or could be from
     *   several countries
     */
    public fun getDescriptionForNumber(number: PhoneNumber, language: LanguageTag): String {
        val numberType = phoneUtil.getNumberType(number)
        return when {
            numberType == PhoneNumberType.UNKNOWN -> ""
            !phoneUtil.isNumberGeographical(numberType, number.countryCode) -> getCountryNameForNumber(number, language)
            else -> getDescriptionForValidNumber(number, language)
        }
    }

    /**
     * As [getDescriptionForValidNumber] with a user region, but checks the number first.
     *
     * @param userRegion the user's two-letter uppercase CLDR region code
     * @return the description, or an empty string if the number is invalid or could be from
     *   several countries
     */
    public fun getDescriptionForNumber(number: PhoneNumber, language: LanguageTag, userRegion: String): String {
        val numberType = phoneUtil.getNumberType(number)
        return when {
            numberType == PhoneNumberType.UNKNOWN -> ""
            !phoneUtil.isNumberGeographical(numberType, number.countryCode) -> getCountryNameForNumber(number, language)
            else -> getDescriptionForValidNumber(number, language, userRegion)
        }
    }

    public companion object {
        private const val UNKNOWN_REGION = "ZZ"

        /** Shared instance backed by the bundled geocoding data. */
        public val default: PhoneNumberOfflineGeocoder by lazy {
            PhoneNumberOfflineGeocoder(PhoneNumberUtil.default, GeneratedGeocodingData)
        }

        /** The CLDR release the bundled country names were generated from. */
        public val cldrVersion: String get() = net.momsplate.kmpphonenumber.geocoder.generated.CLDR_VERSION
    }
}

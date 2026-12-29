/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import net.momsplate.kmpphonenumber.internal.nationalSignificantNumberOf

/** Cost categories of short numbers. */
public enum class ShortNumberCost {
    TOLL_FREE,
    STANDARD_RATE,
    PREMIUM_RATE,
    UNKNOWN_COST,
}

/**
 * Methods for getting information about short phone numbers, such as short codes and emergency
 * numbers. Most commercial short numbers are not handled here, but by [PhoneNumberUtil].
 *
 * Instances are immutable and safe to share between threads.
 */
public class ShortNumberInfo internal constructor(private val metadataSource: MetadataSource) {

    public companion object {
        /** Shared instance backed by the bundled metadata. */
        public val default: ShortNumberInfo by lazy { ShortNumberInfo(MetadataSource.default) }

        // In these regions, an emergency number with extra digits appended no longer connects to
        // the emergency service.
        private val REGIONS_WHERE_EMERGENCY_NUMBERS_MUST_BE_EXACT: Set<String> = setOf("BR", "CL", "NI")
    }

    /** The region codes for which short number information is available. */
    public val supportedRegions: Set<String> get() = metadataSource.shortNumberRegions

    // The regions sharing a country calling code, main region first; `001` stands for a
    // non-geographical calling code, and an unknown calling code has no regions.
    private fun getRegionCodesForCountryCode(countryCallingCode: Int): List<String> =
        metadataSource.countryCodeToRegionCodes[countryCallingCode] ?: emptyList()

    private fun regionDialingFromMatchesNumber(number: PhoneNumber, regionDialingFrom: String?): Boolean =
        regionDialingFrom in getRegionCodesForCountryCode(number.countryCode)

    private fun getShortNumberMetadataForRegion(regionCode: String?): PhoneMetadata? =
        if (regionCode == null) null else metadataSource.shortNumberForRegion(regionCode)

    /**
     * Returns whether [number] is a possible short number when dialed from [regionDialingFrom].
     * This is a more lenient check than [isValidShortNumberForRegion].
     */
    public fun isPossibleShortNumberForRegion(number: PhoneNumber, regionDialingFrom: String?): Boolean {
        if (!regionDialingFromMatchesNumber(number, regionDialingFrom)) return false
        val phoneMetadata = getShortNumberMetadataForRegion(regionDialingFrom) ?: return false
        val numberLength = getNationalSignificantNumber(number).length
        return numberLength in phoneMetadata.generalDesc.possibleLengths
    }

    /**
     * Returns whether [number] is a possible short number. If its country calling code is shared
     * by several regions, the number only has to be possible in one of them. This is a more
     * lenient check than [isValidShortNumber].
     */
    public fun isPossibleShortNumber(number: PhoneNumber): Boolean {
        val regionCodes = getRegionCodesForCountryCode(number.countryCode)
        val shortNumberLength = getNationalSignificantNumber(number).length
        for (region in regionCodes) {
            val phoneMetadata = getShortNumberMetadataForRegion(region) ?: continue
            if (shortNumberLength in phoneMetadata.generalDesc.possibleLengths) return true
        }
        return false
    }

    /**
     * Returns whether [number] matches a valid short number pattern when dialed from
     * [regionDialingFrom]. This does not verify that the number is actually in use, which cannot
     * be told from the number alone.
     */
    public fun isValidShortNumberForRegion(number: PhoneNumber, regionDialingFrom: String?): Boolean {
        if (!regionDialingFromMatchesNumber(number, regionDialingFrom)) return false
        val phoneMetadata = getShortNumberMetadataForRegion(regionDialingFrom) ?: return false
        val shortNumber = getNationalSignificantNumber(number)
        if (!matchesPossibleNumberAndNationalNumber(shortNumber, phoneMetadata.generalDesc)) return false
        return matchesPossibleNumberAndNationalNumber(shortNumber, phoneMetadata.shortCode)
    }

    /**
     * Returns whether [number] matches a valid short number pattern. If its country calling code
     * is shared by several regions, the number only has to be valid in one of them. This does not
     * verify that the number is actually in use, which cannot be told from the number alone.
     */
    public fun isValidShortNumber(number: PhoneNumber): Boolean {
        val regionCodes = getRegionCodesForCountryCode(number.countryCode)
        val regionCode = getRegionCodeForShortNumberFromRegionList(number, regionCodes)
        if (regionCodes.size > 1 && regionCode != null) {
            // Finding a matching region among several already verified validity for that region.
            return true
        }
        return isValidShortNumberForRegion(number, regionCode)
    }

    /**
     * Returns the expected cost category of [number] when dialed from [regionDialingFrom].
     *
     * Nothing is implied about the validity of the number, and an invalid number may match any
     * cost category; check [isValidShortNumberForRegion] first if validity matters. Emergency
     * numbers are always considered toll-free. The region the number was parsed for and the
     * region checked against need not be the same.
     *
     * @return the cost category, or [ShortNumberCost.UNKNOWN_COST] if the number matches none
     */
    public fun getExpectedCostForRegion(number: PhoneNumber, regionDialingFrom: String?): ShortNumberCost {
        if (!regionDialingFromMatchesNumber(number, regionDialingFrom)) return ShortNumberCost.UNKNOWN_COST
        val phoneMetadata = getShortNumberMetadataForRegion(regionDialingFrom) ?: return ShortNumberCost.UNKNOWN_COST
        val shortNumber = getNationalSignificantNumber(number)

        // A sub-type has no possible lengths of its own when they equal those of the general
        // description, so checking the general description first allows an early exit.
        if (shortNumber.length !in phoneMetadata.generalDesc.possibleLengths) return ShortNumberCost.UNKNOWN_COST

        // Tested in order of decreasing expense: should patterns overlap, the most expensive
        // matching category wins.
        if (matchesPossibleNumberAndNationalNumber(shortNumber, phoneMetadata.premiumRate)) return ShortNumberCost.PREMIUM_RATE
        if (matchesPossibleNumberAndNationalNumber(shortNumber, phoneMetadata.standardRate)) return ShortNumberCost.STANDARD_RATE
        if (matchesPossibleNumberAndNationalNumber(shortNumber, phoneMetadata.tollFree)) return ShortNumberCost.TOLL_FREE
        // Emergency numbers are implicitly toll-free.
        if (isEmergencyNumber(shortNumber, regionDialingFrom)) return ShortNumberCost.TOLL_FREE
        return ShortNumberCost.UNKNOWN_COST
    }

    /**
     * Returns the expected cost category of [number]; nothing is implied about its validity.
     *
     * If the country calling code belongs to a single region, this behaves exactly like
     * [getExpectedCostForRegion]. If it is shared by several regions, the highest cost in the
     * sequence `PREMIUM_RATE`, `UNKNOWN_COST`, `STANDARD_RATE`, `TOLL_FREE` is returned.
     * `UNKNOWN_COST` ranks that high because a number of unknown cost in one region might be
     * premium rate there, so the cheaper category of another region cannot be assumed. For
     * example, a number that is standard rate in the US and toll-free in Canada is reported as
     * standard rate, since both share a country calling code.
     *
     * If the region the number is dialed from is known, prefer [getExpectedCostForRegion].
     */
    public fun getExpectedCost(number: PhoneNumber): ShortNumberCost {
        val regionCodes = getRegionCodesForCountryCode(number.countryCode)
        if (regionCodes.isEmpty()) return ShortNumberCost.UNKNOWN_COST
        if (regionCodes.size == 1) return getExpectedCostForRegion(number, regionCodes[0])
        var cost = ShortNumberCost.TOLL_FREE
        for (regionCode in regionCodes) {
            when (getExpectedCostForRegion(number, regionCode)) {
                ShortNumberCost.PREMIUM_RATE -> return ShortNumberCost.PREMIUM_RATE
                ShortNumberCost.UNKNOWN_COST -> cost = ShortNumberCost.UNKNOWN_COST
                ShortNumberCost.STANDARD_RATE -> if (cost != ShortNumberCost.UNKNOWN_COST) cost = ShortNumberCost.STANDARD_RATE
                ShortNumberCost.TOLL_FREE -> {}
            }
        }
        return cost
    }

    // With more than one candidate region, returns the first one the number is valid for.
    private fun getRegionCodeForShortNumberFromRegionList(number: PhoneNumber, regionCodes: List<String>): String? {
        if (regionCodes.isEmpty()) return null
        if (regionCodes.size == 1) return regionCodes[0]
        val nationalNumber = getNationalSignificantNumber(number)
        for (regionCode in regionCodes) {
            val phoneMetadata = getShortNumberMetadataForRegion(regionCode)
            if (phoneMetadata != null && matchesPossibleNumberAndNationalNumber(nationalNumber, phoneMetadata.shortCode)) {
                return regionCode
            }
        }
        return null
    }

    /**
     * Returns a valid short number for [regionCode], or null if the metadata has none or the
     * region is not supported.
     */
    public fun getExampleShortNumber(regionCode: String?): String? {
        val phoneMetadata = getShortNumberMetadataForRegion(regionCode) ?: return null
        val desc = phoneMetadata.shortCode
        return if (desc.hasExampleNumber) desc.exampleNumber else null
    }

    /**
     * Returns a valid short number of the cost category [cost] for [regionCode], or null if the
     * metadata has none, the region is not supported, or [cost] is [ShortNumberCost.UNKNOWN_COST].
     */
    public fun getExampleShortNumberForCost(regionCode: String?, cost: ShortNumberCost): String? {
        val phoneMetadata = getShortNumberMetadataForRegion(regionCode) ?: return null
        val desc = when (cost) {
            ShortNumberCost.TOLL_FREE -> phoneMetadata.tollFree
            ShortNumberCost.STANDARD_RATE -> phoneMetadata.standardRate
            ShortNumberCost.PREMIUM_RATE -> phoneMetadata.premiumRate
            // Numbers of unknown cost are what remains once the other categories are excluded.
            ShortNumberCost.UNKNOWN_COST -> null
        }
        return if (desc != null && desc.hasExampleNumber) desc.exampleNumber else null
    }

    /**
     * Returns whether [number], exactly as dialed, might connect to an emergency service in
     * [regionCode].
     *
     * This takes text rather than a [PhoneNumber] because it has to tell apart cases such as
     * "+1 911" and "911": the latter connects to an emergency service, the former may not. The
     * number may contain formatting, and may have extra digits appended where the region
     * tolerates that.
     */
    public fun connectsToEmergencyNumber(number: String, regionCode: String?): Boolean =
        matchesEmergencyNumberHelper(number, regionCode, allowPrefixMatch = true)

    /**
     * Returns whether [number] exactly matches an emergency service number in [regionCode].
     *
     * The number may contain formatting, but no extra digits. A number for which this returns
     * true also satisfies [connectsToEmergencyNumber].
     */
    public fun isEmergencyNumber(number: CharSequence, regionCode: String?): Boolean =
        matchesEmergencyNumberHelper(number, regionCode, allowPrefixMatch = false)

    private fun matchesEmergencyNumberHelper(number: CharSequence, regionCode: String?, allowPrefixMatch: Boolean): Boolean {
        val possibleNumber = PhoneNumberUtil.extractPossibleNumber(number)
        if (PhoneNumberUtil.PLUS_CHARS_PATTERN.lookingAt(possibleNumber.toString()) != null) {
            // Dialing the country calling code before an emergency number, as in +1911, is not
            // believed to work.
            return false
        }
        val metadata = getShortNumberMetadataForRegion(regionCode) ?: return false
        val normalizedNumber = PhoneNumberUtil.normalizeDigitsOnly(possibleNumber)
        val allowPrefixMatchForRegion = allowPrefixMatch && regionCode !in REGIONS_WHERE_EMERGENCY_NUMBERS_MUST_BE_EXACT
        // A region without emergency numbers has an empty pattern, which matches nothing.
        return PhoneNumberUtil.matchNationalNumber(normalizedNumber, metadata.emergency, allowPrefixMatchForRegion)
    }

    /**
     * Returns whether the valid short number [number] is carrier-specific; nothing is implied
     * about its validity. Carrier-specific numbers may connect to a different end-point, or not
     * connect at all, depending on the user's carrier. Check [isValidShortNumber] or
     * [isValidShortNumberForRegion] first if validity matters.
     */
    public fun isCarrierSpecific(number: PhoneNumber): Boolean {
        val regionCodes = getRegionCodesForCountryCode(number.countryCode)
        val regionCode = getRegionCodeForShortNumberFromRegionList(number, regionCodes)
        val nationalNumber = getNationalSignificantNumber(number)
        val phoneMetadata = getShortNumberMetadataForRegion(regionCode)
        return phoneMetadata != null && matchesPossibleNumberAndNationalNumber(nationalNumber, phoneMetadata.carrierSpecific)
    }

    /**
     * Returns whether the valid short number [number] is carrier-specific when dialed from
     * [regionDialingFrom]; nothing is implied about its validity. Carrier-specific numbers may
     * connect to a different end-point, or not connect at all, depending on the user's carrier.
     * Check [isValidShortNumber] or [isValidShortNumberForRegion] first if validity matters.
     * Returns false if the number does not belong to the region.
     */
    public fun isCarrierSpecificForRegion(number: PhoneNumber, regionDialingFrom: String?): Boolean {
        if (!regionDialingFromMatchesNumber(number, regionDialingFrom)) return false
        val nationalNumber = getNationalSignificantNumber(number)
        val phoneMetadata = getShortNumberMetadataForRegion(regionDialingFrom)
        return phoneMetadata != null && matchesPossibleNumberAndNationalNumber(nationalNumber, phoneMetadata.carrierSpecific)
    }

    /**
     * Returns whether the valid short number [number] is an SMS service when dialed from
     * [regionDialingFrom]; nothing is implied about its validity. An SMS service is a number
     * whose primary or only intended use is to receive or send text messages, including MMS,
     * which falls back to SMS when the other party cannot receive it. Check [isValidShortNumber]
     * or [isValidShortNumberForRegion] first if validity matters. Returns false if the number
     * does not belong to the region.
     */
    public fun isSmsServiceForRegion(number: PhoneNumber, regionDialingFrom: String?): Boolean {
        if (!regionDialingFromMatchesNumber(number, regionDialingFrom)) return false
        val phoneMetadata = getShortNumberMetadataForRegion(regionDialingFrom)
        return phoneMetadata != null &&
            matchesPossibleNumberAndNationalNumber(getNationalSignificantNumber(number), phoneMetadata.smsServices)
    }

    private fun getNationalSignificantNumber(number: PhoneNumber): String = nationalSignificantNumberOf(number)

    private fun matchesPossibleNumberAndNationalNumber(number: String, numberDesc: PhoneNumberDesc): Boolean {
        if (numberDesc.possibleLengths.isNotEmpty() && number.length !in numberDesc.possibleLengths) return false
        return PhoneNumberUtil.matchNationalNumber(number, numberDesc, false)
    }
}

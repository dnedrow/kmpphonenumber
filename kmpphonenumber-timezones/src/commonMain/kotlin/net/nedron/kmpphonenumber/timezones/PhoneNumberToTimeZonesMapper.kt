/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.nedron.kmpphonenumber.timezones

import net.nedron.kmpphonenumber.InternalPhoneNumberApi
import net.nedron.kmpphonenumber.PhoneNumber
import net.nedron.kmpphonenumber.PhoneNumberType
import net.nedron.kmpphonenumber.PhoneNumberUtil
import net.nedron.kmpphonenumber.prefixmapper.PhonePrefixMap
import net.nedron.kmpphonenumber.timezones.generated.timeZoneMapData

/** The time zones a phone number may belong to. */
public sealed interface TimeZones {
    /** The number may belong to any of [ids], which are IANA time zone identifiers such as `Europe/Zurich`. */
    public data class Known(val ids: List<String>) : TimeZones

    /** Nothing is known: the number is invalid, or there is no time zone data for it. */
    public data object Unknown : TimeZones

    /** The time zone identifiers, or an empty list if they are unknown. */
    public fun idsOrEmpty(): List<String> = (this as? Known)?.ids ?: emptyList()
}

/**
 * Reports the time zones a phone number may belong to, using only data bundled with the library.
 */
@OptIn(InternalPhoneNumberApi::class)
public class PhoneNumberToTimeZonesMapper internal constructor(
    private val phoneUtil: PhoneNumberUtil,
    encodedMap: () -> String,
) {
    private val prefixTimeZonesMap: PhonePrefixMap by lazy { PhonePrefixMap.decode(encodedMap()) }

    /**
     * Returns the time zones of the most specific area known for [number].
     *
     * The number is assumed to be valid and geographical. Use [getTimeZonesForNumber] to have that
     * checked.
     */
    public fun getTimeZonesForGeographicalNumber(number: PhoneNumber): TimeZones {
        val key = (number.countryCode.toString() + phoneUtil.getNationalSignificantNumber(number)).toLong()
        return toTimeZones(prefixTimeZonesMap.lookup(key))
    }

    /**
     * Returns the time zones [number] may belong to: those of its area if it is geographical,
     * otherwise all those of its country calling code. Returns [TimeZones.Unknown] if the number
     * is invalid.
     */
    public fun getTimeZonesForNumber(number: PhoneNumber): TimeZones {
        val numberType = phoneUtil.getNumberType(number)
        return when {
            numberType == PhoneNumberType.UNKNOWN -> TimeZones.Unknown
            !phoneUtil.isNumberGeographical(numberType, number.countryCode) ->
                toTimeZones(prefixTimeZonesMap.lookup(number.countryCode.toLong()))
            else -> getTimeZonesForGeographicalNumber(number)
        }
    }

    private fun toTimeZones(encoded: String?): TimeZones {
        val ids = encoded?.split('&')?.filter(String::isNotEmpty).orEmpty()
        return if (ids.isEmpty()) TimeZones.Unknown else TimeZones.Known(ids)
    }

    public companion object {
        /** Shared instance backed by the bundled time zone data. */
        public val default: PhoneNumberToTimeZonesMapper by lazy {
            PhoneNumberToTimeZonesMapper(PhoneNumberUtil.default, ::timeZoneMapData)
        }
    }
}

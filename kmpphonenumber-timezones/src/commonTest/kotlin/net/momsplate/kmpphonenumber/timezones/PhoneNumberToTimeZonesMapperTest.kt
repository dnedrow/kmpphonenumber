/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.timezones

import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.timezones.testing.generated.testTimeZoneMapData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream's time zone mapper tests, run against upstream's time zone test data. */
class PhoneNumberToTimeZonesMapperTest {
    private val mapper = PhoneNumberToTimeZonesMapper(PhoneNumberUtil.default, ::testTimeZoneMapData)

    private fun known(vararg ids: String): TimeZones = TimeZones.Known(ids.toList())

    private val nanpaTimeZones = known(NEW_YORK_TZ, CHICAGO_TZ, WINNIPEG_TZ, LOS_ANGELES_TZ)

    @Test
    fun getTimeZonesForNumber() {
        // Test with invalid numbers even when their country code prefixes exist in the mapper.
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(US_INVALID_NUMBER))
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(KO_INVALID_NUMBER))
        // Test with valid prefixes.
        assertEquals(known(SYDNEY_TZ), mapper.getTimeZonesForNumber(AU_NUMBER))
        assertEquals(known(SEOUL_TZ), mapper.getTimeZonesForNumber(KO_NUMBER))
        assertEquals(known(WINNIPEG_TZ), mapper.getTimeZonesForNumber(CA_NUMBER))
        assertEquals(known(LOS_ANGELES_TZ), mapper.getTimeZonesForNumber(US_NUMBER1))
        assertEquals(known(NEW_YORK_TZ), mapper.getTimeZonesForNumber(US_NUMBER2))
        // Test with an invalid country code.
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(NUMBER_WITH_INVALID_COUNTRY_CODE))
        // Test with a non geographical phone number.
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun getTimeZonesForValidNumber() {
        // Test with invalid numbers whose country code prefixes exist in the mapper.
        assertEquals(nanpaTimeZones, mapper.getTimeZonesForGeographicalNumber(US_INVALID_NUMBER))
        assertEquals(known(SEOUL_TZ), mapper.getTimeZonesForGeographicalNumber(KO_INVALID_NUMBER))
        // Test with valid prefixes.
        assertEquals(known(SYDNEY_TZ), mapper.getTimeZonesForGeographicalNumber(AU_NUMBER))
        assertEquals(known(SEOUL_TZ), mapper.getTimeZonesForGeographicalNumber(KO_NUMBER))
        assertEquals(known(WINNIPEG_TZ), mapper.getTimeZonesForGeographicalNumber(CA_NUMBER))
        assertEquals(known(LOS_ANGELES_TZ), mapper.getTimeZonesForGeographicalNumber(US_NUMBER1))
        assertEquals(known(NEW_YORK_TZ), mapper.getTimeZonesForGeographicalNumber(US_NUMBER2))
        // Test with an invalid country code.
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForGeographicalNumber(NUMBER_WITH_INVALID_COUNTRY_CODE))
        // Test with a non geographical phone number.
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForGeographicalNumber(INTERNATIONAL_TOLL_FREE))
    }

    @Test
    fun getTimeZonesForValidNumberSearchingAtCountryCodeLevel() {
        // Test that the country level time zones are returned when the number passed in is valid
        // but not covered by any non-country level prefixes in the mapper.
        assertEquals(nanpaTimeZones, mapper.getTimeZonesForNumber(US_NUMBER3))
    }

    @Test
    fun unknownResultHasNoIds() {
        assertEquals(emptyList(), TimeZones.Unknown.idsOrEmpty())
        assertEquals(listOf(SEOUL_TZ), known(SEOUL_TZ).idsOrEmpty())
    }

    private companion object {
        const val CHICAGO_TZ = "America/Chicago"
        const val LOS_ANGELES_TZ = "America/Los_Angeles"
        const val NEW_YORK_TZ = "America/New_York"
        const val WINNIPEG_TZ = "America/Winnipeg"
        const val SEOUL_TZ = "Asia/Seoul"
        const val SYDNEY_TZ = "Australia/Sydney"

        val AU_NUMBER = PhoneNumber(61, 236618300)
        val CA_NUMBER = PhoneNumber(1, 6048406565)
        val KO_NUMBER = PhoneNumber(82, 22123456)
        val KO_INVALID_NUMBER = PhoneNumber(82, 1234)
        val US_NUMBER1 = PhoneNumber(1, 6509600000)
        val US_NUMBER2 = PhoneNumber(1, 2128120000)
        val US_NUMBER3 = PhoneNumber(1, 6174240000)
        val US_INVALID_NUMBER = PhoneNumber(1, 123456789)
        val NUMBER_WITH_INVALID_COUNTRY_CODE = PhoneNumber(999, 2423651234)
        val INTERNATIONAL_TOLL_FREE = PhoneNumber(800, 12345678)
    }
}

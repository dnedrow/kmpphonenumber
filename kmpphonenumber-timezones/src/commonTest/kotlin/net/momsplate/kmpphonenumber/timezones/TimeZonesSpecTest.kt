package net.momsplate.kmpphonenumber.timezones

import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The scenarios of the phone-number-time-zone-mapping specification, against the bundled data. */
class TimeZonesSpecTest {
    private val mapper = PhoneNumberToTimeZonesMapper.default
    private val util = PhoneNumberUtil.default

    @Test
    fun numberInASingleTimeZone() {
        assertEquals(TimeZones.Known(listOf("Europe/Zurich")), mapper.getTimeZonesForNumber(PhoneNumber(41, 446681800)))
        assertEquals(TimeZones.Known(listOf("America/Los_Angeles")), mapper.getTimeZonesForNumber(PhoneNumber(1, 6502530000)))
    }

    @Test
    fun areaSpanningSeveralTimeZones() {
        // Area code 208 covers Idaho, which lies in both the Mountain and Pacific time zones.
        val zones = assertIs<TimeZones.Known>(mapper.getTimeZonesForNumber(util.parse("+1 208 555 0123")))
        assertTrue(zones.ids.size > 1, "Expected several time zones but was ${zones.ids}")
    }

    @Test
    fun tollFreeNumber() {
        val zones = assertIs<TimeZones.Known>(mapper.getTimeZonesForNumber(PhoneNumber(1, 8002530000)))
        assertTrue("America/New_York" in zones.ids && "America/Los_Angeles" in zones.ids, "${zones.ids}")
        assertEquals(mapper.getTimeZonesForNumber(PhoneNumber(1, 8882530000)), zones)
    }

    @Test
    fun invalidNumber() = assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(PhoneNumber(41, 123)))

    @Test
    fun noDataForTheCallingCode() {
        // An international toll-free number is valid, but its calling code has no time zones.
        val number = PhoneNumber(800, 12345678)
        assertTrue(util.isValidNumber(number))
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForNumber(number))
        assertEquals(TimeZones.Unknown, mapper.getTimeZonesForGeographicalNumber(PhoneNumber(999, 12345678)))
    }
}

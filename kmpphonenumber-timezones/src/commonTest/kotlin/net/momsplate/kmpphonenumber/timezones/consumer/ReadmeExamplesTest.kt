package net.momsplate.kmpphonenumber.timezones.consumer

import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.timezones.PhoneNumberToTimeZonesMapper
import net.momsplate.kmpphonenumber.timezones.TimeZones
import kotlin.test.Test
import kotlin.test.assertEquals

/** The time zone example in README.md, kept compiling and true. Update both together. */
class ReadmeExamplesTest {
    @Test
    fun timeZones() {
        val number = PhoneNumberUtil.default.parse("044 668 18 00", "CH")
        val timeZoneMapper = PhoneNumberToTimeZonesMapper.default
        val printed = when (val zones = timeZoneMapper.getTimeZonesForNumber(number)) {
            is TimeZones.Known -> zones.ids.toString()
            TimeZones.Unknown -> "unknown"
        }
        assertEquals("[Europe/Zurich]", printed)
    }
}

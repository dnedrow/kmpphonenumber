package net.momsplate.kmpphonenumber.carrier.consumer

import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.carrier.PhoneNumberToCarrierMapper
import kotlin.test.Test
import kotlin.test.assertEquals

/** The carrier example in README.md, kept compiling and true. Update both together. */
class ReadmeExamplesTest {
    @Test
    fun carrier() {
        val carrierMapper = PhoneNumberToCarrierMapper.default
        val mobile = PhoneNumber(countryCode = 41, nationalNumber = 798765432)
        assertEquals("Swisscom", carrierMapper.getNameForNumber(mobile, LanguageTag.ENGLISH))
        assertEquals("", carrierMapper.getSafeDisplayName(mobile, LanguageTag.ENGLISH))
    }
}

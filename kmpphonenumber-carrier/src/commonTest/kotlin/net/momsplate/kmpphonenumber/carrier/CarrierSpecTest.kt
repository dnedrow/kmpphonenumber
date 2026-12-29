package net.momsplate.kmpphonenumber.carrier

import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The scenarios of the phone-number-carrier-mapping specification, against the bundled data. */
class CarrierSpecTest {
    private val mapper = PhoneNumberToCarrierMapper.default
    private val util = PhoneNumberUtil.default
    private val english = LanguageTag.ENGLISH

    private val swissMobile = PhoneNumber(41, 798765432)

    @Test
    fun swissMobileNumber() = assertEquals("Swisscom", mapper.getNameForNumber(swissMobile, english))

    @Test
    fun noMappingKnown() {
        // A valid United States number: the bundled data has no carriers for the United States.
        val number = PhoneNumber(1, 6502530000)
        assertEquals(PhoneNumberType.FIXED_LINE_OR_MOBILE, util.getNumberType(number))
        assertEquals("", mapper.getNameForNumber(number, english))
    }

    @Test
    fun fixedLineNumber() {
        val fixedLine = PhoneNumber(41, 446681800)
        assertEquals(PhoneNumberType.FIXED_LINE, util.getNumberType(fixedLine))
        assertEquals("", mapper.getNameForNumber(fixedLine, english))
    }

    @Test
    fun invalidNumber() = assertEquals("", mapper.getNameForNumber(PhoneNumber(41, 79), english))

    @Test
    fun regionWithNumberPortability() {
        assertTrue(util.isMobileNumberPortableRegion("CH"))
        assertEquals("", mapper.getSafeDisplayName(swissMobile, english))
    }

    @Test
    fun regionWithoutNumberPortability() {
        val angolan = PhoneNumber(244, 923123456)
        assertFalse(util.isMobileNumberPortableRegion("AO"))
        val name = mapper.getNameForNumber(angolan, english)
        assertTrue(name.isNotEmpty())
        assertEquals(name, mapper.getSafeDisplayName(angolan, english))
    }
}

package net.momsplate.kmpphonenumber.geocoder

import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The scenarios of the phone-number-geocoding specification, against the bundled data. */
class GeocoderSpecTest {
    private val geocoder = PhoneNumberOfflineGeocoder.default
    private val util = PhoneNumberUtil.default

    private val swissNumber = PhoneNumber(41, 446681800)
    private val mountainView = PhoneNumber(1, 6502530000)
    private fun tag(value: String) = LanguageTag.parse(value)

    @Test
    fun englishDescription() = assertEquals("Zurich", geocoder.getDescriptionForNumber(swissNumber, tag("en")))

    @Test
    fun germanDescription() = assertEquals("Z\u00FCrich", geocoder.getDescriptionForNumber(swissNumber, tag("de")))

    @Test
    fun italianDescription() = assertEquals("Zurigo", geocoder.getDescriptionForNumber(swissNumber, tag("it")))

    @Test
    fun countryNameFallback() {
        // Denmark has valid geographical numbers but no place data in any language.
        val number = PhoneNumber(45, 32123456)
        assertTrue(util.isNumberGeographical(number))
        assertEquals("Denmark", geocoder.getDescriptionForNumber(number, tag("en")))
        assertEquals("Dänemark", geocoder.getDescriptionForNumber(number, tag("de")))
    }

    @Test
    fun nonGeographicalNumber() {
        val tollFree = util.parse("+41 800 123 456")
        assertEquals("Switzerland", geocoder.getDescriptionForNumber(tollFree, tag("en")))
        assertEquals("Schweiz", geocoder.getDescriptionForNumber(tollFree, tag("de")))
    }

    @Test
    fun invalidNumber() = assertEquals("", geocoder.getDescriptionForNumber(PhoneNumber(41, 123), tag("en")))

    @Test
    fun ambiguousCountry() {
        // A North American toll-free number is valid in several regions and has no place data.
        assertEquals("", geocoder.getDescriptionForNumber(PhoneNumber(1, 8002431234), tag("en")))
    }

    @Test
    fun numberFromTheUsersRegion() {
        val description = geocoder.getDescriptionForNumber(mountainView, tag("en"), "US")
        assertEquals("Mountain View, CA", description)
    }

    @Test
    fun numberFromAnotherRegion() {
        assertEquals("United States", geocoder.getDescriptionForNumber(mountainView, tag("en"), "GB"))
        assertEquals("Vereinigte Staaten", geocoder.getDescriptionForNumber(mountainView, tag("de"), "GB"))
    }

    @Test
    fun languageWithRegion() {
        val taipei = util.parse("+886 2 2345 6789")
        val traditional = geocoder.getDescriptionForNumber(taipei, tag("zh-TW"))
        assertEquals(traditional, geocoder.getDescriptionForNumber(taipei, tag("zh-Hant")))
        assertTrue(traditional.isNotEmpty() && traditional.none { it in 'A'..'z' }, "Expected a Chinese description but was '$traditional'")
    }

    @Test
    fun unknownLanguage() {
        assertEquals("Zurich", geocoder.getDescriptionForNumber(swissNumber, tag("xx")))
        assertEquals("Switzerland", geocoder.getDescriptionForNumber(util.parse("+41 800 123 456"), tag("xx")))
    }

    @Test
    fun cldrVersionIsReported() = assertTrue(PhoneNumberOfflineGeocoder.cldrVersion.matches(Regex("\\d+(\\.\\d+)*")))
}

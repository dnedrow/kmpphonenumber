package io.github.kmpphonenumber.geocoder

import io.github.kmpphonenumber.LanguageTag
import io.github.kmpphonenumber.PhoneNumberUtil
import kotlin.test.Test
import kotlin.test.assertEquals

/** The geocoder example in README.md, kept compiling and true. Update both together. */
class ReadmeExamplesTest {
    @Test
    fun whereANumberIsFrom() {
        val number = PhoneNumberUtil.default.parse("044 668 18 00", "CH")
        val geocoder = PhoneNumberOfflineGeocoder.default
        assertEquals("Zurich", geocoder.getDescriptionForNumber(number, LanguageTag.parse("en")))
        assertEquals("Z\u00FCrich", geocoder.getDescriptionForNumber(number, LanguageTag.parse("de")))
        assertEquals("Zurigo", geocoder.getDescriptionForNumber(number, LanguageTag.parse("it")))
    }
}

/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.geocoder

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.geocoder.testing.generated.GeneratedTestGeocodingData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream's geocoder tests, run against upstream's geocoding test data. */
@OptIn(InternalPhoneNumberApi::class)
class PhoneNumberOfflineGeocoderTest {
    private val geocoder = PhoneNumberOfflineGeocoder(PhoneNumberUtil.default, GeneratedTestGeocodingData)

    private val english = LanguageTag.parse("en")
    private val americanEnglish = LanguageTag.parse("en-US")
    private val german = LanguageTag.parse("de")
    private val korean = LanguageTag.parse("ko")

    @Test
    fun getDescriptionForNumberWithNoDataFile() {
        // No data file for Chinese: the country name is returned, and English is not consulted.
        assertEquals("\u7F8E\u56FD", geocoder.getDescriptionForNumber(US_NUMBER1, LanguageTag.parse("zh-CN")))
        assertEquals("Bahamas", geocoder.getDescriptionForNumber(BS_NUMBER1, americanEnglish))
        assertEquals("Australia", geocoder.getDescriptionForNumber(AU_NUMBER, americanEnglish))
        assertEquals("", geocoder.getDescriptionForNumber(NUMBER_WITH_INVALID_COUNTRY_CODE, americanEnglish))
        assertEquals("", geocoder.getDescriptionForNumber(INTERNATIONAL_TOLL_FREE, americanEnglish))
    }

    @Test
    fun getDescriptionForNumberWithMissingPrefix() {
        assertEquals("United States", geocoder.getDescriptionForNumber(US_NUMBER4, americanEnglish))
    }

    @Test
    fun getDescriptionForNumberBelongingToMultipleCountriesIsEmpty() {
        assertEquals("", geocoder.getDescriptionForNumber(NANPA_TOLL_FREE, americanEnglish))
    }

    @Test
    fun getDescriptionForNumberInAmericanEnglish() {
        assertEquals("CA", geocoder.getDescriptionForNumber(US_NUMBER1, americanEnglish))
        assertEquals("Mountain View, CA", geocoder.getDescriptionForNumber(US_NUMBER2, americanEnglish))
        assertEquals("New York, NY", geocoder.getDescriptionForNumber(US_NUMBER3, americanEnglish))
    }

    @Test
    fun getDescriptionForKoreanNumber() {
        assertEquals("Seoul", geocoder.getDescriptionForNumber(KO_NUMBER1, english))
        assertEquals("Incheon", geocoder.getDescriptionForNumber(KO_NUMBER2, english))
        assertEquals("Jeju", geocoder.getDescriptionForNumber(KO_NUMBER3, english))
        assertEquals("\uC11C\uC6B8", geocoder.getDescriptionForNumber(KO_NUMBER1, korean))
        assertEquals("\uC778\uCC9C", geocoder.getDescriptionForNumber(KO_NUMBER2, korean))
    }

    @Test
    fun getDescriptionForArgentinianMobileNumber() {
        assertEquals("La Plata", geocoder.getDescriptionForNumber(AR_MOBILE_NUMBER, english))
    }

    @Test
    fun getDescriptionForFallBack() {
        // No fallback, as the location name for the given phone number is available in the requested language.
        assertEquals("Kalifornien", geocoder.getDescriptionForNumber(US_NUMBER1, german))
        // German falls back to English.
        assertEquals("New York, NY", geocoder.getDescriptionForNumber(US_NUMBER3, german))
        // Italian falls back to English.
        assertEquals("CA", geocoder.getDescriptionForNumber(US_NUMBER1, LanguageTag.parse("it")))
        // Korean does not fall back to English.
        assertEquals("\uB300\uD55C\uBBFC\uAD6D", geocoder.getDescriptionForNumber(KO_NUMBER3, korean))
    }

    @Test
    fun getDescriptionForNumberWithUserRegion() {
        val spanish = LanguageTag.parse("es-ES")
        // User in Italy, American number. We should just show United States, in Spanish, and not more detailed information.
        assertEquals("Estados Unidos", geocoder.getDescriptionForNumber(US_NUMBER1, spanish, "IT"))
        // Unknown region - should just show United States.
        assertEquals("Estados Unidos", geocoder.getDescriptionForNumber(US_NUMBER1, spanish, "ZZ"))
        // User in the States, language German, should show detailed data.
        assertEquals("Kalifornien", geocoder.getDescriptionForNumber(US_NUMBER1, german, "US"))
        // User in the States, language French, no data for French, so we fall back to English detailed data.
        assertEquals("CA", geocoder.getDescriptionForNumber(US_NUMBER1, LanguageTag.parse("fr"), "US"))
        // Invalid number - return an empty string.
        assertEquals("", geocoder.getDescriptionForNumber(US_INVALID_NUMBER, english, "US"))
    }

    @Test
    fun getDescriptionForInvalidNumber() {
        assertEquals("", geocoder.getDescriptionForNumber(KO_INVALID_NUMBER, english))
        assertEquals("", geocoder.getDescriptionForNumber(US_INVALID_NUMBER, english))
    }

    @Test
    fun getDescriptionForNonGeographicalNumberWithGeocodingPrefix() {
        // We have a geocoding prefix, but we shouldn't use it since this is not geographical.
        assertEquals("South Korea", geocoder.getDescriptionForNumber(KO_MOBILE, english))
    }

    private companion object {
        val KO_NUMBER1 = PhoneNumber(82, 22123456)
        val KO_NUMBER2 = PhoneNumber(82, 322123456)
        val KO_NUMBER3 = PhoneNumber(82, 6421234567)
        val KO_INVALID_NUMBER = PhoneNumber(82, 1234)
        val KO_MOBILE = PhoneNumber(82, 101234567)
        val US_NUMBER1 = PhoneNumber(1, 6502530000)
        val US_NUMBER2 = PhoneNumber(1, 6509600000)
        val US_NUMBER3 = PhoneNumber(1, 2128120000)
        val US_NUMBER4 = PhoneNumber(1, 6174240000)
        val US_INVALID_NUMBER = PhoneNumber(1, 123456789)
        val NANPA_TOLL_FREE = PhoneNumber(1, 8002431234)
        val BS_NUMBER1 = PhoneNumber(1, 2423651234)
        val AU_NUMBER = PhoneNumber(61, 236618300)
        val AR_MOBILE_NUMBER = PhoneNumber(54, 92214000000)
        val NUMBER_WITH_INVALID_COUNTRY_CODE = PhoneNumber(999, 2423651234)
        val INTERNATIONAL_TOLL_FREE = PhoneNumber(800, 12345678)
    }
}

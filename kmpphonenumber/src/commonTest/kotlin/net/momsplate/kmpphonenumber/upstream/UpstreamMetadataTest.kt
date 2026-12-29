/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.upstream

import net.momsplate.kmpphonenumber.PhoneNumberType
import net.momsplate.kmpphonenumber.TestNumbers.BS_NUMBER
import net.momsplate.kmpphonenumber.TestNumbers.GB_MOBILE
import net.momsplate.kmpphonenumber.TestNumbers.INTERNATIONAL_TOLL_FREE
import net.momsplate.kmpphonenumber.TestNumbers.UNIVERSAL_PREMIUM_RATE
import net.momsplate.kmpphonenumber.TestNumbers.US_NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream's `PhoneNumberUtilTest`: supported regions and calling codes, metadata loading and region lookups.
 *
 * Note that these tests use the test metadata, not the normal metadata file, so should not be used
 * for regression test purposes - these tests are illustrative only and test functionality.
 */
class UpstreamMetadataTest {
    private val phoneUtil = UpstreamTestSupport.phoneUtil

    @Test
    fun getSupportedRegions() {
        assertTrue(phoneUtil.supportedRegions.size > 0)
    }

    @Test
    fun getSupportedGlobalNetworkCallingCodes() {
        val globalNetworkCallingCodes =
            phoneUtil.supportedGlobalNetworkCallingCodes
        assertTrue(globalNetworkCallingCodes.size > 0)
        for (callingCode in globalNetworkCallingCodes) {
            assertTrue(callingCode > 0)
            assertEquals(RegionCode.UN001, phoneUtil.getRegionCodeForCountryCode(callingCode))
        }
    }

    @Test
    fun getSupportedCallingCodes() {
        val callingCodes = phoneUtil.supportedCallingCodes
        assertTrue(callingCodes.size > 0)
        for (callingCode in callingCodes) {
            assertTrue(callingCode > 0)
            // Upstream compares with RegionCode.ZZ; the port returns null for an unknown calling code.
            assertNotNull(phoneUtil.getRegionCodeForCountryCode(callingCode))
        }
        // There should be more than just the global network calling codes in this set.
        assertTrue(callingCodes.size > phoneUtil.supportedGlobalNetworkCallingCodes.size)
        // But they should be included. Testing one of them.
        assertTrue(callingCodes.contains(979))
    }

    @Test
    fun getInstanceLoadBadMetadata() {
        assertNull(phoneUtil.getMetadataForRegion("No Such Region"))
        assertNull(phoneUtil.getMetadataForNonGeographicalRegion(-1))
    }

    @Test
    fun getSupportedTypesForRegion() {
        assertTrue(phoneUtil.getSupportedTypesForRegion(RegionCode.BR)
            .contains(PhoneNumberType.FIXED_LINE))
        // Our test data has no mobile numbers for Brazil.
        assertFalse(phoneUtil.getSupportedTypesForRegion(RegionCode.BR)
            .contains(PhoneNumberType.MOBILE))
        // UNKNOWN should never be returned.
        assertFalse(phoneUtil.getSupportedTypesForRegion(RegionCode.BR)
            .contains(PhoneNumberType.UNKNOWN))
        // In the US, many numbers are classified as FIXED_LINE_OR_MOBILE; but we don't want to expose
        // this as a supported type, instead we say FIXED_LINE and MOBILE are both present.
        assertTrue(phoneUtil.getSupportedTypesForRegion(RegionCode.US)
            .contains(PhoneNumberType.FIXED_LINE))
        assertTrue(phoneUtil.getSupportedTypesForRegion(RegionCode.US)
            .contains(PhoneNumberType.MOBILE))
        assertFalse(phoneUtil.getSupportedTypesForRegion(RegionCode.US)
            .contains(PhoneNumberType.FIXED_LINE_OR_MOBILE))

        // Test the invalid region code.
        assertEquals(0, phoneUtil.getSupportedTypesForRegion(RegionCode.ZZ).size)
    }

    @Test
    fun getSupportedTypesForNonGeoEntity() {
        // No data exists for 999 at all, no types should be returned.
        assertEquals(0, phoneUtil.getSupportedTypesForNonGeoEntity(999).size)

        val typesFor979 = phoneUtil.getSupportedTypesForNonGeoEntity(979)
        assertTrue(typesFor979.contains(PhoneNumberType.PREMIUM_RATE))
        assertFalse(typesFor979.contains(PhoneNumberType.MOBILE))
        assertFalse(typesFor979.contains(PhoneNumberType.UNKNOWN))
    }

    @Test
    fun getInstanceLoadUSMetadata() {
        val metadata = assertNotNull(phoneUtil.getMetadataForRegion(RegionCode.US))
        assertEquals("US", metadata.id)
        assertEquals(1, metadata.countryCode)
        assertEquals("011", metadata.internationalPrefix)
        assertTrue(metadata.hasNationalPrefix)
        assertEquals(2, metadata.numberFormats.size)
        assertEquals("(\\d{3})(\\d{3})(\\d{4})",
                     metadata.numberFormats[1].pattern)
        assertEquals("\$1 \$2 \$3", metadata.numberFormats[1].format)
        assertEquals("[13-689]\\d{9}|2[0-35-9]\\d{8}",
                     metadata.generalDesc.nationalNumberPattern)
        assertEquals("[13-689]\\d{9}|2[0-35-9]\\d{8}",
                     metadata.fixedLine.nationalNumberPattern)
        assertEquals(1, metadata.generalDesc.possibleLengths.size)
        assertEquals(10, metadata.generalDesc.possibleLengths[0])
        // Possible lengths are the same as the general description, so aren't stored separately in the
        // toll free element as well.
        assertEquals(0, metadata.tollFree.possibleLengths.size)
        assertEquals("900\\d{7}", metadata.premiumRate.nationalNumberPattern)
        // No shared-cost data is available, so its national number data should not be set.
        assertFalse(metadata.sharedCost.hasNationalNumberPattern)
    }

    @Test
    fun getInstanceLoadDEMetadata() {
        val metadata = assertNotNull(phoneUtil.getMetadataForRegion(RegionCode.DE))
        assertEquals("DE", metadata.id)
        assertEquals(49, metadata.countryCode)
        assertEquals("00", metadata.internationalPrefix)
        assertEquals("0", metadata.nationalPrefix)
        assertEquals(6, metadata.numberFormats.size)
        assertEquals(1, metadata.numberFormats[5].leadingDigitsPatterns.size)
        assertEquals("900", metadata.numberFormats[5].leadingDigitsPatterns[0])
        assertEquals("(\\d{3})(\\d{3,4})(\\d{4})",
                     metadata.numberFormats[5].pattern)
        assertEquals("\$1 \$2 \$3", metadata.numberFormats[5].format)
        assertEquals(2, metadata.generalDesc.possibleLengthsLocalOnly.size)
        assertEquals(8, metadata.generalDesc.possibleLengths.size)
        // Nothing is present for fixed-line, since it is the same as the general desc, so for
        // efficiency reasons we don't store an extra value.
        assertEquals(0, metadata.fixedLine.possibleLengths.size)
        assertEquals(2, metadata.mobile.possibleLengths.size)
        assertEquals("(?:[24-6]\\d{2}|3[03-9]\\d|[789](?:0[2-9]|[1-9]\\d))\\d{1,8}",
                     metadata.fixedLine.nationalNumberPattern)
        assertEquals("30123456", metadata.fixedLine.exampleNumber)
        assertEquals(10, metadata.tollFree.possibleLengths[0])
        assertEquals("900([135]\\d{6}|9\\d{7})", metadata.premiumRate.nationalNumberPattern)
    }

    @Test
    fun getInstanceLoadARMetadata() {
        val metadata = assertNotNull(phoneUtil.getMetadataForRegion(RegionCode.AR))
        assertEquals("AR", metadata.id)
        assertEquals(54, metadata.countryCode)
        assertEquals("00", metadata.internationalPrefix)
        assertEquals("0", metadata.nationalPrefix)
        assertEquals("0(?:(11|343|3715)15)?", metadata.nationalPrefixForParsing)
        assertEquals("9\$1", metadata.nationalPrefixTransformRule)
        assertEquals("\$2 15 \$3-\$4", metadata.numberFormats[2].format)
        assertEquals("(\\d)(\\d{4})(\\d{2})(\\d{4})",
                     metadata.numberFormats[3].pattern)
        assertEquals("(\\d)(\\d{4})(\\d{2})(\\d{4})",
                     metadata.intlNumberFormats[3].pattern)
        assertEquals("\$1 \$2 \$3 \$4", metadata.intlNumberFormats[3].format)
    }

    @Test
    fun getInstanceLoadInternationalTollFreeMetadata() {
        val metadata = assertNotNull(phoneUtil.getMetadataForNonGeographicalRegion(800))
        assertEquals("001", metadata.id)
        assertEquals(800, metadata.countryCode)
        assertEquals("\$1 \$2", metadata.numberFormats[0].format)
        assertEquals("(\\d{4})(\\d{4})", metadata.numberFormats[0].pattern)
        assertEquals(0, metadata.generalDesc.possibleLengthsLocalOnly.size)
        assertEquals(1, metadata.generalDesc.possibleLengths.size)
        assertEquals("12345678", metadata.tollFree.exampleNumber)
    }

    @Test
    fun getRegionCodeForCountryCode() {
        assertEquals(RegionCode.US, phoneUtil.getRegionCodeForCountryCode(1))
        assertEquals(RegionCode.GB, phoneUtil.getRegionCodeForCountryCode(44))
        assertEquals(RegionCode.DE, phoneUtil.getRegionCodeForCountryCode(49))
        assertEquals(RegionCode.UN001, phoneUtil.getRegionCodeForCountryCode(800))
        assertEquals(RegionCode.UN001, phoneUtil.getRegionCodeForCountryCode(979))
    }

    @Test
    fun getRegionCodeForNumber() {
        assertEquals(RegionCode.BS, phoneUtil.getRegionCodeForNumber(BS_NUMBER))
        assertEquals(RegionCode.US, phoneUtil.getRegionCodeForNumber(US_NUMBER))
        assertEquals(RegionCode.GB, phoneUtil.getRegionCodeForNumber(GB_MOBILE))
        assertEquals(RegionCode.UN001, phoneUtil.getRegionCodeForNumber(INTERNATIONAL_TOLL_FREE))
        assertEquals(RegionCode.UN001, phoneUtil.getRegionCodeForNumber(UNIVERSAL_PREMIUM_RATE))
    }

    @Test
    fun getRegionCodesForCountryCode() {
        val regionCodesForNANPA = phoneUtil.getRegionCodesForCountryCode(1)
        assertTrue(regionCodesForNANPA.contains(RegionCode.US))
        assertTrue(regionCodesForNANPA.contains(RegionCode.BS))
        assertTrue(phoneUtil.getRegionCodesForCountryCode(44).contains(RegionCode.GB))
        assertTrue(phoneUtil.getRegionCodesForCountryCode(49).contains(RegionCode.DE))
        assertTrue(phoneUtil.getRegionCodesForCountryCode(800).contains(RegionCode.UN001))
        // Test with invalid country calling code.
        assertTrue(phoneUtil.getRegionCodesForCountryCode(-1).isEmpty())
    }

    @Test
    fun getCountryCodeForRegion() {
        assertEquals(1, phoneUtil.getCountryCodeForRegion(RegionCode.US))
        assertEquals(64, phoneUtil.getCountryCodeForRegion(RegionCode.NZ))
        assertNull(phoneUtil.getCountryCodeForRegion(null))
        assertNull(phoneUtil.getCountryCodeForRegion(RegionCode.ZZ))
        assertNull(phoneUtil.getCountryCodeForRegion(RegionCode.UN001))
        // CS is already deprecated so the library doesn't support it.
        assertNull(phoneUtil.getCountryCodeForRegion("CS"))
    }

    @Test
    fun getNationalDiallingPrefixForRegion() {
        assertEquals("1", phoneUtil.getNddPrefixForRegion(RegionCode.US, false))
        // Test non-main country to see it gets the national dialling prefix for the main country with
        // that country calling code.
        assertEquals("1", phoneUtil.getNddPrefixForRegion(RegionCode.BS, false))
        assertEquals("0", phoneUtil.getNddPrefixForRegion(RegionCode.NZ, false))
        // Test case with non digit in the national prefix.
        assertEquals("0~0", phoneUtil.getNddPrefixForRegion(RegionCode.AO, false))
        assertEquals("00", phoneUtil.getNddPrefixForRegion(RegionCode.AO, true))
        // Test cases with invalid regions.
        assertEquals(null, phoneUtil.getNddPrefixForRegion(null, false))
        assertEquals(null, phoneUtil.getNddPrefixForRegion(RegionCode.ZZ, false))
        assertEquals(null, phoneUtil.getNddPrefixForRegion(RegionCode.UN001, false))
        // CS is already deprecated so the library doesn't support it.
        assertEquals(null, phoneUtil.getNddPrefixForRegion("CS", false))
    }

    @Test
    fun isNANPACountry() {
        assertTrue(phoneUtil.isNANPACountry(RegionCode.US))
        assertTrue(phoneUtil.isNANPACountry(RegionCode.BS))
        assertFalse(phoneUtil.isNANPACountry(RegionCode.DE))
        assertFalse(phoneUtil.isNANPACountry(RegionCode.ZZ))
        assertFalse(phoneUtil.isNANPACountry(RegionCode.UN001))
        assertFalse(phoneUtil.isNANPACountry(null))
    }

    @Test
    fun isMobileNumberPortableRegion() {
        assertTrue(phoneUtil.isMobileNumberPortableRegion(RegionCode.US))
        assertTrue(phoneUtil.isMobileNumberPortableRegion(RegionCode.GB))
        assertFalse(phoneUtil.isMobileNumberPortableRegion(RegionCode.AE))
        assertFalse(phoneUtil.isMobileNumberPortableRegion(RegionCode.BS))
    }

    @Test
    fun getMetadataForRegionForNonGeoEntity_shouldBeNull() {
        assertNull(phoneUtil.getMetadataForRegion(RegionCode.UN001))
    }

    @Test
    fun getMetadataForRegionForUnknownRegion_shouldBeNull() {
        assertNull(phoneUtil.getMetadataForRegion(RegionCode.ZZ))
    }

    @Test
    fun getMetadataForNonGeographicalRegionForGeoRegion_shouldBeNull() {
        assertNull(phoneUtil.getMetadataForNonGeographicalRegion(/* countryCallingCode = */ 1))
    }

    // The port reports missing metadata with an IllegalStateException, which is the superclass
    // of upstream's MissingMetadataException.
    @Test
    fun getMetadataForRegionForMissingMetadata() {
        assertFailsWith<IllegalStateException> {
            UpstreamTestSupport.phoneNumberUtilWithMissingMetadata.getMetadataForRegion(RegionCode.US)
        }
    }

    @Test
    fun getMetadataForNonGeographicalRegionForMissingMetadata() {
        assertFailsWith<IllegalStateException> {
            UpstreamTestSupport.phoneNumberUtilWithMissingMetadata.getMetadataForNonGeographicalRegion(800)
        }
    }
}

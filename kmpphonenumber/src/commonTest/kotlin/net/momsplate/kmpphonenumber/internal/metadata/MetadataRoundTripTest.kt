package net.momsplate.kmpphonenumber.internal.metadata

import net.momsplate.kmpphonenumber.internal.metadata.generated.GeneratedMetadata
import net.momsplate.kmpphonenumber.testing.generated.xmlRoundTripFixtures
import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MetadataRoundTripTest {

    /** Values read straight from upstream's XML must survive generation, encoding and decoding. */
    @Test
    fun decodedMetadataReproducesTheXmlValuesForSampledRegions() {
        val source = MetadataSource.default
        var checked = 0
        for (line in xmlRoundTripFixtures()) {
            val (scope, region, key, expected) = line.split('\t')
            val metadata = assertNotNull(
                if (scope == "short") source.shortNumberForRegion(region) else source.forRegion(region),
                "$scope metadata for $region",
            )
            assertEquals(expected, valueOf(metadata, key), "$scope $region $key")
            checked++
        }
        assertTrue(checked > 300, "Expected a full fixture set but only checked $checked values")
    }

    @Test
    fun everyListedRegionDecodes() {
        val source = MetadataSource.default
        assertTrue(source.supportedRegions.size > 200)
        for (region in source.supportedRegions) assertEquals(region, source.forRegion(region)?.id)
        for (code in source.nonGeographicalCountryCodes) assertEquals(code, source.forNonGeographicalRegion(code)?.countryCode)
        for (region in source.shortNumberRegions) assertEquals(region, source.shortNumberForRegion(region)?.id)
        for (code in source.alternateFormatsCountryCodes) {
            assertTrue(assertNotNull(source.alternateFormatsForCountry(code)).numberFormats.isNotEmpty())
        }
        assertNull(source.forRegion("ZZ"))
        assertNull(source.forRegion(null))
        assertNull(source.forNonGeographicalRegion(1))
    }

    @Test
    fun countryCodeMapListsTheMainRegionFirst() {
        val map = MetadataSource.default.countryCodeToRegionCodes
        assertEquals("US", map.getValue(1).first())
        assertTrue("CA" in map.getValue(1))
        assertEquals(listOf("001"), map.getValue(800))
        assertEquals(GeneratedMetadata.regionCodes.toSet(), map.values.flatten().toSet() - "001")
    }

    @Test
    fun testMetadataLoads() {
        val us = assertNotNull(testMetadataSource.forRegion("US"))
        assertEquals(1, us.countryCode)
        assertEquals("011", us.internationalPrefix)
        assertEquals("[13-689]\\d{9}|2[0-35-9]\\d{8}", us.generalDesc.nationalNumberPattern)
        assertEquals(2, us.numberFormats.size)
        assertEquals("(\\d{3})(\\d{3})(\\d{4})", us.numberFormats[1].pattern)
        assertEquals("\$1 \$2 \$3", us.numberFormats[1].format)
        assertEquals("900\\d{7}", us.premiumRate.nationalNumberPattern)
        assertNotNull(testMetadataSource.forNonGeographicalRegion(800))
        assertNotNull(testMetadataSource.shortNumberForRegion("FR"))
    }

    private fun valueOf(metadata: PhoneMetadata, key: String): String {
        val parts = key.split('.')
        return when {
            key == "countryCode" -> metadata.countryCode.toString()
            key == "internationalPrefix" -> metadata.internationalPrefix
            key == "nationalPrefix" -> metadata.nationalPrefix
            key == "preferredExtnPrefix" -> metadata.preferredExtnPrefix
            parts[0] == "format" -> {
                val format = metadata.numberFormats[parts[1].toInt()]
                when (parts[2]) {
                    "pattern" -> format.pattern
                    "format" -> format.format
                    else -> format.leadingDigitsPatterns[parts[3].toInt()]
                }
            }
            else -> {
                val desc = descs(metadata)[parts[0].toInt()]
                if (parts[1] == "pattern") desc.nationalNumberPattern else desc.exampleNumber
            }
        }
    }

    private fun descs(metadata: PhoneMetadata): List<PhoneNumberDesc> = listOf(
        metadata.generalDesc, metadata.fixedLine, metadata.mobile, metadata.tollFree, metadata.premiumRate,
        metadata.sharedCost, metadata.personalNumber, metadata.voip, metadata.pager, metadata.uan, metadata.emergency,
        metadata.voicemail, metadata.shortCode, metadata.standardRate, metadata.carrierSpecific, metadata.smsServices,
        metadata.noInternationalDialing,
    )
}

package net.momsplate.kmpphonenumber.internal.metadata

import net.momsplate.kmpphonenumber.internal.metadata.generated.GeneratedMetadata

/**
 * Provides decoded metadata on demand.
 *
 * Each region is decoded the first time it is requested and then kept. Decoding is guarded by
 * [lazy], so a source is safe to share between threads.
 */
internal class MetadataSource(private val raw: RawMetadata) {
    private val regions: Map<String, Lazy<PhoneMetadata>> =
        raw.regionCodes.associateWith { code -> lazy { MetadataDecoder.decode(checkNotNull(raw.region(code))) } }

    private val nonGeographical: Map<Int, Lazy<PhoneMetadata>> =
        raw.nonGeographicalCountryCodes.associateWith { code -> lazy { MetadataDecoder.decode(checkNotNull(raw.nonGeographical(code))) } }

    private val shortNumbers: Map<String, Lazy<PhoneMetadata>> =
        raw.shortNumberRegionCodes.associateWith { code -> lazy { MetadataDecoder.decode(checkNotNull(raw.shortNumber(code))) } }

    private val alternateFormats: Map<Int, Lazy<PhoneMetadata>> =
        raw.alternateFormatsCountryCodes.associateWith { code -> lazy { MetadataDecoder.decode(checkNotNull(raw.alternateFormats(code))) } }

    /** Country calling code to its region codes, main region first. Non-geographical codes map to `001`. */
    val countryCodeToRegionCodes: Map<Int, List<String>> by lazy {
        MetadataDecoder.decodeCountryCodeToRegionCodes(raw.countryCodeToRegionCodes)
    }

    /** Geographic regions with phone number metadata. */
    val supportedRegions: Set<String> get() = regions.keys

    /** Country calling codes of non-geographical entities with phone number metadata. */
    val nonGeographicalCountryCodes: Set<Int> get() = nonGeographical.keys

    /** Regions with short number metadata. */
    val shortNumberRegions: Set<String> get() = shortNumbers.keys

    /** Country calling codes with alternate formats. */
    val alternateFormatsCountryCodes: Set<Int> get() = alternateFormats.keys

    fun forRegion(regionCode: String?): PhoneMetadata? = regions[regionCode]?.value

    fun forNonGeographicalRegion(countryCode: Int): PhoneMetadata? = nonGeographical[countryCode]?.value

    fun shortNumberForRegion(regionCode: String?): PhoneMetadata? = shortNumbers[regionCode]?.value

    fun alternateFormatsForCountry(countryCode: Int): PhoneMetadata? = alternateFormats[countryCode]?.value

    companion object {
        /** The metadata bundled with the library. */
        val default: MetadataSource by lazy { MetadataSource(GeneratedMetadata) }
    }
}

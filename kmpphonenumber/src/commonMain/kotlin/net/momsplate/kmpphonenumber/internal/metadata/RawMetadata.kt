package net.momsplate.kmpphonenumber.internal.metadata

/** Encoded metadata for phone number regions, as produced by the build-time generator. */
internal interface RawRegionMetadata {
    /** Geographic region codes with metadata. */
    val regionCodes: List<String>

    /** Country calling codes of non-geographical entities with metadata. */
    val nonGeographicalCountryCodes: List<Int>

    /** Country calling code to region codes, encoded as `1=US,CA;44=GB,GG`, main region first. */
    val countryCodeToRegionCodes: String

    fun region(regionCode: String): String?

    fun nonGeographical(countryCode: Int): String?
}

/** All encoded metadata the core module bundles. */
internal interface RawMetadata : RawRegionMetadata {
    val shortNumberRegionCodes: List<String>

    val alternateFormatsCountryCodes: List<Int>

    fun shortNumber(regionCode: String): String?

    fun alternateFormats(countryCode: Int): String?
}

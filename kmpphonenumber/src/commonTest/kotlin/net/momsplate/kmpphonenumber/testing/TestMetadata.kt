package net.momsplate.kmpphonenumber.testing

import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.RawMetadata
import net.momsplate.kmpphonenumber.internal.metadata.RawRegionMetadata
import net.momsplate.kmpphonenumber.internal.metadata.generated.GeneratedMetadata
import net.momsplate.kmpphonenumber.testing.generated.GeneratedTestMetadata

/**
 * Upstream's test metadata for phone numbers, combined with the real short number metadata and
 * alternate formats, which is the combination upstream's own unit tests run against.
 */
internal object TestRawMetadata : RawMetadata, RawRegionMetadata by GeneratedTestMetadata {
    override val shortNumberRegionCodes: List<String> get() = GeneratedMetadata.shortNumberRegionCodes
    override val alternateFormatsCountryCodes: List<Int> get() = GeneratedMetadata.alternateFormatsCountryCodes
    override fun shortNumber(regionCode: String): String? = GeneratedMetadata.shortNumber(regionCode)
    override fun alternateFormats(countryCode: Int): String? = GeneratedMetadata.alternateFormats(countryCode)
}

/** Metadata source backed by upstream's test metadata. */
internal val testMetadataSource: MetadataSource by lazy { MetadataSource(TestRawMetadata) }

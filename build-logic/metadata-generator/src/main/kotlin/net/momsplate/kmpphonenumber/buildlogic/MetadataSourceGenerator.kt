package net.momsplate.kmpphonenumber.buildlogic

import java.io.File

/**
 * Emits one Kotlin file per region holding its encoded metadata, plus an index object that
 * resolves a region code or country calling code to the matching accessor. Each accessor is a
 * function, so a region's data is only materialized when that region is first used.
 */
class MetadataSourceGenerator(private val outputDir: File, private val packageName: String) {

    /** Accessor names per region metadata set, for use when emitting the index object. */
    class RegionSet(val byRegion: Map<String, String>, val byCountryCode: Map<Int, String>)

    /**
     * Writes one file per entry. Geographic entries are keyed by region code; entries with the
     * non-geographical region id or no id (alternate formats) are keyed by country calling code.
     */
    fun writeRegions(prefix: String, metadata: List<GenMetadata>): RegionSet {
        val byRegion = sortedMapOf<String, String>()
        val byCountryCode = sortedMapOf<Int, String>()
        for (entry in metadata) {
            val geographic = entry.id.isNotEmpty() && entry.id != NON_GEO_REGION
            val name = if (geographic) "${prefix}_${entry.id}" else "${prefix}_${entry.countryCode}"
            if (geographic) byRegion[entry.id] = name else byCountryCode[entry.countryCode] = name
            KotlinSource.write(outputDir, packageName, "$name.kt", KotlinSource.stringFunction(name, MetadataEncoder.encode(entry)))
        }
        return RegionSet(byRegion, byCountryCode)
    }

    fun regionLookup(functionName: String, accessors: Map<String, String>): String = buildString {
        append("    override fun $functionName(regionCode: String): String? = when (regionCode) {\n")
        for ((region, accessor) in accessors) append("        ${KotlinSource.literal(region)} -> $accessor()\n")
        append("        else -> null\n    }\n")
    }

    fun countryCodeLookup(functionName: String, accessors: Map<Int, String>): String = buildString {
        append("    override fun $functionName(countryCode: Int): String? = when (countryCode) {\n")
        for ((countryCode, accessor) in accessors) append("        $countryCode -> $accessor()\n")
        append("        else -> null\n    }\n")
    }

    fun stringList(propertyName: String, values: Collection<String>): String =
        "    override val $propertyName: List<String> by lazy { ${splitExpression(values)} }\n"

    fun intList(propertyName: String, values: Collection<Int>): String =
        "    override val $propertyName: List<Int> by lazy { ${splitExpression(values.map(Int::toString))}.map(String::toInt) }\n"

    fun countryCodeMap(metadata: List<GenMetadata>): String {
        val encoded = XmlMetadataBuilder.countryCodeToRegionCodes(metadata).entries
            .joinToString(";") { (countryCode, regions) -> "$countryCode=${regions.joinToString(",")}" }
        return "    override val countryCodeToRegionCodes: String get() = ${KotlinSource.literal(encoded)}\n"
    }

    private fun splitExpression(values: Collection<String>): String =
        if (values.isEmpty()) "emptyList<String>()" else "${KotlinSource.literal(values.joinToString(","))}.split(',')"

    companion object {
        const val NON_GEO_REGION = "001"
    }
}

package net.momsplate.kmpphonenumber.testing

import net.momsplate.kmpphonenumber.PhoneNumberFormat
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.generated.GeneratedMetadata

/**
 * A workload for the platform concurrency tests: it touches every region's metadata and compiled
 * patterns, so that running it from several threads against one fresh [PhoneNumberUtil] races
 * every lazy initialization in the library.
 */
internal object ConcurrencyWorkload {
    /** A util whose metadata has not been decoded yet. */
    fun freshUtil(): PhoneNumberUtil = PhoneNumberUtil(MetadataSource(GeneratedMetadata))

    /** Runs the workload starting at a region offset that differs per thread, and returns its results in a fixed order. */
    fun run(util: PhoneNumberUtil, offset: Int): List<String> {
        val regions = util.supportedRegions.sorted()
        val results = arrayOfNulls<String>(regions.size)
        for (step in regions.indices) {
            val index = (step + offset) % regions.size
            val region = regions[index]
            val example = util.getExampleNumber(region) ?: continue
            val international = util.format(example, PhoneNumberFormat.INTERNATIONAL)
            val national = util.format(example, PhoneNumberFormat.NATIONAL)
            val parsed = util.parse(national, region)
            results[index] = listOf(
                international, national, parsed, util.isValidNumber(parsed), util.getNumberType(parsed),
                util.formatOutOfCountryCallingNumber(parsed, "US"), util.isNumberMatch(international, national),
                util.findNumbers("Call $international now", region).map { it.rawString }.toList(),
            ).joinToString("|")
        }
        return results.map { it ?: "" }
    }
}

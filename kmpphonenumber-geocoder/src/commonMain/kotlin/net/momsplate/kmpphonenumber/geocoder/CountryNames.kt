package net.momsplate.kmpphonenumber.geocoder

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.geocoder.generated.GeneratedCountryNames
import net.momsplate.kmpphonenumber.prefixmapper.PrefixDescriptions

/** Localized country names from the bundled CLDR data. */
@OptIn(InternalPhoneNumberApi::class)
internal object CountryNames {
    private val tables: Map<String, Lazy<Map<String, String>>> =
        GeneratedCountryNames.languages.associateWith { language ->
            lazy { decode(checkNotNull(GeneratedCountryNames.names(language))) }
        }

    /**
     * Returns the name of [regionCode] in [language], falling back to English and then to the
     * region code itself.
     */
    fun nameOf(regionCode: String, language: LanguageTag): String {
        val dataLanguage = PrefixDescriptions.findBestMatchingLanguage(
            tables.keys, PrefixDescriptions.dataLanguageOf(language.language), language.script, language.region,
        )
        val localized = dataLanguage?.let { tables.getValue(it).value[regionCode] }
        return localized ?: tables["en"]?.value?.get(regionCode) ?: regionCode
    }

    private fun decode(encoded: String): Map<String, String> = encoded.split('\n').associate { record ->
        val separator = record.indexOf('=')
        record.substring(0, separator) to record.substring(separator + 1)
    }
}

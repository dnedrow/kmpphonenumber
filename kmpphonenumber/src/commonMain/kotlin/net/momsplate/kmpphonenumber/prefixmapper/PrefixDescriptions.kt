/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.momsplate.kmpphonenumber.prefixmapper

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber

/**
 * Looks up localized descriptions of phone number prefixes, such as place or carrier names.
 *
 * Each prefix map is decoded the first time it is needed. Decoding is guarded by [lazy], so an
 * instance is safe to share between threads.
 */
@InternalPhoneNumberApi
public class PrefixDescriptions(private val raw: RawPrefixData) {

    private val languagesByKey: Map<Int, Set<String>> by lazy {
        val result = HashMap<Int, Set<String>>()
        if (raw.index.isNotEmpty()) {
            for (entry in raw.index.split(';')) {
                val separator = entry.indexOf('=')
                result[entry.substring(0, separator).toInt()] = entry.substring(separator + 1).split(',').toSet()
            }
        }
        result
    }

    private val maps: Map<Int, Map<String, Lazy<PhonePrefixMap>>> by lazy {
        languagesByKey.mapValues { (key, languages) ->
            languages.associateWith { language -> lazy { PhonePrefixMap.decode(checkNotNull(raw.data(key, language))) } }
        }
    }

    /**
     * Returns the description for [number] in [language], or an empty string if there is none.
     *
     * When no description exists in the requested language, the English one is used, except for
     * Chinese, Japanese and Korean, where a Latin-script name would not be useful.
     *
     * @param nationalSignificantNumber the national significant number of [number]
     */
    public fun descriptionFor(number: PhoneNumber, nationalSignificantNumber: String, language: LanguageTag): String {
        val dataLanguage = dataLanguageOf(language.language)
        // North American data is split by area code to keep each map small.
        val key = if (number.countryCode != 1) number.countryCode else 1000 + (number.nationalNumber / 10_000_000).toInt()
        val lookupNumber = (number.countryCode.toString() + nationalSignificantNumber).toLong()

        var description = mapFor(key, dataLanguage, language.script, language.region)?.lookup(lookupNumber)
        if (description.isNullOrEmpty() && mayFallBackToEnglish(dataLanguage)) {
            description = mapFor(key, "en", "", "")?.lookup(lookupNumber)
        }
        return description ?: ""
    }

    private fun mapFor(key: Int, language: String, script: String, region: String): PhonePrefixMap? {
        val available = languagesByKey[key] ?: return null
        val best = findBestMatchingLanguage(available, language, script, region) ?: return null
        return maps.getValue(key).getValue(best).value
    }

    private fun mayFallBackToEnglish(language: String): Boolean = language != "zh" && language != "ja" && language != "ko"

    public companion object {
        private val LOCALE_NORMALIZATION = mapOf("zh_TW" to "zh_Hant", "zh_HK" to "zh_Hant", "zh_MO" to "zh_Hant")

        /** Language codes under which upstream names its data, where they differ from the current ISO 639 code. */
        private val DATA_LANGUAGE_ALIASES = mapOf("he" to "iw", "in" to "id", "ji" to "yi")

        /** Returns the code upstream's data uses for [language]. */
        public fun dataLanguageOf(language: String): String = DATA_LANGUAGE_ALIASES[language] ?: language

        /**
         * Picks the entry of [available] that best matches the requested language, script and
         * region, or null if none does. Entries are named like `zh`, `zh_Hant` or `pt_BR`.
         */
        public fun findBestMatchingLanguage(available: Set<String>, language: String, script: String, region: String): String? {
            if (language.isEmpty()) return null
            val fullLocale = buildString {
                append(language)
                if (script.isNotEmpty()) append('_').append(script)
                if (region.isNotEmpty()) append('_').append(region)
            }
            LOCALE_NORMALIZATION[fullLocale]?.let { if (it in available) return it }
            if (fullLocale in available) return fullLocale
            if (script.isEmpty() != region.isEmpty()) {
                if (language in available) return language
            } else if (script.isNotEmpty() && region.isNotEmpty()) {
                val withScript = "${language}_$script"
                if (withScript in available) return withScript
                val withRegion = "${language}_$region"
                if (withRegion in available) return withRegion
                if (language in available) return language
            }
            return null
        }
    }
}

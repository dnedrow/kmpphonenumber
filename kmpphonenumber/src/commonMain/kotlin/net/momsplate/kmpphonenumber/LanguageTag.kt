package net.momsplate.kmpphonenumber

/**
 * Identifies the language in which localized text, such as a place or carrier name, is wanted.
 *
 * This is the library's platform-independent stand-in for a locale. Only the three parts that
 * select bundled data are kept: a language, and optionally a script and a region.
 *
 * @property language Lowercase ISO 639 language code, for example `en` or `zh`.
 * @property script Title-case ISO 15924 script code, for example `Hant`, or empty.
 * @property region Uppercase ISO 3166-1 region code or UN M.49 area code, for example `TW`, or empty.
 */
public class LanguageTag private constructor(
    public val language: String,
    public val script: String,
    public val region: String,
) {
    override fun equals(other: Any?): Boolean =
        other is LanguageTag && language == other.language && script == other.script && region == other.region

    override fun hashCode(): Int = (language.hashCode() * 31 + script.hashCode()) * 31 + region.hashCode()

    /** The tag in BCP 47 form, for example `zh-Hant-TW`. */
    override fun toString(): String = buildString {
        append(language)
        if (script.isNotEmpty()) append('-').append(script)
        if (region.isNotEmpty()) append('-').append(region)
    }

    public companion object {
        public val ENGLISH: LanguageTag = LanguageTag("en", "", "")

        /**
         * Creates a tag from its parts, normalizing their letter case.
         *
         * @throws IllegalArgumentException if a part is not well formed
         */
        public fun of(language: String, script: String = "", region: String = ""): LanguageTag {
            require(language.length in 2..8 && language.all(::isAsciiLetter)) { "Malformed language '$language'" }
            require(script.isEmpty() || (script.length == 4 && script.all(::isAsciiLetter))) { "Malformed script '$script'" }
            require(
                region.isEmpty() ||
                    (region.length == 2 && region.all(::isAsciiLetter)) ||
                    (region.length == 3 && region.all { it in '0'..'9' }),
            ) { "Malformed region '$region'" }
            return LanguageTag(
                language.lowercase(),
                if (script.isEmpty()) "" else script.substring(0, 1).uppercase() + script.substring(1).lowercase(),
                region.uppercase(),
            )
        }

        /**
         * Parses a BCP 47 language tag such as `de`, `pt-BR` or `zh-Hant-TW`. Underscores are
         * accepted in place of hyphens. Subtags after the region, such as variants and extensions,
         * are ignored.
         *
         * @throws IllegalArgumentException if the tag is not well formed
         */
        public fun parse(tag: String): LanguageTag =
            parseOrNull(tag) ?: throw IllegalArgumentException("Malformed language tag '$tag'")

        /** As [parse], but returns null instead of throwing when the tag is not well formed. */
        public fun parseOrNull(tag: String): LanguageTag? {
            val subtags = tag.split('-', '_')
            val language = subtags[0]
            if (language.length !in 2..8 || !language.all(::isAsciiLetter)) return null
            if (subtags.any { it.isEmpty() || it.length > 8 || !it.all(::isAsciiLetterOrDigit) }) return null
            var index = 1
            var script = ""
            var region = ""
            if (index < subtags.size && subtags[index].length == 4 && subtags[index].all(::isAsciiLetter)) {
                script = subtags[index++]
            }
            if (index < subtags.size) {
                val candidate = subtags[index]
                val isRegion = (candidate.length == 2 && candidate.all(::isAsciiLetter)) ||
                    (candidate.length == 3 && candidate.all { it in '0'..'9' })
                if (isRegion) region = candidate
            }
            return of(language, script, region)
        }

        private fun isAsciiLetter(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z'

        private fun isAsciiLetterOrDigit(c: Char): Boolean = isAsciiLetter(c) || c in '0'..'9'
    }
}

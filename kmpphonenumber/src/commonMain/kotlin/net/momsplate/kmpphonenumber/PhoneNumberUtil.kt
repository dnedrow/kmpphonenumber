/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.PhoneNumberBuilder
import net.momsplate.kmpphonenumber.internal.PhoneNumberMatcher
import net.momsplate.kmpphonenumber.internal.UnicodeDigits
import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import net.momsplate.kmpphonenumber.internal.nationalSignificantNumberOf
import net.momsplate.kmpphonenumber.internal.metadata.generated.UPSTREAM_VERSION
import net.momsplate.kmpphonenumber.internal.regex.Pattern

/**
 * Parses, formats, validates and compares international phone numbers.
 *
 * Use the shared [default] instance. Instances hold no mutable state and are safe to call from
 * several threads at once.
 */
public class PhoneNumberUtil internal constructor(internal val metadataSource: MetadataSource) {

    public companion object {
        /** Shared instance backed by the bundled metadata. */
        public val default: PhoneNumberUtil by lazy { PhoneNumberUtil(MetadataSource.default) }

        /** The libphonenumber release the bundled metadata was generated from. */
        public val metadataVersion: String = UPSTREAM_VERSION

        /** Region code used for non-geographical entities such as the universal freephone code +800. */
        public const val REGION_CODE_FOR_NON_GEO_ENTITY: String = "001"

        /** Stands in for upstream's `REGEX_FLAGS`: pass it as `ignoreCase` when compiling a pattern. */
        internal const val REGEX_FLAGS_IGNORE_CASE: Boolean = true

        internal const val MIN_LENGTH_FOR_NSN: Int = 2

        // The ITU says the maximum length should be 15, but longer numbers exist in Germany.
        internal const val MAX_LENGTH_FOR_NSN: Int = 17

        internal const val MAX_LENGTH_COUNTRY_CODE: Int = 3

        // Longer input is rejected so that malicious text cannot overload the regex engine.
        internal const val MAX_INPUT_STRING_LENGTH: Int = 250

        internal const val UNKNOWN_REGION: String = "ZZ"

        private const val NANPA_COUNTRY_CODE = 1

        // Calling codes that use a mobile token before the area code.
        private val MOBILE_TOKEN_MAPPINGS: Map<Int, String> = mapOf(54 to "9")

        // Calling codes with geographically assigned mobile numbers that are not based on area
        // codes. In China mobile numbers start with a carrier indicator, which is not an area code.
        private val GEO_MOBILE_COUNTRIES_WITHOUT_MOBILE_AREA_CODES: Set<Int> = setOf(86)

        // Calling codes of regions that have area codes but no national prefix (Mexico).
        private val COUNTRIES_WITHOUT_NATIONAL_PREFIX_WITH_AREA_CODES: Set<Int> = setOf(52)

        // Calling codes with geographically assigned mobile numbers: Mexico, Argentina, Brazil,
        // Indonesia (some prefixes only) and China.
        private val GEO_MOBILE_COUNTRIES: Set<Int> = setOf(52, 54, 55, 62) + GEO_MOBILE_COUNTRIES_WITHOUT_MOBILE_AREA_CODES

        internal const val PLUS_SIGN: Char = '+'
        private const val STAR_SIGN = '*'

        private const val RFC3966_EXTN_PREFIX = ";ext="
        private const val RFC3966_PREFIX = "tel:"
        private const val RFC3966_PHONE_CONTEXT = ";phone-context="
        private const val RFC3966_ISDN_SUBADDRESS = ";isub="

        private val ASCII_DIGIT_MAPPINGS: Map<Char, Char> = ('0'..'9').associateWith { it }

        /** Characters that must survive when a number is reduced to what can be dialed. */
        internal val DIALABLE_CHAR_MAPPINGS: Map<Char, Char> =
            ASCII_DIGIT_MAPPINGS + mapOf(PLUS_SIGN to PLUS_SIGN, '*' to '*', '#' to '#')

        /** Keypad letters to digits. Only upper-case letters are stored. */
        internal val ALPHA_MAPPINGS: Map<Char, Char> = buildMap {
            listOf("ABC" to '2', "DEF" to '3', "GHI" to '4', "JKL" to '5', "MNO" to '6', "PQRS" to '7', "TUV" to '8', "WXYZ" to '9')
                .forEach { (letters, digit) -> letters.forEach { put(it, digit) } }
        }

        internal val ALPHA_PHONE_MAPPINGS: Map<Char, Char> = ALPHA_MAPPINGS + ASCII_DIGIT_MAPPINGS

        // Symbols retained when formatting alpha numbers: digits, ASCII letters and grouping
        // symbols such as "-" and " ".
        private val ALL_PLUS_NUMBER_GROUPING_SYMBOLS: Map<Char, Char> = buildMap {
            for (c in ALPHA_MAPPINGS.keys) {
                put(c.lowercaseChar(), c)
                put(c, c)
            }
            putAll(ASCII_DIGIT_MAPPINGS)
            for (dash in "-\uFF0D\u2010\u2011\u2012\u2013\u2014\u2015\u2212") put(dash, '-')
            put('/', '/')
            put('\uFF0F', '/')
            put(' ', ' ')
            put('\u3000', ' ')
            put('\u2060', ' ')
            put('.', '.')
            put('\uFF0E', '.')
        }

        // A region with a single international prefix has it written as ASCII digits, possibly
        // with a tilde (wait for tone). Several prefixes are written as a regular expression,
        // which always contains some other character.
        internal val SINGLE_INTERNATIONAL_PREFIX: Pattern = Pattern.compile("[\\d]+(?:[~\u2053\u223C\uFF5E][\\d]+)?")

        /**
         * Character class contents for punctuation accepted in phone numbers: dashes, white
         * space, full stops, slashes, brackets, parentheses and tildes, with full-width variants,
         * plus the letter 'x' used as a carrier-code placeholder. Starts with `-`, so it must come
         * first in a character class.
         */
        internal const val VALID_PUNCTUATION: String = "-x\u2010-\u2015\u2212\u30FC\uFF0D-\uFF0F " +
            "\u00A0\u00AD\u200B\u2060\u3000()\uFF08\uFF09\uFF3B\uFF3D.\\[\\]/~\u2053\u223C\uFF5E"

        /** Character class contents matching a decimal digit of any script (upstream's `\p{Nd}`). */
        internal val DIGITS_CLASS: String = UnicodeDigits.regexClass

        /** Matches one decimal digit of any script (upstream's `\p{Nd}`). */
        internal val DIGITS: String = "[$DIGITS_CLASS]"

        /** Character class contents for the ASCII letters accepted in phone numbers. */
        internal const val VALID_ALPHA: String = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

        internal const val PLUS_CHARS: String = "+\uFF0B"
        internal val PLUS_CHARS_PATTERN: Pattern = Pattern.compile("[$PLUS_CHARS]+")
        internal val SEPARATOR_PATTERN: Pattern = Pattern.compile("[$VALID_PUNCTUATION]+")

        // Characters that typically start a second phone number, as in "(530) 583-6985 x302/x2303".
        private const val SECOND_NUMBER_START = "[\\\\/] *x"
        internal val SECOND_NUMBER_START_PATTERN: Pattern = Pattern.compile(SECOND_NUMBER_START)

        /**
         * Upstream's `$`, which java.util.regex also lets match before a final line terminator.
         * Spelled out as a lookahead because engines disagree on what `$` means.
         */
        private const val END_OF_INPUT = "(?=(?:\\r\\n|[\\n\\r\u0085\u2028\u2029])?(?![\\s\\S]))"

        /**
         * Pattern source for viable phone numbers, without extension. Corresponds to
         *
         * ```
         * [digits]{minLengthNsn}|
         * plus_sign*(([punctuation]|[star])*[digits]){3,}([punctuation]|[star]|[digits]|[alpha])*
         * ```
         *
         * The first alternative allows two-digit short numbers written without punctuation. Upstream
         * makes `plus_sign*` possessive; nothing after it can match a plus sign, so the plain
         * quantifier accepts exactly the same input.
         */
        internal val VALID_PHONE_NUMBER: String =
            "$DIGITS{$MIN_LENGTH_FOR_NSN}|" +
                "[$PLUS_CHARS]*(?:[$VALID_PUNCTUATION$STAR_SIGN]*$DIGITS){3,}[$VALID_PUNCTUATION$STAR_SIGN$VALID_ALPHA$DIGITS_CLASS]*"

        private const val DEFAULT_EXTN_PREFIX = " ext. "

        private val EXTN_PATTERNS_FOR_PARSING: String = createExtnPattern(true)
        internal val EXTN_PATTERNS_FOR_MATCHING: String = createExtnPattern(false)

        // RFC 3966 global-number-digits for the phone-context parameter. Upstream writes
        // \+(D|S?)*D(D|S?)* with D a digit and S a visual separator, which is the same language.
        private val RFC3966_PHONE_DIGITS = "[$DIGITS_CLASS\\-.()]*"
        internal val RFC3966_GLOBAL_NUMBER_DIGITS_PATTERN: Pattern =
            Pattern.compile("\\$PLUS_SIGN$RFC3966_PHONE_DIGITS$DIGITS$RFC3966_PHONE_DIGITS")

        // RFC 3966 domainname for the phone-context parameter.
        private val ALPHANUM = VALID_ALPHA + DIGITS_CLASS
        private val RFC3966_DOMAINLABEL = "[$ALPHANUM]+(?:-+[$ALPHANUM]+)*"
        private val RFC3966_TOPLABEL = "[$VALID_ALPHA][$ALPHANUM]*(?:-+[$ALPHANUM]+)*"
        internal val RFC3966_DOMAINNAME_PATTERN: Pattern =
            Pattern.compile("(?:$RFC3966_DOMAINLABEL\\.)*$RFC3966_TOPLABEL\\.?")

        private fun extnDigits(maxLength: Int): String = "($DIGITS{1,$maxLength})"

        /**
         * Builds the pattern source for every supported way of writing an extension. Each
         * alternative captures the extension digits in a group of its own. It is meant to be
         * matched ignoring case. With [forParsing], auto-dialing forms such as `,,` and `;` are
         * accepted as well.
         */
        internal fun createExtnPattern(forParsing: Boolean): String {
            // The ITU allows 40 digits, but the more ambiguous the label, the fewer are accepted
            // here, to avoid reading two adjacent numbers as number plus extension.
            val extLimitAfterExplicitLabel = 20
            val extLimitAfterLikelyLabel = 15
            val extLimitAfterAmbiguousChar = 9
            val extLimitWhenNotSure = 6

            val possibleSeparatorsBetweenNumberAndExtLabel = "[ \u00A0\\t,]*"
            // Optional full stop or colon, followed by zero or more spaces, tabs, commas or dashes.
            val possibleCharsAfterExtLabel = "[:.\uFF0E]?[ \u00A0\\t,\\-]*"
            val optionalExtnSuffix = "#?"

            // The accented o is accepted both precomposed and as o plus combining acute accent.
            val explicitExtLabels =
                "(?:e?xt(?:ensi(?:o\u0301?|\u00F3))?n?|\uFF45?\uFF58\uFF54\uFF4E?|\u0434\u043E\u0431|anexo)"
            // One-character symbols and less common or more ambiguous labels.
            val ambiguousExtLabels = "(?:[x\uFF58#\uFF03~\uFF5E]|int|\uFF49\uFF4E\uFF54)"
            val ambiguousSeparator = "[\\- ]+"

            val rfcExtn = RFC3966_EXTN_PREFIX + extnDigits(extLimitAfterExplicitLabel)
            val explicitExtn = possibleSeparatorsBetweenNumberAndExtLabel + explicitExtLabels +
                possibleCharsAfterExtLabel + extnDigits(extLimitAfterExplicitLabel) + optionalExtnSuffix
            val ambiguousExtn = possibleSeparatorsBetweenNumberAndExtLabel + ambiguousExtLabels +
                possibleCharsAfterExtLabel + extnDigits(extLimitAfterAmbiguousChar) + optionalExtnSuffix
            // American style, with a hash at the end, such as "- 503#".
            val americanStyleExtnWithSuffix = ambiguousSeparator + extnDigits(extLimitWhenNotSure) + "#"

            val extensionPattern = "$rfcExtn|$explicitExtn|$ambiguousExtn|$americanStyleExtnWithSuffix"
            if (!forParsing) return extensionPattern

            // As above but without the comma, which the label itself may contain.
            val possibleSeparatorsNumberExtLabelNoComma = "[ \u00A0\\t]*"
            // ",," auto-dials the extension once connected; ";" makes phones offer a button for it.
            val autoDialingAndExtLabelsFound = "(?:,{2}|;)"
            val autoDialingExtn = possibleSeparatorsNumberExtLabelNoComma + autoDialingAndExtLabelsFound +
                possibleCharsAfterExtLabel + extnDigits(extLimitAfterLikelyLabel) + optionalExtnSuffix
            val onlyCommasExtn = possibleSeparatorsNumberExtLabelNoComma + "(?:,)+" +
                possibleCharsAfterExtLabel + extnDigits(extLimitAfterAmbiguousChar) + optionalExtnSuffix
            return "$extensionPattern|$autoDialingExtn|$onlyCommasExtn"
        }

        // Extension at the end of the text.
        internal val EXTN_PATTERN: Pattern =
            Pattern.compile("(?:$EXTN_PATTERNS_FOR_PARSING)$END_OF_INPUT", REGEX_FLAGS_IGNORE_CASE)

        // A viable number, optionally followed by an extension.
        internal val VALID_PHONE_NUMBER_PATTERN: Pattern =
            Pattern.compile("$VALID_PHONE_NUMBER(?:$EXTN_PATTERNS_FOR_PARSING)?", REGEX_FLAGS_IGNORE_CASE)

        // Matches the first group reference actually used in a format, which is not always $1
        // (Argentina, for example).
        internal val FIRST_GROUP_PATTERN: Pattern = Pattern.compile("(\\$\\d)")

        private const val NP_STRING = "\$NP"
        private const val FG_STRING = "\$FG"
        private const val CC_STRING = "\$CC"

        // A national prefix formatting rule consisting of the first group only, allowing for
        // unbalanced parentheses.
        private val FIRST_GROUP_ONLY_PREFIX_PATTERN = Pattern.compile("\\(?\\$1\\)?")

        // Stands in for the international prefix of an unknown region; never matches a number.
        private val NON_MATCHING_IDD_PATTERN = Pattern.compile("NonMatch")

        /**
         * Returns the index at which the trailing run of characters that are neither letters,
         * numbers nor `#` starts, or -1 if [text] has no such run. Replaces upstream's
         * `UNWANTED_END_CHAR_PATTERN`, whose Unicode classes are not available on every regex
         * engine. The hash is kept because it may end an extension.
         */
        internal fun indexOfUnwantedEndChars(text: CharSequence): Int {
            var end = text.length
            while (end > 0) {
                val c = text[end - 1]
                if (c.isLowSurrogate() && end >= 2 && text[end - 2].isHighSurrogate()) {
                    if (isSupplementaryLetterOrNumber(text[end - 2])) break
                    end -= 2
                    continue
                }
                if (c == '#' || isLetterOrNumber(c)) break
                end--
            }
            return if (end == text.length) -1 else end
        }

        private fun isLetterOrNumber(c: Char): Boolean {
            if (c < '\u0080') return c in '0'..'9' || c in 'a'..'z' || c in 'A'..'Z'
            if (c.isLetter() || UnicodeDigits.isDigit(c)) return true
            val category = c.category
            return category == CharCategory.DECIMAL_DIGIT_NUMBER || category == CharCategory.LETTER_NUMBER ||
                category == CharCategory.OTHER_NUMBER
        }

        /**
         * Common Kotlin has no character data beyond the Basic Multilingual Plane, so this goes by
         * block: U+10000..U+1EFFF (historic and other scripts) and U+20000..U+3FFFF (ideographs)
         * count as letters or numbers, everything else (symbols, emoji, private use) does not.
         */
        private fun isSupplementaryLetterOrNumber(highSurrogate: Char): Boolean =
            highSurrogate in '\uD800'..'\uD83B' || highSurrogate in '\uD840'..'\uD8BF'

        /**
         * Splits [input] around runs of characters other than ASCII digits, as upstream's
         * `NON_DIGITS_PATTERN.split` does: a leading separator yields a leading empty string and
         * trailing empty strings are dropped.
         */
        internal fun splitOnNonDigits(input: String): List<String> {
            val parts = ArrayList<String>()
            var start = 0
            var index = 0
            var separatorFound = false
            while (index < input.length) {
                if (input[index] in '0'..'9') {
                    index++
                    continue
                }
                separatorFound = true
                parts.add(input.substring(start, index))
                while (index < input.length && input[index] !in '0'..'9') index++
                start = index
            }
            if (!separatorFound) return listOf(input)
            parts.add(input.substring(start))
            while (parts.isNotEmpty() && parts[parts.lastIndex].isEmpty()) parts.removeAt(parts.lastIndex)
            return parts
        }

        /**
         * Attempts to extract a possible number from [number]: strips everything before the first
         * character that could start a phone number (a digit or plus sign), trailing characters
         * that are neither letters nor numbers, and anything that looks like the start of a second
         * number. Returns an empty sequence if no character could start a phone number.
         */
        internal fun extractPossibleNumber(number: CharSequence): CharSequence {
            var start = 0
            while (start < number.length && number[start] !in PLUS_CHARS && !UnicodeDigits.isDigit(number[start])) start++
            if (start == number.length) return ""
            var result = number.subSequence(start, number.length)
            val unwantedEnd = indexOfUnwantedEndChars(result)
            if (unwantedEnd >= 0) result = result.subSequence(0, unwantedEnd)
            val secondNumber = SECOND_NUMBER_START_PATTERN.find(result.toString())
            if (secondNumber != null) result = result.subSequence(0, secondNumber.start)
            return result
        }

        /**
         * Checks whether [number] is a viable phone number: at least two digits long and made up
         * only of characters that can appear in one, optionally followed by an extension. This is a
         * loose check on the text alone.
         */
        internal fun isViablePhoneNumber(number: CharSequence): Boolean {
            if (number.length < MIN_LENGTH_FOR_NSN) return false
            return VALID_PHONE_NUMBER_PATTERN.matches(number.toString())
        }

        /**
         * Normalizes [number] in place. Punctuation is stripped. For numbers with three or more
         * letters, letters are converted to their keypad digits; otherwise they are dropped.
         * Digits of other scripts become ASCII digits.
         */
        internal fun normalize(number: StringBuilder): StringBuilder {
            val normalized = if (hasAtLeastThreeAlphaChars(number)) {
                normalizeHelper(number, ALPHA_PHONE_MAPPINGS, true)
            } else {
                normalizeDigitsOnly(number)
            }
            number.clear()
            number.append(normalized)
            return number
        }

        /**
         * Normalizes text representing a phone number to ASCII digits only, converting digits of
         * other scripts (full-width, Arabic-Indic and so on) and dropping everything else.
         */
        public fun normalizeDigitsOnly(number: CharSequence): String = normalizeDigits(number, false).toString()

        internal fun normalizeDigits(number: CharSequence, keepNonDigits: Boolean): StringBuilder {
            val normalizedDigits = StringBuilder(number.length)
            for (c in number) {
                val digit = UnicodeDigits.digitValue(c)
                if (digit != -1) {
                    normalizedDigits.append(digit)
                } else if (keepNonDigits) {
                    normalizedDigits.append(c)
                }
            }
            return normalizedDigits
        }

        /**
         * Normalizes text representing a phone number to the characters that can be dialed: ASCII
         * digits, `+`, `*` and `#`. Everything else is dropped.
         */
        public fun normalizeDialableCharsOnly(number: CharSequence): String =
            normalizeHelper(number, DIALABLE_CHAR_MAPPINGS, true)

        /**
         * Converts the letters in [number] to their keypad digits, for example `1-800-FLOWERS` to
         * `1-800-3569377`. Other characters, including punctuation, are kept as they are.
         */
        public fun convertAlphaCharactersInNumber(number: CharSequence): String =
            normalizeHelper(number, ALPHA_PHONE_MAPPINGS, false)

        /**
         * Returns the mobile token for [countryCallingCode], or null if it has none. A mobile
         * token is a number inserted before the area code when dialing a mobile number from
         * another country, such as the 9 in Argentine mobile numbers.
         */
        public fun getCountryMobileToken(countryCallingCode: Int): String? = MOBILE_TOKEN_MAPPINGS[countryCallingCode]

        /**
         * The upper-case form used to look up [c] in the normalization maps. The only characters
         * outside a-z whose upper case is an ASCII letter are the dotless i and the long s; they
         * are listed here so that every platform agrees.
         */
        private fun upperCaseForLookup(c: Char): Char = when (c) {
            in 'a'..'z' -> c - ('a' - 'A')
            '\u0131' -> 'I'
            '\u017F' -> 'S'
            else -> c
        }

        private fun normalizeHelper(
            number: CharSequence,
            normalizationReplacements: Map<Char, Char>,
            removeNonMatches: Boolean,
        ): String {
            val normalizedNumber = StringBuilder(number.length)
            for (character in number) {
                val newDigit = normalizationReplacements[upperCaseForLookup(character)]
                if (newDigit != null) {
                    normalizedNumber.append(newDigit)
                } else if (!removeNonMatches) {
                    normalizedNumber.append(character)
                }
            }
            return normalizedNumber.toString()
        }

        // Whether no data at all is recorded for this type; a single -1 means that no numbers of
        // the type exist, an empty list that the lengths are those of the general description.
        private fun descHasPossibleNumberData(desc: PhoneNumberDesc): Boolean =
            desc.possibleLengths.size != 1 || desc.possibleLengths[0] != -1

        private fun descHasData(desc: PhoneNumberDesc): Boolean =
            desc.hasExampleNumber || descHasPossibleNumberData(desc) || desc.hasNationalNumberPattern

        /**
         * Returns true if [nationalPrefixFormattingRule] has the first group only, that is, does
         * not start with the national prefix.
         */
        internal fun formattingRuleHasFirstGroupOnly(nationalPrefixFormattingRule: String): Boolean =
            nationalPrefixFormattingRule.isEmpty() || FIRST_GROUP_ONLY_PREFIX_PATTERN.matches(nationalPrefixFormattingRule)

        private fun hasAtLeastThreeAlphaChars(number: CharSequence): Boolean {
            var alphaCount = 0
            for (c in number) {
                if (c in 'A'..'Z' || c in 'a'..'z') {
                    if (++alphaCount >= 3) return true
                }
            }
            return false
        }

        /**
         * Records the leading zeros of [nationalNumber] on [phoneNumber]. If the number is all
         * zeros, the last one is not counted as a leading zero.
         */
        internal fun setItalianLeadingZerosForPhoneNumber(nationalNumber: CharSequence, phoneNumber: PhoneNumberBuilder) {
            if (nationalNumber.length > 1 && nationalNumber[0] == '0') {
                phoneNumber.italianLeadingZero = true
                var numberOfLeadingZeros = 1
                while (numberOfLeadingZeros < nationalNumber.length - 1 && nationalNumber[numberOfLeadingZeros] == '0') {
                    numberOfLeadingZeros++
                }
                if (numberOfLeadingZeros != 1) phoneNumber.numberOfLeadingZeros = numberOfLeadingZeros
            }
        }

        /**
         * Returns whether [number] matches the pattern of [numberDesc], in full or, with
         * [allowPrefixMatch], as a prefix. An empty pattern matches nothing.
         */
        internal fun matchNationalNumber(number: CharSequence, numberDesc: PhoneNumberDesc, allowPrefixMatch: Boolean): Boolean {
            if (!numberDesc.hasNationalNumberPattern) return false
            val text = number.toString()
            return if (allowPrefixMatch) {
                numberDesc.nationalNumberMatcher.lookingAt(text) != null
            } else {
                numberDesc.nationalNumberMatcher.matches(text)
            }
        }

        // Only the fields that identify a number; the rest must not affect comparison.
        private fun copyCoreFieldsOnly(phoneNumberIn: PhoneNumber): PhoneNumber = PhoneNumber(
            countryCode = phoneNumberIn.countryCode,
            nationalNumber = phoneNumberIn.nationalNumber,
            extension = phoneNumberIn.extension?.takeIf { it.isNotEmpty() },
            italianLeadingZero = phoneNumberIn.italianLeadingZero,
            numberOfLeadingZeros = if (phoneNumberIn.italianLeadingZero) phoneNumberIn.numberOfLeadingZeros else 1,
        )

        // True when one national number is a suffix of the other, or both are the same.
        private fun isNationalNumberSuffixOfTheOther(firstNumber: PhoneNumber, secondNumber: PhoneNumber): Boolean {
            val firstNumberNationalNumber = firstNumber.nationalNumber.toString()
            val secondNumberNationalNumber = secondNumber.nationalNumber.toString()
            return firstNumberNationalNumber.endsWith(secondNumberNationalNumber) ||
                secondNumberNationalNumber.endsWith(firstNumberNationalNumber)
        }
    }

    // Country calling code to the region codes it serves, main region first.
    private val countryCallingCodeToRegionCodeMap: Map<Int, List<String>> = metadataSource.countryCodeToRegionCodes

    // Calling codes that map to the non-geographical entity region "001".
    private val countryCodesForNonGeographicalRegion: Set<Int>

    /** The region codes the library supports. Does not include the non-geographical entity `001`. */
    public val supportedRegions: Set<String>

    private val nanpaRegions: Set<String>

    init {
        val nonGeographical = LinkedHashSet<Int>()
        val regions = LinkedHashSet<String>()
        for ((countryCode, regionCodes) in countryCallingCodeToRegionCodeMap) {
            // A calling code that maps to the non-geographical entity maps to nothing else.
            if (regionCodes.size == 1 && regionCodes[0] == REGION_CODE_FOR_NON_GEO_ENTITY) {
                nonGeographical.add(countryCode)
            } else {
                regions.addAll(regionCodes)
            }
        }
        regions.remove(REGION_CODE_FOR_NON_GEO_ENTITY)
        countryCodesForNonGeographicalRegion = nonGeographical
        supportedRegions = regions
        nanpaRegions = countryCallingCodeToRegionCodeMap[NANPA_COUNTRY_CODE].orEmpty().toSet()
    }

    /**
     * The country calling codes of the non-geographical entities the library supports, such as
     * 800 for universal freephone numbers.
     */
    public val supportedGlobalNetworkCallingCodes: Set<Int> get() = countryCodesForNonGeographicalRegion

    /**
     * Every country calling code the library supports, for geographical regions and
     * non-geographical entities alike.
     */
    public val supportedCallingCodes: Set<Int> get() = countryCallingCodeToRegionCodeMap.keys

    /**
     * Returns the length of the geographical area code of [number], or 0 if it has none.
     *
     * A geographical area code is the part of the national significant number that selects an
     * area and that callers in the same area may leave out. Only fixed-line numbers and, in a few
     * regions, mobile numbers have one. Use it to split a national significant number:
     *
     * ```
     * val nsn = util.getNationalSignificantNumber(number)
     * val areaCodeLength = util.getLengthOfGeographicalAreaCode(number)
     * val areaCode = nsn.substring(0, areaCodeLength)
     * val subscriberNumber = nsn.substring(areaCodeLength)
     * ```
     *
     * The result is only meaningful for valid numbers, and area codes are a property of the
     * numbering plan rather than of the number: most callers should store and dial the complete
     * number instead.
     */
    public fun getLengthOfGeographicalAreaCode(number: PhoneNumber): Int {
        val metadata = getMetadataForRegion(getRegionCodeForNumber(number)) ?: return 0

        val type = getNumberType(number)
        val countryCallingCode = number.countryCode
        // A region without a national prefix, for a number without an Italian leading zero, is
        // assumed to have a closed dialing plan with no area codes, with a few listed exceptions.
        if (!metadata.hasNationalPrefix && !number.italianLeadingZero &&
            countryCallingCode !in COUNTRIES_WITHOUT_NATIONAL_PREFIX_WITH_AREA_CODES
        ) {
            return 0
        }

        // A rough heuristic; it does not cover Indonesia well, where only some mobile numbers
        // have area codes.
        if (type == PhoneNumberType.MOBILE && countryCallingCode in GEO_MOBILE_COUNTRIES_WITHOUT_MOBILE_AREA_CODES) {
            return 0
        }

        if (!isNumberGeographical(type, countryCallingCode)) return 0

        return getLengthOfNationalDestinationCode(number)
    }

    /**
     * Returns the length of the national destination code (NDC) of [number], or 0 if it has none.
     *
     * The NDC is the first group of digits after the country calling code when the number is
     * formatted internationally: an area code for geographical numbers, a carrier or service
     * prefix for others. For numbers with a mobile token, such as Argentine mobile numbers, the
     * token is counted as part of it. The result is only meaningful for valid numbers.
     */
    public fun getLengthOfNationalDestinationCode(number: PhoneNumber): Int {
        // The extension must not take part in the formatting.
        val copiedProto = if (number.extension != null) number.copy(extension = null) else number

        val nationalSignificantNumber = format(copiedProto, PhoneNumberFormat.INTERNATIONAL)
        val numberGroups = splitOnNonDigits(nationalSignificantNumber)
        // The text starts with "+COUNTRY_CODE ", so the first group is empty and the second is the
        // calling code. The third is the area code unless it is also the last.
        if (numberGroups.size <= 3) return 0

        if (getNumberType(number) == PhoneNumberType.MOBILE) {
            // Argentine mobile numbers, for example, are written +54 9 NDC XXXX. The mobile token
            // is part of the national significant number, so its length is added.
            val mobileToken = getCountryMobileToken(number.countryCode)
            if (mobileToken != null) return numberGroups[2].length + numberGroups[3].length
        }
        return numberGroups[2].length
    }

    private fun getSupportedTypesForMetadata(metadata: PhoneMetadata): Set<PhoneNumberType> {
        val types = LinkedHashSet<PhoneNumberType>()
        for (type in PhoneNumberType.entries) {
            // FIXED_LINE_OR_MOBILE is a convenience type and UNKNOWN is no type at all.
            if (type == PhoneNumberType.FIXED_LINE_OR_MOBILE || type == PhoneNumberType.UNKNOWN) continue
            if (descHasData(getNumberDescByType(metadata, type))) types.add(type)
        }
        return types
    }

    /**
     * Returns the types of number the library has data for in [regionCode]. Never includes
     * [PhoneNumberType.FIXED_LINE_OR_MOBILE] or [PhoneNumberType.UNKNOWN]. Empty for an unknown
     * region.
     */
    public fun getSupportedTypesForRegion(regionCode: String?): Set<PhoneNumberType> {
        if (!isValidRegionCode(regionCode)) return emptySet()
        return getSupportedTypesForMetadata(checkNotNull(getMetadataForRegion(regionCode)))
    }

    /**
     * Returns the types of number the library has data for under the non-geographical
     * [countryCallingCode]. Never includes [PhoneNumberType.FIXED_LINE_OR_MOBILE] or
     * [PhoneNumberType.UNKNOWN]. Empty if the code does not belong to a non-geographical entity.
     */
    public fun getSupportedTypesForNonGeoEntity(countryCallingCode: Int): Set<PhoneNumberType> {
        val metadata = getMetadataForNonGeographicalRegion(countryCallingCode) ?: return emptySet()
        return getSupportedTypesForMetadata(metadata)
    }

    /**
     * Returns whether [phoneNumber] is tied to a geographical area: a fixed-line number, or a
     * mobile number in one of the regions where mobile numbers are assigned geographically.
     */
    public fun isNumberGeographical(phoneNumber: PhoneNumber): Boolean =
        isNumberGeographical(getNumberType(phoneNumber), phoneNumber.countryCode)

    /** Overload of [isNumberGeographical] for a number whose type is already known. */
    public fun isNumberGeographical(phoneNumberType: PhoneNumberType, countryCallingCode: Int): Boolean =
        phoneNumberType == PhoneNumberType.FIXED_LINE ||
            phoneNumberType == PhoneNumberType.FIXED_LINE_OR_MOBILE ||
            (countryCallingCode in GEO_MOBILE_COUNTRIES && phoneNumberType == PhoneNumberType.MOBILE)

    internal fun isValidRegionCode(regionCode: String?): Boolean = regionCode != null && regionCode in supportedRegions

    private fun hasValidCountryCallingCode(countryCallingCode: Int): Boolean =
        countryCallingCode in countryCallingCodeToRegionCodeMap

    /**
     * Formats [number] in the given [numberFormat], using the rules of the number's region.
     *
     * A number with an unknown country calling code is returned as its national significant
     * number without formatting, except in [PhoneNumberFormat.E164], which never needs region
     * rules. A number that could not be parsed properly (national number 0) but kept its raw
     * input is returned as that raw input.
     */
    public fun format(number: PhoneNumber, numberFormat: PhoneNumberFormat): String {
        if (number.nationalNumber == 0L) {
            // Unparseable numbers that kept their raw input just use that, unless the calling
            // code came from the default region and E.164 was asked for, in which case the raw
            // input is prefixed with the calling code.
            val rawInput = number.rawInput.orEmpty()
            if (rawInput.isNotEmpty() &&
                number.countryCodeSource == CountryCodeSource.FROM_DEFAULT_COUNTRY &&
                numberFormat == PhoneNumberFormat.E164
            ) {
                val formattedNumber = StringBuilder(rawInput)
                prefixNumberWithCountryCallingCode(number.countryCode, numberFormat, formattedNumber)
                return formattedNumber.toString()
            } else if (rawInput.isNotEmpty()) {
                return rawInput
            }
        }
        val formattedNumber = StringBuilder(20)
        format(number, numberFormat, formattedNumber)
        return formattedNumber.toString()
    }

    /**
     * Formats [number] into [formattedNumber], replacing its contents. Use it to avoid creating
     * a string per call when formatting many numbers. Unlike the overload returning a string, it
     * never falls back to the raw input.
     */
    public fun format(number: PhoneNumber, numberFormat: PhoneNumberFormat, formattedNumber: StringBuilder) {
        formattedNumber.clear()
        val countryCallingCode = number.countryCode
        val nationalSignificantNumber = getNationalSignificantNumber(number)

        if (numberFormat == PhoneNumberFormat.E164) {
            // No formatting of the national number is needed, even if the calling code is
            // invalid. Extensions are not formatted.
            formattedNumber.append(nationalSignificantNumber)
            prefixNumberWithCountryCallingCode(countryCallingCode, PhoneNumberFormat.E164, formattedNumber)
            return
        }
        if (!hasValidCountryCallingCode(countryCallingCode)) {
            formattedNumber.append(nationalSignificantNumber)
            return
        }
        // Formatting rules for regions sharing a calling code are held by the main region only,
        // for example by US for all of NANPA.
        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val metadata = checkNotNull(getMetadataForRegionOrCallingCode(countryCallingCode, regionCode))
        formattedNumber.append(formatNsn(nationalSignificantNumber, metadata, numberFormat))
        maybeAppendFormattedExtension(number, metadata, numberFormat, formattedNumber)
        prefixNumberWithCountryCallingCode(countryCallingCode, numberFormat, formattedNumber)
    }

    /**
     * Formats [number] in the given [numberFormat] using [userDefinedFormats] in place of the
     * region's own rules. If none of them applies, the national significant number is left
     * ungrouped.
     */
    public fun formatByPattern(
        number: PhoneNumber,
        numberFormat: PhoneNumberFormat,
        userDefinedFormats: List<NumberFormat>,
    ): String {
        val countryCallingCode = number.countryCode
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        if (!hasValidCountryCallingCode(countryCallingCode)) return nationalSignificantNumber

        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val metadata = checkNotNull(getMetadataForRegionOrCallingCode(countryCallingCode, regionCode))

        val formattedNumber = StringBuilder(20)

        val formattingPattern = chooseFormattingPatternForNumber(userDefinedFormats, nationalSignificantNumber)
        if (formattingPattern == null) {
            formattedNumber.append(nationalSignificantNumber)
        } else {
            var numFormatCopy = formattingPattern
            var nationalPrefixFormattingRule = formattingPattern.nationalPrefixFormattingRule
            if (nationalPrefixFormattingRule.isNotEmpty()) {
                val nationalPrefix = metadata.nationalPrefix
                if (nationalPrefix.isNotEmpty()) {
                    // Replace $NP with the national prefix and $FG with the first group ($1).
                    nationalPrefixFormattingRule = nationalPrefixFormattingRule.replace(NP_STRING, nationalPrefix)
                    nationalPrefixFormattingRule = nationalPrefixFormattingRule.replace(FG_STRING, "\$1")
                    numFormatCopy = formattingPattern.copy(nationalPrefixFormattingRule = nationalPrefixFormattingRule)
                } else {
                    // No rule for formatting a national prefix when there is none.
                    numFormatCopy = formattingPattern.copy(nationalPrefixFormattingRule = "")
                }
            }
            formattedNumber.append(formatNsnUsingPattern(nationalSignificantNumber, numFormatCopy, numberFormat))
        }
        maybeAppendFormattedExtension(number, metadata, numberFormat, formattedNumber)
        prefixNumberWithCountryCallingCode(countryCallingCode, numberFormat, formattedNumber)
        return formattedNumber.toString()
    }

    /**
     * Formats [number] in national format for dialing with the given [carrierCode]. The carrier
     * code is always used, whatever [PhoneNumber.preferredDomesticCarrierCode] holds. If the
     * region has no carrier code formatting, or [carrierCode] is empty, the result is the
     * ordinary national format.
     */
    public fun formatNationalNumberWithCarrierCode(number: PhoneNumber, carrierCode: CharSequence): String {
        val countryCallingCode = number.countryCode
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        if (!hasValidCountryCallingCode(countryCallingCode)) return nationalSignificantNumber

        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val metadata = checkNotNull(getMetadataForRegionOrCallingCode(countryCallingCode, regionCode))

        val formattedNumber = StringBuilder(20)
        formattedNumber.append(formatNsn(nationalSignificantNumber, metadata, PhoneNumberFormat.NATIONAL, carrierCode))
        maybeAppendFormattedExtension(number, metadata, PhoneNumberFormat.NATIONAL, formattedNumber)
        prefixNumberWithCountryCallingCode(countryCallingCode, PhoneNumberFormat.NATIONAL, formattedNumber)
        return formattedNumber.toString()
    }

    internal fun getMetadataForRegionOrCallingCode(countryCallingCode: Int, regionCode: String?): PhoneMetadata? =
        if (REGION_CODE_FOR_NON_GEO_ENTITY == regionCode) {
            getMetadataForNonGeographicalRegion(countryCallingCode)
        } else {
            getMetadataForRegion(regionCode)
        }

    /**
     * Formats [number] in national format for dialing with the carrier code stored in
     * [PhoneNumber.preferredDomesticCarrierCode], or with [fallbackCarrierCode] if the number has
     * none. Use [formatNationalNumberWithCarrierCode] to force a particular carrier code.
     */
    public fun formatNationalNumberWithPreferredCarrierCode(number: PhoneNumber, fallbackCarrierCode: CharSequence): String =
        formatNationalNumberWithCarrierCode(
            number,
            // An empty carrier code cannot be dialed, so it counts as absent.
            number.preferredDomesticCarrierCode?.takeIf { it.isNotEmpty() } ?: fallbackCarrierCode,
        )

    /**
     * Returns [number] in a form that can be dialed from a mobile phone in [regionCallingFrom],
     * or an empty string if it cannot be dialed from there, as with a toll-free number that is
     * only reachable within its own country. With [withFormatting] the result keeps its grouping
     * characters; without, it holds dialable characters only.
     */
    public fun formatNumberForMobileDialing(number: PhoneNumber, regionCallingFrom: String, withFormatting: Boolean): String {
        val countryCallingCode = number.countryCode
        if (!hasValidCountryCallingCode(countryCallingCode)) return number.rawInput.orEmpty()

        var formattedNumber = ""
        // The extension cannot normally be dialed together with the main number.
        val numberNoExt = number.copy(extension = null)
        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val numberType = getNumberType(numberNoExt)
        val isValidNumber = numberType != PhoneNumberType.UNKNOWN
        if (regionCallingFrom == regionCode) {
            val isFixedLineOrMobile = numberType == PhoneNumberType.FIXED_LINE || numberType == PhoneNumberType.MOBILE ||
                numberType == PhoneNumberType.FIXED_LINE_OR_MOBILE
            if (regionCode == "BR" && isFixedLineOrMobile) {
                // Brazilian fixed-line and mobile numbers must be dialed with a carrier code
                // within Brazil; without one most carriers will not connect the call, so the
                // result is empty.
                formattedNumber = if (!numberNoExt.preferredDomesticCarrierCode.isNullOrEmpty()) {
                    formatNationalNumberWithPreferredCarrierCode(numberNoExt, "")
                } else {
                    ""
                }
            } else if (countryCallingCode == NANPA_COUNTRY_CODE) {
                // International format always works for NANPA numbers that can be dialed
                // internationally, except for possible short numbers, which are always dialed
                // in national format.
                val regionMetadata = checkNotNull(getMetadataForRegion(regionCallingFrom))
                formattedNumber = if (canBeInternationallyDialed(numberNoExt) &&
                    testNumberLength(getNationalSignificantNumber(numberNoExt), regionMetadata) != ValidationResult.TOO_SHORT
                ) {
                    format(numberNoExt, PhoneNumberFormat.INTERNATIONAL)
                } else {
                    format(numberNoExt, PhoneNumberFormat.NATIONAL)
                }
            } else {
                // Non-geographical numbers, and fixed-line and mobile numbers of Mexico, Chile and
                // Uzbekistan, are output in international format when possible, as that always
                // works. In Mexico the national format needs a carrier code that depends on where
                // caller and callee are; in Chile fixed-line numbers need the national prefix for
                // dialing but not for display, and mobile numbers the reverse; in Uzbekistan
                // national dialing needs special codes the library has no complete data for.
                formattedNumber = if ((
                        regionCode == REGION_CODE_FOR_NON_GEO_ENTITY ||
                            ((regionCode == "MX" || regionCode == "CL" || regionCode == "UZ") && isFixedLineOrMobile)
                        ) && canBeInternationallyDialed(numberNoExt)
                ) {
                    format(numberNoExt, PhoneNumberFormat.INTERNATIONAL)
                } else {
                    format(numberNoExt, PhoneNumberFormat.NATIONAL)
                }
            }
        } else if (isValidNumber && canBeInternationallyDialed(numberNoExt)) {
            // Short numbers are assumed not to be dialable from outside their region, so a number
            // that is not a valid regular-length number is treated as not internationally dialable.
            return if (withFormatting) {
                format(numberNoExt, PhoneNumberFormat.INTERNATIONAL)
            } else {
                format(numberNoExt, PhoneNumberFormat.E164)
            }
        }
        return if (withFormatting) formattedNumber else normalizeDialableCharsOnly(formattedNumber)
    }

    /**
     * Formats [number] for dialing from [regionCallingFrom]. If the two share a country calling
     * code the result is the national format (prefixed with the calling code within NANPA);
     * otherwise it is the international format behind the international dialing prefix of
     * [regionCallingFrom]. Where that region has several prefixes and no preferred one, or is
     * unknown, the plain international format is returned.
     */
    public fun formatOutOfCountryCallingNumber(number: PhoneNumber, regionCallingFrom: String?): String {
        if (!isValidRegionCode(regionCallingFrom)) return format(number, PhoneNumberFormat.INTERNATIONAL)
        val countryCallingCode = number.countryCode
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        if (!hasValidCountryCallingCode(countryCallingCode)) return nationalSignificantNumber
        if (countryCallingCode == NANPA_COUNTRY_CODE) {
            if (isNANPACountry(regionCallingFrom)) {
                // Within NANPA, the national format prefixed with the country calling code.
                return "$countryCallingCode ${format(number, PhoneNumberFormat.NATIONAL)}"
            }
        } else if (countryCallingCode == getCountryCodeForValidRegion(regionCallingFrom)) {
            // Regions sharing a calling code, and calls within a region, need no calling code.
            // Strictly this does not hold from La Réunion to other French overseas departments,
            // an edge case that is not covered.
            return format(number, PhoneNumberFormat.NATIONAL)
        }
        val metadataForRegionCallingFrom = checkNotNull(getMetadataForRegion(regionCallingFrom))
        val internationalPrefix = metadataForRegionCallingFrom.internationalPrefix

        // Use the preferred international prefix if there is one. A region with several prefixes
        // and no preferred one gets the international format, since the right one is unknown.
        var internationalPrefixForFormatting = ""
        if (metadataForRegionCallingFrom.hasPreferredInternationalPrefix) {
            internationalPrefixForFormatting = metadataForRegionCallingFrom.preferredInternationalPrefix
        } else if (SINGLE_INTERNATIONAL_PREFIX.matches(internationalPrefix)) {
            internationalPrefixForFormatting = internationalPrefix
        }

        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val metadataForRegion = checkNotNull(getMetadataForRegionOrCallingCode(countryCallingCode, regionCode))
        val formattedNationalNumber = formatNsn(nationalSignificantNumber, metadataForRegion, PhoneNumberFormat.INTERNATIONAL)
        val formattedNumber = StringBuilder(formattedNationalNumber)
        maybeAppendFormattedExtension(number, metadataForRegion, PhoneNumberFormat.INTERNATIONAL, formattedNumber)
        if (internationalPrefixForFormatting.isNotEmpty()) {
            formattedNumber.insert(0, "$internationalPrefixForFormatting $countryCallingCode ")
        } else {
            prefixNumberWithCountryCallingCode(countryCallingCode, PhoneNumberFormat.INTERNATIONAL, formattedNumber)
        }
        return formattedNumber.toString()
    }

    /**
     * Formats [number] in the style it was originally written in, which requires it to have been
     * parsed with its raw input kept; otherwise the national format is returned. A number
     * written with a plus sign comes out in international format, one written with an
     * international dialing prefix as dialed from [regionCallingFrom], and one written
     * nationally in national format, with a national prefix only if the user wrote one. The raw
     * input is returned unchanged when the number has no formatting rule, or when formatting
     * would add, drop or change a digit.
     */
    public fun formatInOriginalFormat(number: PhoneNumber, regionCallingFrom: String?): String {
        val formatRule = chooseFormattingPatternForNumber(number)
        if (number.rawInput != null && formatRule == null) {
            // Without a formatting rule the number might come out as one group, without its
            // national prefix.
            return number.rawInput
        }
        val countryCodeSource = number.countryCodeSource ?: return format(number, PhoneNumberFormat.NATIONAL)
        var formattedNumber = when (countryCodeSource) {
            CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN -> format(number, PhoneNumberFormat.INTERNATIONAL)
            CountryCodeSource.FROM_NUMBER_WITH_IDD -> formatOutOfCountryCallingNumber(number, regionCallingFrom)
            CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN -> format(number, PhoneNumberFormat.INTERNATIONAL).substring(1)
            CountryCodeSource.FROM_DEFAULT_COUNTRY -> formatNationalAsEntered(number, formatRule)
        }
        val rawInput = number.rawInput.orEmpty()
        // If formatting inserted, removed or changed a digit, return what the user entered.
        if (rawInput.isNotEmpty()) {
            val normalizedFormattedNumber = normalizeDialableCharsOnly(formattedNumber)
            val normalizedRawInput = normalizeDialableCharsOnly(rawInput)
            if (normalizedFormattedNumber != normalizedRawInput) formattedNumber = rawInput
        }
        return formattedNumber
    }

    // The FROM_DEFAULT_COUNTRY case of formatInOriginalFormat: national format, without the
    // national prefix if the user did not write one.
    private fun formatNationalAsEntered(number: PhoneNumber, formatRule: NumberFormat?): String {
        val regionCode = getRegionCodeForCountryCodeOrUnknown(number.countryCode)
        // Non-digits are stripped from the national prefix here, and from the raw input later,
        // so that the two can be compared.
        val nationalPrefix = getNddPrefixForRegion(regionCode, true)
        val nationalFormat = format(number, PhoneNumberFormat.NATIONAL)
        if (nationalPrefix.isNullOrEmpty()) {
            // Without a national prefix in the region none can have been added.
            return nationalFormat
        }
        if (rawInputContainsNationalPrefix(number.rawInput.orEmpty(), nationalPrefix, regionCode)) {
            return nationalFormat
        }
        // Null only if the national number is 0 and there is no raw input.
        if (formatRule == null) return nationalFormat
        // If the format applied to this number has no national prefix, the national format is
        // right as it is. The first group is assumed never to come before the national prefix.
        var candidateNationalPrefixRule = formatRule.nationalPrefixFormattingRule
        val indexOfFirstGroup = candidateNationalPrefixRule.indexOf("\$1")
        if (indexOfFirstGroup <= 0) return nationalFormat
        candidateNationalPrefixRule = candidateNationalPrefixRule.substring(0, indexOfFirstGroup)
        candidateNationalPrefixRule = normalizeDigitsOnly(candidateNationalPrefixRule)
        if (candidateNationalPrefixRule.isEmpty()) {
            // National prefix not used when formatting this number.
            return nationalFormat
        }
        // Otherwise the national prefix has to be removed from the output.
        val numFormatCopy = formatRule.copy(nationalPrefixFormattingRule = "")
        return formatByPattern(number, PhoneNumberFormat.NATIONAL, listOf(numFormatCopy))
    }

    // Checks whether rawInput, assumed to be in national format, has a national prefix. The
    // national prefix is assumed to be in digits-only form.
    private fun rawInputContainsNationalPrefix(rawInput: String, nationalPrefix: String, regionCode: String): Boolean {
        val normalizedNationalNumber = normalizeDigitsOnly(rawInput)
        if (normalizedNationalNumber.startsWith(nationalPrefix)) {
            return try {
                // Some Japanese numbers (such as 00777123) could be taken to contain the national
                // prefix when written without it (0777123), so check that the number is valid
                // with the assumed prefix removed (777123 is not valid in Japan).
                isValidNumber(parse(normalizedNationalNumber.substring(nationalPrefix.length), regionCode))
            } catch (e: NumberParseException) {
                false
            }
        }
        return false
    }

    private fun chooseFormattingPatternForNumber(number: PhoneNumber): NumberFormat? {
        val countryCallingCode = number.countryCode
        val phoneNumberRegion = getRegionCodeForCountryCodeOrUnknown(countryCallingCode)
        val metadata = getMetadataForRegionOrCallingCode(countryCallingCode, phoneNumberRegion) ?: return null
        val nationalNumber = getNationalSignificantNumber(number)
        return chooseFormattingPatternForNumber(metadata.numberFormats, nationalNumber)
    }

    /**
     * Returns the first of [availableFormats] whose last (most detailed) leading-digits pattern
     * matches the start of [nationalNumber] and whose pattern matches all of it, or null.
     */
    internal fun chooseFormattingPatternForNumber(availableFormats: List<NumberFormat>, nationalNumber: String): NumberFormat? {
        for (numFormat in availableFormats) {
            val leadingDigitsPatterns = numFormat.compiledLeadingDigitsPatterns
            if (leadingDigitsPatterns.isEmpty() || leadingDigitsPatterns[leadingDigitsPatterns.size - 1].lookingAt(nationalNumber) != null) {
                if (numFormat.compiledPattern.matches(nationalNumber)) return numFormat
            }
        }
        return null
    }

    /**
     * Formats [number] for dialing from [regionCallingFrom], keeping any letters the user typed
     * (as in `1-800-SIX-FLAG`). The number must have been parsed with its raw input kept;
     * otherwise this is [formatOutOfCountryCallingNumber]. Grouping follows the raw input rather
     * than the region's rules, and anything before the national number is replaced by what is
     * needed to dial from [regionCallingFrom].
     */
    public fun formatOutOfCountryKeepingAlphaChars(number: PhoneNumber, regionCallingFrom: String?): String {
        var rawInput = number.rawInput.orEmpty()
        // Without raw input there are no letters to keep.
        if (rawInput.isEmpty()) return formatOutOfCountryCallingNumber(number, regionCallingFrom)
        val countryCode = number.countryCode
        if (!hasValidCountryCallingCode(countryCode)) return rawInput
        // Strip any prefix (country calling code, international prefix) by comparing the raw
        // input with the parsed number. First normalize punctuation, keeping grouping symbols.
        rawInput = normalizeHelper(rawInput, ALL_PLUS_NUMBER_GROUPING_SYMBOLS, true)
        // Then trim everything before the first three digits of the parsed number. Three,
        // because all valid alpha numbers start with three digits; if that fails, or the national
        // number is shorter, nothing is trimmed.
        val nationalNumber = getNationalSignificantNumber(number)
        if (nationalNumber.length > 3) {
            val firstNationalNumberDigit = rawInput.indexOf(nationalNumber.substring(0, 3))
            if (firstNationalNumberDigit != -1) rawInput = rawInput.substring(firstNationalNumberDigit)
        }
        val metadataForRegionCallingFrom = getMetadataForRegion(regionCallingFrom)
        if (countryCode == NANPA_COUNTRY_CODE) {
            if (isNANPACountry(regionCallingFrom)) return "$countryCode $rawInput"
        } else if (metadataForRegionCallingFrom != null && countryCode == metadataForRegionCallingFrom.countryCode) {
            val formattingPattern = chooseFormattingPatternForNumber(metadataForRegionCallingFrom.numberFormats, nationalNumber)
                // If no pattern matches, the original input is returned.
                ?: return rawInput
            // The first group is the first run of digits the user wrote together; the two groups
            // are simply joined again once the national prefix has been dealt with. This does not
            // work where the pattern, rather than the leading digits, decides whether a national
            // prefix is needed, which is not the case in the metadata to date.
            val newFormat = formattingPattern.copy(pattern = "(\\d+)(.*)", format = "\$1\$2")
            return formatNsnUsingPattern(rawInput, newFormat, PhoneNumberFormat.NATIONAL)
        }
        var internationalPrefixForFormatting = ""
        // For an unsupported region, or one with several international prefixes and no preferred
        // one, the international format is returned.
        if (metadataForRegionCallingFrom != null) {
            val internationalPrefix = metadataForRegionCallingFrom.internationalPrefix
            internationalPrefixForFormatting = if (SINGLE_INTERNATIONAL_PREFIX.matches(internationalPrefix)) {
                internationalPrefix
            } else {
                metadataForRegionCallingFrom.preferredInternationalPrefix
            }
        }
        val formattedNumber = StringBuilder(rawInput)
        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCode)
        val metadataForRegion = checkNotNull(getMetadataForRegionOrCallingCode(countryCode, regionCode))
        // Replace any extension by its formatted form.
        maybeStripExtension(formattedNumber)
        maybeAppendFormattedExtension(number, metadataForRegion, PhoneNumberFormat.INTERNATIONAL, formattedNumber)
        if (internationalPrefixForFormatting.isNotEmpty()) {
            formattedNumber.insert(0, "$internationalPrefixForFormatting $countryCode ")
        } else {
            prefixNumberWithCountryCallingCode(countryCode, PhoneNumberFormat.INTERNATIONAL, formattedNumber)
        }
        return formattedNumber.toString()
    }

    /**
     * Returns the national significant number of [number]: the national number with its leading
     * zeros, if any, and without national prefix or formatting.
     */
    public fun getNationalSignificantNumber(number: PhoneNumber): String = nationalSignificantNumberOf(number)

    private fun prefixNumberWithCountryCallingCode(
        countryCallingCode: Int,
        numberFormat: PhoneNumberFormat,
        formattedNumber: StringBuilder,
    ) {
        when (numberFormat) {
            PhoneNumberFormat.E164 -> formattedNumber.insert(0, "$PLUS_SIGN$countryCallingCode")
            PhoneNumberFormat.INTERNATIONAL -> formattedNumber.insert(0, "$PLUS_SIGN$countryCallingCode ")
            PhoneNumberFormat.RFC3966 -> formattedNumber.insert(0, "$RFC3966_PREFIX$PLUS_SIGN$countryCallingCode-")
            PhoneNumberFormat.NATIONAL -> Unit
        }
    }

    // In some regions the national number is written in completely different ways in NATIONAL
    // and INTERNATIONAL format; numberFormat selects which. A carrier code, if given, replaces $CC.
    private fun formatNsn(
        number: String,
        metadata: PhoneMetadata,
        numberFormat: PhoneNumberFormat,
        carrierCode: CharSequence? = null,
    ): String {
        val intlNumberFormats = metadata.intlNumberFormats
        // International formats, where they exist, are used for everything but NATIONAL.
        val availableFormats = if (intlNumberFormats.isEmpty() || numberFormat == PhoneNumberFormat.NATIONAL) {
            metadata.numberFormats
        } else {
            metadata.intlNumberFormats
        }
        val formattingPattern = chooseFormattingPatternForNumber(availableFormats, number) ?: return number
        return formatNsnUsingPattern(number, formattingPattern, numberFormat, carrierCode)
    }

    /**
     * Formats [nationalNumber] with [formattingPattern]. For [PhoneNumberFormat.NATIONAL] the
     * national prefix formatting rule is applied, or, when a non-empty [carrierCode] is given
     * and the pattern has a rule for it, the carrier code formatting rule.
     */
    internal fun formatNsnUsingPattern(
        nationalNumber: String,
        formattingPattern: NumberFormat,
        numberFormat: PhoneNumberFormat,
        carrierCode: CharSequence? = null,
    ): String {
        var numberFormatRule = formattingPattern.format
        val pattern = formattingPattern.compiledPattern
        var formattedNationalNumber: String
        if (numberFormat == PhoneNumberFormat.NATIONAL &&
            !carrierCode.isNullOrEmpty() &&
            formattingPattern.domesticCarrierCodeFormattingRule.isNotEmpty()
        ) {
            // Replace $CC in the rule with the carrier code, then the first group in the format
            // with the rule, which combines first group and carrier code.
            val carrierCodeFormattingRule =
                formattingPattern.domesticCarrierCodeFormattingRule.replace(CC_STRING, carrierCode.toString())
            numberFormatRule = FIRST_GROUP_PATTERN.replaceFirst(numberFormatRule, carrierCodeFormattingRule)
            formattedNationalNumber = pattern.replaceAll(nationalNumber, numberFormatRule)
        } else {
            val nationalPrefixFormattingRule = formattingPattern.nationalPrefixFormattingRule
            formattedNationalNumber = if (numberFormat == PhoneNumberFormat.NATIONAL && nationalPrefixFormattingRule.isNotEmpty()) {
                pattern.replaceAll(nationalNumber, FIRST_GROUP_PATTERN.replaceFirst(numberFormatRule, nationalPrefixFormattingRule))
            } else {
                pattern.replaceAll(nationalNumber, numberFormatRule)
            }
        }
        if (numberFormat == PhoneNumberFormat.RFC3966) {
            // Strip any leading punctuation, then put a dash between the number groups.
            val leadingSeparator = SEPARATOR_PATTERN.lookingAt(formattedNationalNumber)
            if (leadingSeparator != null) formattedNationalNumber = formattedNationalNumber.substring(leadingSeparator.end)
            formattedNationalNumber = SEPARATOR_PATTERN.replaceAll(formattedNationalNumber, "-")
        }
        return formattedNationalNumber
    }

    /**
     * Returns a valid fixed-line number for [regionCode], or null if the region is unknown or
     * has no example.
     */
    public fun getExampleNumber(regionCode: String?): PhoneNumber? = getExampleNumberForType(regionCode, PhoneNumberType.FIXED_LINE)

    /**
     * Returns a number for [regionCode] that is possible to parse but not valid, for testing how
     * invalid numbers are handled, or null if the region is unknown or no such number was found.
     */
    public fun getInvalidExampleNumber(regionCode: String?): PhoneNumber? {
        if (!isValidRegionCode(regionCode)) return null
        // Start from a valid fixed-line number, since every region has one.
        val desc = getNumberDescByType(checkNotNull(getMetadataForRegion(regionCode)), PhoneNumberType.FIXED_LINE)
        if (!desc.hasExampleNumber) return null
        val exampleNumber = desc.exampleNumber
        // Make the number invalid by shortening it, since no region has numbers as short as
        // MIN_LENGTH_FOR_NSN. Every length is tried, longest first, because numbering plans have
        // overlapping prefixes (123456 may be a fixed-line number and 12345 a mobile one) and
        // longer results look more like real numbers.
        for (phoneNumberLength in exampleNumber.length - 1 downTo MIN_LENGTH_FOR_NSN) {
            val numberToTry = exampleNumber.substring(0, phoneNumberLength)
            try {
                val possiblyValidNumber = parse(numberToTry, regionCode)
                if (!isValidNumber(possiblyValidNumber)) return possiblyValidNumber
            } catch (e: NumberParseException) {
                // Cannot happen: the length was checked, example numbers hold only digits, and
                // the region is known.
            }
        }
        return null
    }

    /**
     * Returns a valid number of the given [type] for [regionCode], or null if the region is
     * unknown or has no example of that type.
     */
    public fun getExampleNumberForType(regionCode: String?, type: PhoneNumberType): PhoneNumber? {
        if (!isValidRegionCode(regionCode)) return null
        val desc = getNumberDescByType(checkNotNull(getMetadataForRegion(regionCode)), type)
        try {
            if (desc.hasExampleNumber) return parse(desc.exampleNumber, regionCode)
        } catch (e: NumberParseException) {
            // Fall through.
        }
        return null
    }

    /**
     * Returns a valid number of the given [type] from any region or non-geographical entity, or
     * null if the library has no example of that type at all.
     */
    public fun getExampleNumberForType(type: PhoneNumberType): PhoneNumber? {
        for (regionCode in supportedRegions) {
            val exampleNumber = getExampleNumberForType(regionCode, type)
            if (exampleNumber != null) return exampleNumber
        }
        // No region has an example; try the non-geographical entities.
        for (countryCallingCode in supportedGlobalNetworkCallingCodes) {
            val desc = getNumberDescByType(checkNotNull(getMetadataForNonGeographicalRegion(countryCallingCode)), type)
            try {
                if (desc.hasExampleNumber) return parse("+$countryCallingCode${desc.exampleNumber}", UNKNOWN_REGION)
            } catch (e: NumberParseException) {
                // Try the next one.
            }
        }
        return null
    }

    /**
     * Returns a valid number for the non-geographical entity with the given
     * [countryCallingCode], or null if the code does not belong to one or it has no example.
     */
    public fun getExampleNumberForNonGeoEntity(countryCallingCode: Int): PhoneNumber? {
        val metadata = getMetadataForNonGeographicalRegion(countryCallingCode) ?: return null
        // Unlike geographical regions, non-geographical entities need not have fixed-line data,
        // so the types they do use are tried in turn.
        val descs = listOf(
            metadata.mobile, metadata.tollFree, metadata.sharedCost, metadata.voip,
            metadata.voicemail, metadata.uan, metadata.premiumRate,
        )
        for (desc in descs) {
            try {
                if (desc.hasExampleNumber) return parse("+$countryCallingCode${desc.exampleNumber}", UNKNOWN_REGION)
            } catch (e: NumberParseException) {
                // Try the next one.
            }
        }
        return null
    }

    // Appends the extension, if any, in the form the format or the region's metadata calls for.
    private fun maybeAppendFormattedExtension(
        number: PhoneNumber,
        metadata: PhoneMetadata,
        numberFormat: PhoneNumberFormat,
        formattedNumber: StringBuilder,
    ) {
        val extension = number.extension
        if (!extension.isNullOrEmpty()) {
            if (numberFormat == PhoneNumberFormat.RFC3966) {
                formattedNumber.append(RFC3966_EXTN_PREFIX).append(extension)
            } else if (metadata.hasPreferredExtnPrefix) {
                formattedNumber.append(metadata.preferredExtnPrefix).append(extension)
            } else {
                formattedNumber.append(DEFAULT_EXTN_PREFIX).append(extension)
            }
        }
    }

    /** Returns the description of numbers of [type] in [metadata]; the general one for [PhoneNumberType.UNKNOWN]. */
    internal fun getNumberDescByType(metadata: PhoneMetadata, type: PhoneNumberType): PhoneNumberDesc = when (type) {
        PhoneNumberType.PREMIUM_RATE -> metadata.premiumRate
        PhoneNumberType.TOLL_FREE -> metadata.tollFree
        PhoneNumberType.MOBILE -> metadata.mobile
        PhoneNumberType.FIXED_LINE, PhoneNumberType.FIXED_LINE_OR_MOBILE -> metadata.fixedLine
        PhoneNumberType.SHARED_COST -> metadata.sharedCost
        PhoneNumberType.VOIP -> metadata.voip
        PhoneNumberType.PERSONAL_NUMBER -> metadata.personalNumber
        PhoneNumberType.PAGER -> metadata.pager
        PhoneNumberType.UAN -> metadata.uan
        PhoneNumberType.VOICEMAIL -> metadata.voicemail
        PhoneNumberType.UNKNOWN -> metadata.generalDesc
    }

    /**
     * Returns the type of [number], or [PhoneNumberType.UNKNOWN] if it matches none of the
     * patterns of its region, which is also the case for every invalid number.
     */
    public fun getNumberType(number: PhoneNumber): PhoneNumberType {
        val regionCode = getRegionCodeForNumber(number)
        val metadata = getMetadataForRegionOrCallingCode(number.countryCode, regionCode) ?: return PhoneNumberType.UNKNOWN
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        return getNumberTypeHelper(nationalSignificantNumber, metadata)
    }

    private fun getNumberTypeHelper(nationalNumber: String, metadata: PhoneMetadata): PhoneNumberType {
        if (!isNumberMatchingDesc(nationalNumber, metadata.generalDesc)) return PhoneNumberType.UNKNOWN

        if (isNumberMatchingDesc(nationalNumber, metadata.premiumRate)) return PhoneNumberType.PREMIUM_RATE
        if (isNumberMatchingDesc(nationalNumber, metadata.tollFree)) return PhoneNumberType.TOLL_FREE
        if (isNumberMatchingDesc(nationalNumber, metadata.sharedCost)) return PhoneNumberType.SHARED_COST
        if (isNumberMatchingDesc(nationalNumber, metadata.voip)) return PhoneNumberType.VOIP
        if (isNumberMatchingDesc(nationalNumber, metadata.personalNumber)) return PhoneNumberType.PERSONAL_NUMBER
        if (isNumberMatchingDesc(nationalNumber, metadata.pager)) return PhoneNumberType.PAGER
        if (isNumberMatchingDesc(nationalNumber, metadata.uan)) return PhoneNumberType.UAN
        if (isNumberMatchingDesc(nationalNumber, metadata.voicemail)) return PhoneNumberType.VOICEMAIL

        val isFixedLine = isNumberMatchingDesc(nationalNumber, metadata.fixedLine)
        if (isFixedLine) {
            if (metadata.sameMobileAndFixedLinePattern) {
                return PhoneNumberType.FIXED_LINE_OR_MOBILE
            } else if (isNumberMatchingDesc(nationalNumber, metadata.mobile)) {
                return PhoneNumberType.FIXED_LINE_OR_MOBILE
            }
            return PhoneNumberType.FIXED_LINE
        }
        // Only test for mobile if the mobile and fixed-line patterns are known to differ.
        if (!metadata.sameMobileAndFixedLinePattern && isNumberMatchingDesc(nationalNumber, metadata.mobile)) {
            return PhoneNumberType.MOBILE
        }
        return PhoneNumberType.UNKNOWN
    }

    /** Returns the metadata for [regionCode], or null if the region code is null or not supported. */
    internal fun getMetadataForRegion(regionCode: String?): PhoneMetadata? {
        if (!isValidRegionCode(regionCode)) return null
        return checkNotNull(metadataSource.forRegion(regionCode)) { "Missing metadata for region code $regionCode" }
    }

    /** Returns the metadata for the non-geographical [countryCallingCode], or null if it is not one. */
    internal fun getMetadataForNonGeographicalRegion(countryCallingCode: Int): PhoneMetadata? {
        if (countryCallingCode !in countryCodesForNonGeographicalRegion) return null
        return checkNotNull(metadataSource.forNonGeographicalRegion(countryCallingCode)) {
            "Missing metadata for country code $countryCallingCode"
        }
    }

    internal fun isNumberMatchingDesc(nationalNumber: String, numberDesc: PhoneNumberDesc): Boolean {
        // Possible lengths, where present, save matching the pattern. Where absent they are those
        // of the general description, which has been checked before any specific type.
        val actualLength = nationalNumber.length
        val possibleLengths = numberDesc.possibleLengths
        if (possibleLengths.isNotEmpty() && actualLength !in possibleLengths) return false
        return matchNationalNumber(nationalNumber, numberDesc, false)
    }

    /**
     * Returns whether [number] matches a valid pattern of its region. Validity says nothing
     * about whether the number is actually in use; that cannot be known from the number alone.
     */
    public fun isValidNumber(number: PhoneNumber): Boolean {
        val regionCode = getRegionCodeForNumber(number)
        return isValidNumberForRegion(number, regionCode)
    }

    /**
     * Returns whether [number] is valid for [regionCode] specifically. Useful where regions
     * share a country calling code: a number can be valid for the Isle of Man and not for Great
     * Britain although both use +44. A calling code that does not belong to the region makes the
     * number invalid.
     */
    public fun isValidNumberForRegion(number: PhoneNumber, regionCode: String?): Boolean {
        val countryCode = number.countryCode
        val metadata = getMetadataForRegionOrCallingCode(countryCode, regionCode)
        if (metadata == null ||
            (REGION_CODE_FOR_NON_GEO_ENTITY != regionCode && countryCode != getCountryCodeForValidRegion(regionCode))
        ) {
            // Either the region code is invalid, or the number's calling code is not the region's.
            return false
        }
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        return getNumberTypeHelper(nationalSignificantNumber, metadata) != PhoneNumberType.UNKNOWN
    }

    /**
     * Returns the region [number] is from, or null if its country calling code is unknown or,
     * for a calling code shared by several regions, the number matches none of them. Returns
     * [REGION_CODE_FOR_NON_GEO_ENTITY] for numbers of non-geographical entities.
     */
    public fun getRegionCodeForNumber(number: PhoneNumber): String? {
        val regions = countryCallingCodeToRegionCodeMap[number.countryCode] ?: return null
        return if (regions.size == 1) regions[0] else getRegionCodeForNumberFromRegionList(number, regions)
    }

    private fun getRegionCodeForNumberFromRegionList(number: PhoneNumber, regionCodes: List<String>): String? {
        val nationalNumber = getNationalSignificantNumber(number)
        for (regionCode in regionCodes) {
            // Leading digits decide where present; otherwise the number is validated in full.
            val metadata = checkNotNull(getMetadataForRegion(regionCode))
            if (metadata.hasLeadingDigits) {
                if (metadata.leadingDigitsPattern.lookingAt(nationalNumber) != null) return regionCode
            } else if (getNumberTypeHelper(nationalNumber, metadata) != PhoneNumberType.UNKNOWN) {
                return regionCode
            }
        }
        return null
    }

    /**
     * Returns the region code for [countryCallingCode], or null if the calling code is unknown.
     * Where several regions share the code, the main one is returned (US for 1). Returns
     * [REGION_CODE_FOR_NON_GEO_ENTITY] for non-geographical calling codes.
     */
    public fun getRegionCodeForCountryCode(countryCallingCode: Int): String? = countryCallingCodeToRegionCodeMap[countryCallingCode]?.get(0)

    // As upstream's getRegionCodeForCountryCode, which reports an unknown calling code as "ZZ".
    private fun getRegionCodeForCountryCodeOrUnknown(countryCallingCode: Int): String =
        getRegionCodeForCountryCode(countryCallingCode) ?: UNKNOWN_REGION

    /**
     * Returns every region that uses [countryCallingCode], main region first, or an empty list
     * if the calling code is unknown. Non-geographical calling codes yield
     * [REGION_CODE_FOR_NON_GEO_ENTITY] alone.
     */
    public fun getRegionCodesForCountryCode(countryCallingCode: Int): List<String> =
        countryCallingCodeToRegionCodeMap[countryCallingCode] ?: emptyList()

    /** Returns the country calling code of [regionCode], or null if the region is null or not supported. */
    public fun getCountryCodeForRegion(regionCode: String?): Int? {
        if (!isValidRegionCode(regionCode)) return null
        return getCountryCodeForValidRegion(regionCode)
    }

    /**
     * Returns the country calling code of [regionCode], which must be a supported region.
     *
     * @throws IllegalArgumentException if the region is not supported
     */
    internal fun getCountryCodeForValidRegion(regionCode: String?): Int {
        val metadata = getMetadataForRegion(regionCode) ?: throw IllegalArgumentException("Invalid region code: $regionCode")
        return metadata.countryCode
    }

    /**
     * Returns the national dialing prefix of [regionCode], such as `1` for the United States or
     * `0` for New Zealand, or null if the region is unknown or has none. Some prefixes contain a
     * `~`, meaning "wait for a dial tone"; [stripNonDigits] removes it.
     *
     * A national prefix is not always needed, and is not the same as what must be dialed to
     * call a number from within its region; format the number instead of adding the prefix
     * yourself.
     */
    public fun getNddPrefixForRegion(regionCode: String?, stripNonDigits: Boolean): String? {
        val metadata = getMetadataForRegion(regionCode) ?: return null
        var nationalPrefix = metadata.nationalPrefix
        if (nationalPrefix.isEmpty()) return null
        if (stripNonDigits) {
            // The tilde is the only non-digit used in national prefixes.
            nationalPrefix = nationalPrefix.replace("~", "")
        }
        return nationalPrefix
    }

    /** Returns whether [regionCode] belongs to the North American Numbering Plan (country calling code 1). */
    public fun isNANPACountry(regionCode: String?): Boolean = regionCode in nanpaRegions

    /**
     * Returns whether [number] is a valid vanity (alpha) number such as `800 MICROSOFT`: a
     * viable phone number with at least three letters, not counting any extension.
     */
    public fun isAlphaNumber(number: CharSequence): Boolean {
        if (number.length > MAX_INPUT_STRING_LENGTH) return false
        if (!isViablePhoneNumber(number)) return false
        val strippedNumber = StringBuilder(number)
        maybeStripExtension(strippedNumber)
        return hasAtLeastThreeAlphaChars(strippedNumber)
    }

    /**
     * Returns whether [number] is possible, judging by its length alone. Much quicker and more
     * lenient than [isValidNumber]. See [isPossibleNumberWithReason] for the reason behind a
     * negative answer.
     */
    public fun isPossibleNumber(number: PhoneNumber): Boolean {
        val result = isPossibleNumberWithReason(number)
        return result == ValidationResult.IS_POSSIBLE || result == ValidationResult.IS_POSSIBLE_LOCAL_ONLY
    }

    /** Returns whether [number] has a possible length for a number of the given [type]. */
    public fun isPossibleNumberForType(number: PhoneNumber, type: PhoneNumberType): Boolean {
        val result = isPossibleNumberForTypeWithReason(number, type)
        return result == ValidationResult.IS_POSSIBLE || result == ValidationResult.IS_POSSIBLE_LOCAL_ONLY
    }

    // Checks the length of number against the lengths recorded for type in metadata.
    private fun testNumberLength(
        number: CharSequence,
        metadata: PhoneMetadata,
        type: PhoneNumberType = PhoneNumberType.UNKNOWN,
    ): ValidationResult {
        val descForType = getNumberDescByType(metadata, type)
        // A type with the same lengths as the general description has none of its own; a type
        // with no numbers at all has the single length -1, which matches no real number.
        var possibleLengths = descForType.possibleLengths.ifEmpty { metadata.generalDesc.possibleLengths }
        var localLengths = descForType.possibleLengthsLocalOnly

        if (type == PhoneNumberType.FIXED_LINE_OR_MOBILE) {
            if (!descHasPossibleNumberData(getNumberDescByType(metadata, PhoneNumberType.FIXED_LINE))) {
                // No fixed-line data at all, as for some non-geographical entities: check mobile.
                return testNumberLength(number, metadata, PhoneNumberType.MOBILE)
            } else {
                val mobileDesc = getNumberDescByType(metadata, PhoneNumberType.MOBILE)
                if (descHasPossibleNumberData(mobileDesc)) {
                    // Merge in the mobile lengths, which, if empty, are again those of the general
                    // description. Duplicates do no harm.
                    possibleLengths = (possibleLengths + mobileDesc.possibleLengths.ifEmpty { metadata.generalDesc.possibleLengths }).sorted()
                    localLengths = if (localLengths.isEmpty()) {
                        mobileDesc.possibleLengthsLocalOnly
                    } else {
                        (localLengths + mobileDesc.possibleLengthsLocalOnly).sorted()
                    }
                }
            }
        }

        // A type that is not supported at all.
        if (possibleLengths[0] == -1) return ValidationResult.INVALID_LENGTH

        val actualLength = number.length
        // Possible lengths and local-only lengths never overlap; that is checked when the
        // metadata is built.
        if (actualLength in localLengths) return ValidationResult.IS_POSSIBLE_LOCAL_ONLY

        val minimumLength = possibleLengths[0]
        if (minimumLength == actualLength) {
            return ValidationResult.IS_POSSIBLE
        } else if (minimumLength > actualLength) {
            return ValidationResult.TOO_SHORT
        } else if (possibleLengths[possibleLengths.size - 1] < actualLength) {
            return ValidationResult.TOO_LONG
        }
        // The first element has been checked already.
        return if (actualLength in possibleLengths.subList(1, possibleLengths.size)) {
            ValidationResult.IS_POSSIBLE
        } else {
            ValidationResult.INVALID_LENGTH
        }
    }

    /**
     * Checks whether [number] is possible, judging by its length alone, and says why if it is
     * not.
     *
     * - [ValidationResult.IS_POSSIBLE_LOCAL_ONLY] means the number can be dialed within an area
     *   but lacks the area code needed from elsewhere.
     * - For calling codes shared by several regions, the lengths of the main region are used.
     * - [ValidationResult.INVALID_LENGTH] means the length lies between the shortest and the
     *   longest possible length without being one itself.
     */
    public fun isPossibleNumberWithReason(number: PhoneNumber): ValidationResult =
        isPossibleNumberForTypeWithReason(number, PhoneNumberType.UNKNOWN)

    /**
     * Checks whether [number] has a possible length for a number of the given [type], and says
     * why if it does not. [PhoneNumberType.UNKNOWN] checks against all types;
     * [PhoneNumberType.FIXED_LINE_OR_MOBILE] accepts the lengths of both. If the region has no
     * numbers of [type] at all, the result is [ValidationResult.INVALID_LENGTH].
     */
    public fun isPossibleNumberForTypeWithReason(number: PhoneNumber, type: PhoneNumberType): ValidationResult {
        val nationalNumber = getNationalSignificantNumber(number)
        val countryCode = number.countryCode
        // For calling codes shared by several regions, the main region's rules are used, since
        // the region of a number that is possible but not valid cannot be determined. Where
        // lengths differ between such regions (calling code 290), the main region lists them all.
        if (!hasValidCountryCallingCode(countryCode)) return ValidationResult.INVALID_COUNTRY_CODE
        val regionCode = getRegionCodeForCountryCodeOrUnknown(countryCode)
        val metadata = checkNotNull(getMetadataForRegionOrCallingCode(countryCode, regionCode))
        return testNumberLength(nationalNumber, metadata, type)
    }

    /**
     * Parses [number] as dialed from [regionDialingFrom] and returns whether the result is
     * possible. Returns false if the text cannot be parsed. [regionDialingFrom] may be null if
     * the number is written in international format, starting with a plus sign.
     */
    public fun isPossibleNumber(number: CharSequence, regionDialingFrom: String?): Boolean =
        try {
            isPossibleNumber(parse(number, regionDialingFrom))
        } catch (e: NumberParseException) {
            false
        }

    /**
     * Tries to make [number] valid by dropping digits from its end. Returns the number
     * unchanged if it is valid already, the shortened number once it is valid, or null if no
     * valid number was found.
     */
    public fun truncateTooLongNumber(number: PhoneNumber): PhoneNumber? {
        if (isValidNumber(number)) return number
        var numberCopy = number
        var nationalNumber = number.nationalNumber
        do {
            nationalNumber /= 10
            numberCopy = numberCopy.copy(nationalNumber = nationalNumber)
            if (isPossibleNumberWithReason(numberCopy) == ValidationResult.TOO_SHORT || nationalNumber == 0L) return null
        } while (!isValidNumber(numberCopy))
        return numberCopy
    }

    /**
     * Extracts the country calling code from the start of [fullNumber], appends the rest to
     * [nationalNumber] and returns the code. The leading plus sign or international prefix must
     * have been removed already. Returns 0, leaving [nationalNumber] untouched, if [fullNumber]
     * does not start with a known country calling code.
     */
    internal fun extractCountryCode(fullNumber: CharSequence, nationalNumber: StringBuilder): Int {
        // Country calling codes do not begin with a '0'.
        if (fullNumber.isEmpty() || fullNumber[0] == '0') return 0
        val numberLength = fullNumber.length
        var i = 1
        while (i <= MAX_LENGTH_COUNTRY_CODE && i <= numberLength) {
            val potentialCountryCode = fullNumber.substring(0, i).toInt()
            if (potentialCountryCode in countryCallingCodeToRegionCodeMap) {
                nationalNumber.append(fullNumber.substring(i))
                return potentialCountryCode
            }
            i++
        }
        return 0
    }

    /**
     * Tries to extract a country calling code from [number], which has not been normalized.
     * Returns the code, or 0 if none was found, and records it on [phoneNumber].
     *
     * If the number starts with a plus sign or with the international prefix of
     * [defaultRegionMetadata], the calling code is read from what follows and failure to find
     * one is an error. Otherwise, if the number starts with the default region's own calling
     * code and stripping it turns a number that was not valid into one that is, or the number
     * was too long, the calling code is taken to have been written without a plus sign. In both
     * cases the rest of the number, normalized, is appended to [nationalNumber]; if no calling
     * code is found, [nationalNumber] is left untouched. With [keepRawInput] the source of the
     * calling code is recorded on [phoneNumber] too.
     *
     * @throws NumberParseException if the number has an international prefix or plus sign but
     *   too few digits follow it, or they do not start with a known country calling code
     */
    internal fun maybeExtractCountryCode(
        number: CharSequence,
        defaultRegionMetadata: PhoneMetadata?,
        nationalNumber: StringBuilder,
        keepRawInput: Boolean,
        phoneNumber: PhoneNumberBuilder,
    ): Int {
        if (number.isEmpty()) return 0
        val fullNumber = StringBuilder(number)
        val possibleCountryIddPattern = defaultRegionMetadata?.internationalPrefixPattern ?: NON_MATCHING_IDD_PATTERN

        val countryCodeSource = maybeStripInternationalPrefixAndNormalize(fullNumber, possibleCountryIddPattern)
        if (keepRawInput) phoneNumber.countryCodeSource = countryCodeSource
        if (countryCodeSource != CountryCodeSource.FROM_DEFAULT_COUNTRY) {
            if (fullNumber.length <= MIN_LENGTH_FOR_NSN) {
                throw NumberParseException(
                    NumberParseException.ErrorType.TOO_SHORT_AFTER_IDD,
                    "Phone number had an IDD, but after this was not long enough to be a viable phone number.",
                )
            }
            val potentialCountryCode = extractCountryCode(fullNumber, nationalNumber)
            if (potentialCountryCode != 0) {
                phoneNumber.countryCode = potentialCountryCode
                return potentialCountryCode
            }
            // A country calling code that is not known, or does not exist.
            throw NumberParseException(
                NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                "Country calling code supplied was not recognized.",
            )
        } else if (defaultRegionMetadata != null) {
            // If the number starts with the default region's calling code, strip it and compare
            // the number before and after.
            val defaultCountryCode = defaultRegionMetadata.countryCode
            val defaultCountryCodeString = defaultCountryCode.toString()
            val normalizedNumber = fullNumber.toString()
            if (normalizedNumber.startsWith(defaultCountryCodeString)) {
                val potentialNationalNumber = StringBuilder(normalizedNumber.substring(defaultCountryCodeString.length))
                val generalDesc = defaultRegionMetadata.generalDesc
                maybeStripNationalPrefixAndCarrierCode(potentialNationalNumber, defaultRegionMetadata, null)
                // If the number was not valid before but is now, or was too long before, the
                // number without the calling code is the better result.
                if ((
                        !matchNationalNumber(fullNumber, generalDesc, false) &&
                            matchNationalNumber(potentialNationalNumber, generalDesc, false)
                        ) || testNumberLength(fullNumber, defaultRegionMetadata) == ValidationResult.TOO_LONG
                ) {
                    nationalNumber.append(potentialNationalNumber)
                    if (keepRawInput) phoneNumber.countryCodeSource = CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN
                    phoneNumber.countryCode = defaultCountryCode
                    return defaultCountryCode
                }
            }
        }
        // No country calling code present.
        phoneNumber.countryCode = 0
        return 0
    }

    // Strips the international prefix matched by iddPattern from the start of number, unless the
    // first digit after it is a 0, since country calling codes cannot begin with 0.
    private fun parsePrefixAsIdd(iddPattern: Pattern, number: StringBuilder): Boolean {
        val text = number.toString()
        val matchEnd = (iddPattern.lookingAt(text) ?: return false).end
        for (index in matchEnd until text.length) {
            val digit = UnicodeDigits.digitValue(text[index])
            if (digit == -1) continue
            if (digit == 0) return false
            break
        }
        number.deleteRange(0, matchEnd)
        return true
    }

    /**
     * Strips any international prefix (a plus sign, or the prefix matched by
     * [possibleIddPrefix]) from the start of [number] and normalizes what is left, in place.
     * Returns how the number was written: with a plus sign, with an international prefix, or
     * with neither.
     */
    internal fun maybeStripInternationalPrefixAndNormalize(number: StringBuilder, possibleIddPrefix: String): CountryCodeSource =
        maybeStripInternationalPrefixAndNormalize(number, Pattern.compile(possibleIddPrefix))

    private fun maybeStripInternationalPrefixAndNormalize(number: StringBuilder, iddPattern: Pattern): CountryCodeSource {
        if (number.isEmpty()) return CountryCodeSource.FROM_DEFAULT_COUNTRY
        val plusChars = PLUS_CHARS_PATTERN.lookingAt(number.toString())
        if (plusChars != null) {
            number.deleteRange(0, plusChars.end)
            // With the plus sign consumed, the rest can be normalized.
            normalize(number)
            return CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN
        }
        normalize(number)
        return if (parsePrefixAsIdd(iddPattern, number)) {
            CountryCodeSource.FROM_NUMBER_WITH_IDD
        } else {
            CountryCodeSource.FROM_DEFAULT_COUNTRY
        }
    }

    /**
     * Strips any national prefix (such as 0 or 1) from the start of [number], in place, along
     * with any carrier code, which is appended to [carrierCode] if that is not null. [number]
     * must be normalized. Nothing is stripped if the number is viable as it is and would not be
     * afterwards. Returns whether a national prefix or carrier code (or both) was stripped.
     */
    internal fun maybeStripNationalPrefixAndCarrierCode(
        number: StringBuilder,
        metadata: PhoneMetadata,
        carrierCode: StringBuilder?,
    ): Boolean {
        val numberLength = number.length
        val possibleNationalPrefix = metadata.nationalPrefixForParsing
        if (numberLength == 0 || possibleNationalPrefix.isEmpty()) return false
        val numberText = number.toString()
        val prefixPattern = metadata.nationalPrefixForParsingPattern
        val prefixMatcher = prefixPattern.lookingAt(numberText) ?: return false

        val generalDesc = metadata.generalDesc
        val isViableOriginalNumber = matchNationalNumber(numberText, generalDesc, false)
        // If the last group captured nothing, no transformation is needed and the national
        // prefix is simply removed.
        val numOfGroups = prefixMatcher.groupCount
        val transformRule = metadata.nationalPrefixTransformRule
        if (transformRule.isEmpty() || prefixMatcher.group(numOfGroups) == null) {
            // If the original number was viable and the resulting number is not, keep it.
            if (isViableOriginalNumber && !matchNationalNumber(numberText.substring(prefixMatcher.end), generalDesc, false)) {
                return false
            }
            if (carrierCode != null && numOfGroups > 0 && prefixMatcher.group(numOfGroups) != null) {
                carrierCode.append(prefixMatcher.group(1))
            }
            number.deleteRange(0, prefixMatcher.end)
            return true
        } else {
            // Check that the transformed number is still viable before committing to it.
            val transformedNumber = prefixPattern.replaceFirst(numberText, transformRule)
            if (isViableOriginalNumber && !matchNationalNumber(transformedNumber, generalDesc, false)) return false
            if (carrierCode != null && numOfGroups > 1) carrierCode.append(prefixMatcher.group(1))
            number.clear()
            number.append(transformedNumber)
            return true
        }
    }

    /**
     * Strips any extension (as in `+1 650 253 0000 ext. 123`) from the end of [number], in
     * place, and returns it. Returns an empty string, leaving [number] untouched, if there is
     * none or what precedes it is not a viable phone number.
     */
    internal fun maybeStripExtension(number: StringBuilder): String {
        val text = number.toString()
        val m = EXTN_PATTERN.find(text) ?: return ""
        if (!isViablePhoneNumber(text.substring(0, m.start))) return ""
        // Each way of writing an extension captures its digits in a group of its own.
        for (i in 1..m.groupCount) {
            val extension = m.group(i)
            if (extension != null) {
                number.deleteRange(m.start, number.length)
                return extension
            }
        }
        return ""
    }

    // The region must be supported, or the number must start with a plus sign so that its
    // region can be worked out.
    private fun checkRegionForParsing(numberToParse: CharSequence, defaultRegion: String?): Boolean {
        if (!isValidRegionCode(defaultRegion)) {
            if (numberToParse.isEmpty() || PLUS_CHARS_PATTERN.lookingAt(numberToParse.toString()) == null) return false
        }
        return true
    }

    /**
     * Parses text into a [PhoneNumber].
     *
     * The text may be in national or international format, with punctuation, an extension,
     * letters (vanity numbers) or as an RFC 3966 `tel:` URI. Text before the number and
     * punctuation after it are ignored. The result is not validated; see [isValidNumber] and
     * [isPossibleNumber].
     *
     * @param numberToParse the text to parse
     * @param defaultRegion the region the number is expected to be from, used only if the number
     *   is not written in international format. It may be null if the number starts with a
     *   plus sign.
     * @param keepRawInput whether to record the text itself, how the country calling code was
     *   determined and any carrier code that was dialed in [PhoneNumber.rawInput],
     *   [PhoneNumber.countryCodeSource] and [PhoneNumber.preferredDomesticCarrierCode]
     * @throws NumberParseException if the text is not a viable phone number, is too long or too
     *   short, or no region was given for a number without a country calling code
     */
    public fun parse(numberToParse: CharSequence, defaultRegion: String? = null, keepRawInput: Boolean = false): PhoneNumber =
        parseHelper(numberToParse, defaultRegion, keepRawInput, true)

    /**
     * Parses text into a [PhoneNumber] as [parse] does, reporting failure as a
     * [ParseResult.Failure] rather than an exception.
     */
    public fun tryParse(numberToParse: CharSequence, defaultRegion: String? = null, keepRawInput: Boolean = false): ParseResult =
        try {
            ParseResult.Success(parseHelper(numberToParse, defaultRegion, keepRawInput, true))
        } catch (e: NumberParseException) {
            ParseResult.Failure(e.errorType, e.message.orEmpty())
        }

    // With checkRegion false, a number without a country calling code and without a default
    // region is accepted and gets country code 0. Used when comparing numbers.
    private fun parseHelper(
        numberToParse: CharSequence,
        defaultRegion: String?,
        keepRawInput: Boolean,
        checkRegion: Boolean,
    ): PhoneNumber {
        if (numberToParse.length > MAX_INPUT_STRING_LENGTH) {
            throw NumberParseException(NumberParseException.ErrorType.TOO_LONG, "The string supplied was too long to parse.")
        }

        val nationalNumber = StringBuilder()
        val numberBeingParsed = numberToParse.toString()
        buildNationalNumberForParsing(numberBeingParsed, nationalNumber)

        if (!isViablePhoneNumber(nationalNumber)) {
            throw NumberParseException(
                NumberParseException.ErrorType.NOT_A_NUMBER,
                "The string supplied did not seem to be a phone number.",
            )
        }

        if (checkRegion && !checkRegionForParsing(nationalNumber, defaultRegion)) {
            throw NumberParseException(NumberParseException.ErrorType.INVALID_COUNTRY_CODE, "Missing or invalid default region.")
        }

        val phoneNumber = PhoneNumberBuilder()
        if (keepRawInput) phoneNumber.rawInput = numberBeingParsed
        // The extension is parsed first: it needs no region data, and the number must not have
        // been normalized yet.
        val extension = maybeStripExtension(nationalNumber)
        if (extension.isNotEmpty()) phoneNumber.extension = extension

        var regionMetadata = getMetadataForRegion(defaultRegion)
        // Find out whether the number is in international format, and so whether it is from
        // the default region.
        var normalizedNationalNumber = StringBuilder()
        var countryCode: Int
        try {
            countryCode = maybeExtractCountryCode(nationalNumber, regionMetadata, normalizedNationalNumber, keepRawInput, phoneNumber)
        } catch (e: NumberParseException) {
            val plusChars = PLUS_CHARS_PATTERN.lookingAt(nationalNumber.toString())
            if (e.errorType == NumberParseException.ErrorType.INVALID_COUNTRY_CODE && plusChars != null) {
                // Strip the plus sign and try again.
                countryCode = maybeExtractCountryCode(
                    nationalNumber.substring(plusChars.end),
                    regionMetadata,
                    normalizedNationalNumber,
                    keepRawInput,
                    phoneNumber,
                )
                if (countryCode == 0) {
                    throw NumberParseException(
                        NumberParseException.ErrorType.INVALID_COUNTRY_CODE,
                        "Could not interpret numbers after plus-sign.",
                    )
                }
            } else {
                throw e
            }
        }
        if (countryCode != 0) {
            val phoneNumberRegion = getRegionCodeForCountryCodeOrUnknown(countryCode)
            if (phoneNumberRegion != defaultRegion) {
                regionMetadata = getMetadataForRegionOrCallingCode(countryCode, phoneNumberRegion)
            }
        } else {
            // No country calling code was found, so the region supplied is used and the national
            // number is the normalized form of the text.
            normalizedNationalNumber.append(normalize(nationalNumber))
            if (defaultRegion != null) {
                countryCode = checkNotNull(regionMetadata).countryCode
                phoneNumber.countryCode = countryCode
            } else if (keepRawInput) {
                phoneNumber.countryCodeSource = null
            }
        }
        if (normalizedNationalNumber.length < MIN_LENGTH_FOR_NSN) {
            throw NumberParseException(
                NumberParseException.ErrorType.TOO_SHORT_NSN,
                "The string supplied is too short to be a phone number.",
            )
        }
        if (regionMetadata != null) {
            val carrierCode = StringBuilder()
            val potentialNationalNumber = StringBuilder(normalizedNationalNumber)
            maybeStripNationalPrefixAndCarrierCode(potentialNationalNumber, regionMetadata, carrierCode)
            // The number left after stripping must be long enough to be possible for the region;
            // otherwise nothing is stripped, since the original could be a valid short number.
            val validationResult = testNumberLength(potentialNationalNumber, regionMetadata)
            if (validationResult != ValidationResult.TOO_SHORT &&
                validationResult != ValidationResult.IS_POSSIBLE_LOCAL_ONLY &&
                validationResult != ValidationResult.INVALID_LENGTH
            ) {
                normalizedNationalNumber = potentialNationalNumber
                if (keepRawInput && carrierCode.isNotEmpty()) {
                    phoneNumber.preferredDomesticCarrierCode = carrierCode.toString()
                }
            }
        }
        val lengthOfNationalNumber = normalizedNationalNumber.length
        if (lengthOfNationalNumber < MIN_LENGTH_FOR_NSN) {
            throw NumberParseException(
                NumberParseException.ErrorType.TOO_SHORT_NSN,
                "The string supplied is too short to be a phone number.",
            )
        }
        if (lengthOfNationalNumber > MAX_LENGTH_FOR_NSN) {
            throw NumberParseException(
                NumberParseException.ErrorType.TOO_LONG,
                "The string supplied is too long to be a phone number.",
            )
        }
        setItalianLeadingZerosForPhoneNumber(normalizedNationalNumber, phoneNumber)
        phoneNumber.nationalNumber = normalizedNationalNumber.toString().toLong()
        return phoneNumber.build()
    }

    // Returns the value of the phone-context parameter: null if the parameter is absent, empty
    // if it has no value.
    private fun extractPhoneContext(numberToExtractFrom: String, indexOfPhoneContext: Int): String? {
        if (indexOfPhoneContext == -1) return null
        val phoneContextStart = indexOfPhoneContext + RFC3966_PHONE_CONTEXT.length
        if (phoneContextStart >= numberToExtractFrom.length) return ""
        val phoneContextEnd = numberToExtractFrom.indexOf(';', phoneContextStart)
        return if (phoneContextEnd != -1) {
            numberToExtractFrom.substring(phoneContextStart, phoneContextEnd)
        } else {
            numberToExtractFrom.substring(phoneContextStart)
        }
    }

    // A phone-context, where present, must be global-number-digits or a domain name.
    private fun isPhoneContextValid(phoneContext: String?): Boolean {
        if (phoneContext == null) return true
        if (phoneContext.isEmpty()) return false
        return RFC3966_GLOBAL_NUMBER_DIGITS_PATTERN.matches(phoneContext) || RFC3966_DOMAINNAME_PATTERN.matches(phoneContext)
    }

    // Converts numberToParse to a form that can be parsed and writes it to nationalNumber. An
    // RFC 3966 phone-context holding a number prefix is put in front of the number.
    private fun buildNationalNumberForParsing(numberToParse: String, nationalNumber: StringBuilder) {
        val indexOfPhoneContext = numberToParse.indexOf(RFC3966_PHONE_CONTEXT)

        val phoneContext = extractPhoneContext(numberToParse, indexOfPhoneContext)
        if (!isPhoneContextValid(phoneContext)) {
            throw NumberParseException(NumberParseException.ErrorType.NOT_A_NUMBER, "The phone-context value is invalid.")
        }
        if (phoneContext != null) {
            // A phone context holding a number prefix is kept; a domain is ignored. Parameters
            // after the phone context do not matter for parsing and are dropped.
            if (phoneContext[0] == PLUS_SIGN) nationalNumber.append(phoneContext)

            // Append everything between the "tel:" prefix, which is sometimes missing, and the
            // phone-context: the national number, and possibly an extension or ISDN subaddress.
            val indexOfRfc3966Prefix = numberToParse.indexOf(RFC3966_PREFIX)
            val indexOfNationalNumber = if (indexOfRfc3966Prefix >= 0) indexOfRfc3966Prefix + RFC3966_PREFIX.length else 0
            nationalNumber.append(numberToParse.substring(indexOfNationalNumber, indexOfPhoneContext))
        } else {
            // Strip leading characters that cannot start a phone number.
            nationalNumber.append(extractPossibleNumber(numberToParse))
        }

        // Delete the ISDN subaddress and everything after it. RFC 3966 does not allow an
        // extension together with one.
        val indexOfIsdn = nationalNumber.indexOf(RFC3966_ISDN_SUBADDRESS)
        if (indexOfIsdn > 0) nationalNumber.deleteRange(indexOfIsdn, nationalNumber.length)
        // Other parameters, when neither phone context nor ISDN subaddress is present, are left
        // in place: there is no strong evidence that the text is RFC 3966 at all.
    }

    /**
     * Compares two numbers and says how well they match.
     *
     * - [MatchType.EXACT_MATCH]: country calling code, national significant number and extension
     *   are all the same.
     * - [MatchType.NSN_MATCH]: the national significant numbers and extensions are the same, and
     *   at least one number has no country calling code.
     * - [MatchType.SHORT_NSN_MATCH]: one national significant number is a suffix of the other (or
     *   they differ only in a leading zero), and the calling codes do not conflict.
     * - [MatchType.NO_MATCH] otherwise, including when both have extensions and they differ.
     *
     * For example, `+1 345 657 1234` and `657 1234` are a short match, and `+1 345 657 1234` and
     * `345 657` are no match.
     */
    public fun isNumberMatch(firstNumberIn: PhoneNumber, secondNumberIn: PhoneNumber): MatchType {
        var firstNumber = copyCoreFieldsOnly(firstNumberIn)
        val secondNumber = copyCoreFieldsOnly(secondNumberIn)
        // Early exit if both have extensions and these differ.
        if (firstNumber.extension != null && secondNumber.extension != null && firstNumber.extension != secondNumber.extension) {
            return MatchType.NO_MATCH
        }
        val firstNumberCountryCode = firstNumber.countryCode
        val secondNumberCountryCode = secondNumber.countryCode
        // Both have a country calling code.
        if (firstNumberCountryCode != 0 && secondNumberCountryCode != 0) {
            if (firstNumber == secondNumber) {
                return MatchType.EXACT_MATCH
            } else if (firstNumberCountryCode == secondNumberCountryCode && isNationalNumberSuffixOfTheOther(firstNumber, secondNumber)) {
                // The difference lies in an Italian leading zero, an extension, or one national
                // number being a shorter variant of the other.
                return MatchType.SHORT_NSN_MATCH
            }
            return MatchType.NO_MATCH
        }
        // One or both have no country calling code. Make them equal to simplify comparison.
        firstNumber = firstNumber.copy(countryCode = secondNumberCountryCode)
        if (firstNumber == secondNumber) return MatchType.NSN_MATCH
        if (isNationalNumberSuffixOfTheOther(firstNumber, secondNumber)) return MatchType.SHORT_NSN_MATCH
        return MatchType.NO_MATCH
    }

    /**
     * Compares two numbers given as text; see the overload taking two [PhoneNumber]s. Returns
     * [MatchType.NOT_A_NUMBER] if either text is not a viable phone number.
     */
    public fun isNumberMatch(firstNumber: CharSequence, secondNumber: CharSequence): MatchType {
        try {
            val firstNumberAsProto = parse(firstNumber, UNKNOWN_REGION)
            return isNumberMatch(firstNumberAsProto, secondNumber)
        } catch (e: NumberParseException) {
            if (e.errorType == NumberParseException.ErrorType.INVALID_COUNTRY_CODE) {
                try {
                    val secondNumberAsProto = parse(secondNumber, UNKNOWN_REGION)
                    return isNumberMatch(secondNumberAsProto, firstNumber)
                } catch (e2: NumberParseException) {
                    if (e2.errorType == NumberParseException.ErrorType.INVALID_COUNTRY_CODE) {
                        try {
                            val firstNumberProto = parseHelper(firstNumber, null, false, false)
                            val secondNumberProto = parseHelper(secondNumber, null, false, false)
                            return isNumberMatch(firstNumberProto, secondNumberProto)
                        } catch (e3: NumberParseException) {
                            // Fall through and return NOT_A_NUMBER.
                        }
                    }
                }
            }
        }
        return MatchType.NOT_A_NUMBER
    }

    /**
     * Compares a number with one given as text; see the overload taking two [PhoneNumber]s.
     * Returns [MatchType.NOT_A_NUMBER] if the text is not a viable phone number.
     */
    public fun isNumberMatch(firstNumber: PhoneNumber, secondNumber: CharSequence): MatchType {
        // First see whether the second number has a country calling code of its own.
        try {
            val secondNumberAsProto = parse(secondNumber, UNKNOWN_REGION)
            return isNumberMatch(firstNumber, secondNumberAsProto)
        } catch (e: NumberParseException) {
            if (e.errorType == NumberParseException.ErrorType.INVALID_COUNTRY_CODE) {
                // The second number has no country calling code, so an exact match is no longer
                // possible. Parse it as if it were from the region of the first number, and turn
                // an exact match into a national significant number match.
                val firstNumberRegion = getRegionCodeForCountryCodeOrUnknown(firstNumber.countryCode)
                try {
                    if (firstNumberRegion != UNKNOWN_REGION) {
                        val secondNumberWithFirstNumberRegion = parse(secondNumber, firstNumberRegion)
                        val match = isNumberMatch(firstNumber, secondNumberWithFirstNumberRegion)
                        return if (match == MatchType.EXACT_MATCH) MatchType.NSN_MATCH else match
                    } else {
                        // The first number has no valid country calling code either, so the
                        // second is parsed without one.
                        val secondNumberProto = parseHelper(secondNumber, null, false, false)
                        return isNumberMatch(firstNumber, secondNumberProto)
                    }
                } catch (e2: NumberParseException) {
                    // Fall through and return NOT_A_NUMBER.
                }
            }
        }
        return MatchType.NOT_A_NUMBER
    }

    /**
     * Finds the phone numbers in [text]. Matches are produced lazily, in the order they appear:
     * the text is only scanned as far as the returned sequence is consumed, and each iteration of
     * the sequence starts a new scan.
     *
     * @param text the text to search
     * @param defaultRegion the region numbers are expected to be from, used only for numbers not
     *   written in international format. It may be null if only numbers with a leading plus sign
     *   are expected.
     * @param leniency how strictly candidates are checked before being reported
     * @param maxTries the number of invalid candidates to try before giving up on the text, which
     *   bounds the work done on text with many false positives. Valid numbers do not count
     *   towards it.
     * @throws IllegalArgumentException when the sequence is iterated, if [maxTries] is negative
     */
    public fun findNumbers(
        text: CharSequence,
        defaultRegion: String?,
        leniency: Leniency = Leniency.VALID,
        maxTries: Long = Long.MAX_VALUE,
    ): Sequence<PhoneNumberMatch> = Sequence { PhoneNumberMatcher(this, text, defaultRegion, leniency, maxTries) }

    /**
     * Returns whether [number] can be dialed from outside its region. Numbers of
     * non-geographical entities and numbers with an unknown region always can.
     */
    public fun canBeInternationallyDialed(number: PhoneNumber): Boolean {
        val metadata = getMetadataForRegion(getRegionCodeForNumber(number)) ?: return true
        val nationalSignificantNumber = getNationalSignificantNumber(number)
        return !isNumberMatchingDesc(nationalSignificantNumber, metadata.noInternationalDialing)
    }

    /**
     * Returns whether [regionCode] supports mobile number portability, in which case the carrier
     * a mobile number was first assigned to says little about its current one. False for an
     * unknown region.
     */
    public fun isMobileNumberPortableRegion(regionCode: String?): Boolean =
        getMetadataForRegion(regionCode)?.mobileNumberPortableRegion ?: false

    /**
     * Returns a new [AsYouTypeFormatter] for [regionCode], the region where the phone number is
     * being entered, which formats phone numbers of that region as they are typed. With an
     * unsupported region code, only numbers entered with a leading plus sign are formatted.
     */
    public fun getAsYouTypeFormatter(regionCode: String): AsYouTypeFormatter = AsYouTypeFormatter(this, regionCode)
}

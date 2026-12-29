/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.CountryCodeSource
import net.momsplate.kmpphonenumber.Leniency
import net.momsplate.kmpphonenumber.MatchType
import net.momsplate.kmpphonenumber.NumberFormat
import net.momsplate.kmpphonenumber.NumberParseException
import net.momsplate.kmpphonenumber.PhoneNumber
import net.momsplate.kmpphonenumber.PhoneNumberFormat
import net.momsplate.kmpphonenumber.PhoneNumberMatch
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.internal.regex.Pattern

/**
 * Checks whether the groups of digits found in a candidate match expectations.
 *
 * Receives the number found when parsing, the candidate normalized to ASCII digits with its
 * other characters retained, and the groups of digits expected from formatting the number.
 */
internal fun interface NumberGroupingChecker {
    fun checkGroups(
        util: PhoneNumberUtil,
        number: PhoneNumber,
        normalizedCandidate: StringBuilder,
        expectedNumberGroups: List<String>,
    ): Boolean
}

/** Returns true if [number], found as [candidate] in text, is acceptable at this leniency. */
internal fun Leniency.verify(
    number: PhoneNumber,
    candidate: CharSequence,
    util: PhoneNumberUtil,
    matcher: PhoneNumberMatcher,
): Boolean = when (this) {
    Leniency.POSSIBLE -> util.isPossibleNumber(number)
    Leniency.VALID ->
        util.isValidNumber(number) &&
            PhoneNumberMatcher.containsOnlyValidXChars(number, candidate.toString(), util) &&
            PhoneNumberMatcher.isNationalPrefixPresentIfRequired(number, util)
    Leniency.STRICT_GROUPING ->
        verifyGrouping(number, candidate, util, matcher, PhoneNumberMatcher::allNumberGroupsRemainGrouped)
    Leniency.EXACT_GROUPING ->
        verifyGrouping(number, candidate, util, matcher, PhoneNumberMatcher::allNumberGroupsAreExactlyPresent)
}

private fun verifyGrouping(
    number: PhoneNumber,
    candidate: CharSequence,
    util: PhoneNumberUtil,
    matcher: PhoneNumberMatcher,
    checker: NumberGroupingChecker,
): Boolean {
    val candidateString = candidate.toString()
    if (!util.isValidNumber(number) ||
        !PhoneNumberMatcher.containsOnlyValidXChars(number, candidateString, util) ||
        PhoneNumberMatcher.containsMoreThanOneSlashInNationalNumber(number, candidateString) ||
        !PhoneNumberMatcher.isNationalPrefixPresentIfRequired(number, util)
    ) {
        return false
    }
    return matcher.checkNumberGroupingIsValid(number, candidate, util, checker)
}

/**
 * Finds and extracts telephone numbers from text. Created by [PhoneNumberUtil.findNumbers].
 *
 * Vanity numbers (numbers written with letters, such as `1-800-SIX-FLAGS`) are not found.
 *
 * An instance holds the state of one scan and is confined to a single thread.
 *
 * @param phoneUtil the phone number utility to parse and validate candidates with
 * @param text the text to search
 * @param preferredRegion the region to assume for numbers not written in international format;
 *   null or `ZZ` if only numbers with a leading plus sign should be considered
 * @param leniency how strictly candidates are checked
 * @param maxTries the number of invalid candidates to try before giving up on the text, which
 *   bounds the work done on text with many false positives; must not be negative
 */
internal class PhoneNumberMatcher(
    private val phoneUtil: PhoneNumberUtil,
    private val text: CharSequence,
    private val preferredRegion: String?,
    private val leniency: Leniency,
    private var maxTries: Long,
) : Iterator<PhoneNumberMatch> {
    private enum class State { NOT_READY, READY, DONE }

    private var state = State.NOT_READY

    /** The last successful match, null unless in [State.READY]. */
    private var lastMatch: PhoneNumberMatch? = null

    /** The next index to start searching at. Undefined in [State.DONE]. */
    private var searchIndex = 0

    init {
        require(maxTries >= 0) { "maxTries must be >= 0." }
    }

    /**
     * Finds the next phone number at or after [startIndex], or returns null if there is none or
     * the tries have run out.
     */
    private fun find(startIndex: Int): PhoneNumberMatch? {
        var index = startIndex
        while (maxTries > 0) {
            val found = PATTERN.find(text, index) ?: break
            val start = found.start
            // Check for extra numbers at the end.
            val candidate = trimAfterFirstMatch(PhoneNumberUtil.SECOND_NUMBER_START_PATTERN, text.subSequence(start, found.end))

            extractMatch(candidate, start)?.let { return it }

            index = start + candidate.length
            maxTries--
        }
        return null
    }

    /** Extracts a match from [candidate], which starts at [offset] within the text, or returns null. */
    private fun extractMatch(candidate: CharSequence, offset: Int): PhoneNumberMatch? {
        // Skip a match that is more likely to be a date.
        if (SLASH_SEPARATED_DATES.find(candidate) != null) return null

        // Skip potential time stamps.
        if (TIME_STAMPS.find(candidate) != null) {
            val followingStart = offset + candidate.length
            // The suffix pattern needs at most this many characters, so the rest of the text is
            // not copied.
            val followingEnd = minOf(text.length, followingStart + TIME_STAMPS_SUFFIX_LENGTH)
            if (TIME_STAMPS_SUFFIX.lookingAt(text.subSequence(followingStart, followingEnd)) != null) return null
        }

        // Try to come up with a valid match given the entire candidate. If that fails, there
        // might be a phone number within the candidate.
        return parseAndVerify(candidate, offset) ?: extractInnerMatch(candidate, offset)
    }

    /** Extracts a match from within [candidate] when the whole candidate does not qualify. */
    private fun extractInnerMatch(candidate: CharSequence, offset: Int): PhoneNumberMatch? {
        for (possibleInnerMatch in INNER_MATCHES) {
            var isFirstMatch = true
            for (groupMatch in possibleInnerMatch.findAll(candidate)) {
                if (maxTries <= 0) break
                if (isFirstMatch) {
                    // We should handle any group before this one too.
                    val group = trimUnwantedEndChars(candidate.subSequence(0, groupMatch.start))
                    parseAndVerify(group, offset)?.let { return it }
                    maxTries--
                    isFirstMatch = false
                }
                val captured = groupMatch.group(1).orEmpty()
                // In every inner pattern the capture group runs to the end of the match.
                val capturedStart = groupMatch.end - captured.length
                val group = trimUnwantedEndChars(captured)
                parseAndVerify(group, offset + capturedStart)?.let { return it }
                maxTries--
            }
        }
        return null
    }

    /**
     * Parses [candidate], which starts at [offset] within the text, and verifies it at the
     * requested leniency. Returns the match, or null if parsing or verification fails.
     */
    private fun parseAndVerify(candidate: CharSequence, offset: Int): PhoneNumberMatch? {
        try {
            // Check the candidate doesn't contain any formatting which would indicate that it
            // really isn't a phone number.
            if (!MATCHING_BRACKETS.matches(candidate) || PUB_PAGES.find(candidate) != null) return null

            // At VALID or stricter, also skip numbers surrounded by Latin alphabetic characters,
            // such as abc8005001234 or 8005001234def.
            if (leniency >= Leniency.VALID) {
                // If the candidate is not at the start of the text, and does not start with
                // phone-number punctuation, check the previous character.
                if (offset > 0 && LEAD_CLASS.lookingAt(candidate) == null) {
                    val previousChar = text[offset - 1]
                    if (isInvalidPunctuationSymbol(previousChar) || isLatinLetter(previousChar)) return null
                }
                val lastCharIndex = offset + candidate.length
                if (lastCharIndex < text.length) {
                    val nextChar = text[lastCharIndex]
                    if (isInvalidPunctuationSymbol(nextChar) || isLatinLetter(nextChar)) return null
                }
            }

            val number = phoneUtil.parse(candidate, preferredRegion, keepRawInput = true)

            if (leniency.verify(number, candidate, phoneUtil, this)) {
                // The number was parsed keeping the raw input, but the extra values are not
                // returned.
                val result = number.copy(countryCodeSource = null, rawInput = null, preferredDomesticCarrierCode = null)
                return PhoneNumberMatch(offset, candidate.toString(), result)
            }
        } catch (e: NumberParseException) {
            // Ignore and continue.
        }
        return null
    }

    fun checkNumberGroupingIsValid(
        number: PhoneNumber,
        candidate: CharSequence,
        util: PhoneNumberUtil,
        checker: NumberGroupingChecker,
    ): Boolean {
        val normalizedCandidate = PhoneNumberUtil.normalizeDigits(candidate, true)
        if (checker.checkGroups(util, number, normalizedCandidate, getNationalNumberGroups(util, number))) return true
        // If this didn't pass, see if there are any alternate formats that match, and try them
        // instead.
        val alternateFormats = util.metadataSource.alternateFormatsForCountry(number.countryCode) ?: return false
        val nationalSignificantNumber = util.getNationalSignificantNumber(number)
        for (alternateFormat in alternateFormats.numberFormats) {
            // There is only one leading digits pattern for alternate formats.
            val leadingDigits = alternateFormat.compiledLeadingDigitsPatterns.firstOrNull()
            if (leadingDigits != null && leadingDigits.lookingAt(nationalSignificantNumber) == null) continue
            val formattedNumberGroups = getNationalNumberGroups(util, number, alternateFormat)
            if (checker.checkGroups(util, number, normalizedCandidate, formattedNumberGroups)) return true
        }
        return false
    }

    override fun hasNext(): Boolean {
        if (state == State.NOT_READY) {
            val match = find(searchIndex)
            lastMatch = match
            if (match == null) {
                state = State.DONE
            } else {
                searchIndex = match.end
                state = State.READY
            }
        }
        return state == State.READY
    }

    override fun next(): PhoneNumberMatch {
        // Check the state and find the next match as a side effect if necessary.
        if (!hasNext()) throw NoSuchElementException()

        // Don't retain that memory any longer than necessary.
        val result = checkNotNull(lastMatch)
        lastMatch = null
        state = State.NOT_READY
        return result
    }

    companion object {
        private const val OPENING_PARENS = "(\\[\uFF08\uFF3B"
        private const val CLOSING_PARENS = ")\\]\uFF09\uFF3D"
        private const val NON_PARENS = "[^$OPENING_PARENS$CLOSING_PARENS]"

        /**
         * Character class contents for separator characters, standing in for `\p{Z}`: the space
         * separators, the line separator and the paragraph separator.
         */
        internal const val SEPARATOR_CLASS: String = " \u00A0\u1680\u2000-\u200A\u202F\u205F\u3000\u2028\u2029"
        private const val SEPARATOR = "[$SEPARATOR_CLASS]"
        private const val NON_SEPARATOR = "[^$SEPARATOR_CLASS]"

        /** Any character but a line terminator, which is what an unescaped `.` means upstream. */
        private const val ANY_CHAR = "[^\\n\\r\u0085\u2028\u2029]"

        /** White space as upstream's `\s` defines it. */
        private const val WHITE_SPACE = "[ \\t\\n\u000B\u000C\\r]"

        /** End of input; no candidate contains a line terminator, so this is upstream's `$`. */
        private const val END_OF_INPUT = "(?![\\s\\S])"

        /** Returns a regular expression quantifier with a lower and an upper limit. */
        private fun limit(lower: Int, upper: Int): String {
            require(lower >= 0 && upper > 0 && upper >= lower)
            return "{$lower,$upper}"
        }

        /**
         * Matches strings that look like publication pages, such as the "211-227 (2003)" of
         * "Chen Li. VLDB J. 12(3): 211-227 (2003).", which is not a telephone number.
         */
        internal val PUB_PAGES: Pattern = Pattern.compile("\\d{1,5}-+\\d{1,5}$WHITE_SPACE{0,4}\\(\\d{1,4}")

        /** Matches dates written with slashes, such as 3/10/2011, 31/10/96 or 08/31/95. */
        internal val SLASH_SEPARATED_DATES: Pattern =
            Pattern.compile("(?:(?:[0-3]?\\d/[01]?\\d)|(?:[01]?\\d/[0-3]?\\d))/(?:[12]\\d)?\\d{2}")

        /**
         * Matches time stamps such as "2012-01-02 08:00", without the trailing ":\d\d", which is
         * covered by [TIME_STAMPS_SUFFIX].
         */
        internal val TIME_STAMPS: Pattern = Pattern.compile("[12]\\d{3}[-/]?[01]\\d[-/]?[0-3]\\d +[0-2]\\d$END_OF_INPUT")
        internal val TIME_STAMPS_SUFFIX: Pattern = Pattern.compile(":[0-5]\\d")
        private const val TIME_STAMPS_SUFFIX_LENGTH = 3

        /**
         * Checks that brackets match. Opening brackets should be closed within a phone number,
         * and there should be something inside them. Having no brackets at all is also fine.
         *
         * An opening bracket at the beginning may not be closed, but subsequent ones should be.
         * The leading bracket may also have been dropped, so a closing bracket may come first.
         * The sets of brackets in a phone number are limited to four.
         */
        internal val MATCHING_BRACKETS: Pattern = Pattern.compile(
            "(?:[$OPENING_PARENS])?(?:$NON_PARENS+[$CLOSING_PARENS])?$NON_PARENS+" +
                "(?:[$OPENING_PARENS]$NON_PARENS+[$CLOSING_PARENS])${limit(0, 3)}$NON_PARENS*",
        )

        /**
         * Patterns used to extract phone numbers from a larger phone-number-like text, ordered by
         * specificity: white space comes last since it is frequently used within numbers, not
         * just to separate two of them. The patterns are separate so as not to break up the text
         * on more than one kind of symbol at a time. If one matches, the text up to the first
         * match is checked as well.
         */
        internal val INNER_MATCHES: List<Pattern> = listOf(
            // Breaks on the slash, e.g. "651-234-2345/332-445-1234".
            Pattern.compile("/+($ANY_CHAR*)"),
            // The bracket is inside the capturing group, since it is part of the phone number.
            // Matches text like "(650) 223 3345 (754) 223 3321".
            Pattern.compile("(\\([^(]*)"),
            // Breaks on a hyphen, e.g. "12345 - 332-445-1234 is my number." A space is required
            // on either side of the hyphen for it to be considered a separator.
            Pattern.compile("(?:$SEPARATOR-|-$SEPARATOR)$SEPARATOR*($ANY_CHAR+)"),
            // Various types of wide hyphens. No space is required here, since they may be used to
            // separate two numbers without spaces and are rarely seen within a number.
            Pattern.compile("[\u2012-\u2015\uFF0D]$SEPARATOR*($ANY_CHAR+)"),
            // Breaks on a full stop, e.g. "12345. 332-445-1234 is my number."
            Pattern.compile("\\.+$SEPARATOR*([^.]+)"),
            // Breaks on space, e.g. "3324451234 8002341234".
            Pattern.compile("$SEPARATOR+($NON_SEPARATOR+)"),
        )

        /** Punctuation that may be at the start of a phone number: brackets and plus signs. */
        internal val LEAD_CLASS: Pattern = Pattern.compile("[$OPENING_PARENS${PhoneNumberUtil.PLUS_CHARS}]")

        /**
         * The phone number pattern used by [find], similar to the pattern for viable phone
         * numbers, but:
         *
         * - all repetitions are bounded, to place an upper bound on the text matched: leading
         *   punctuation and plus signs, consecutive punctuation, and the number of digits;
         * - no white space is allowed at the start or end;
         * - no alpha digits (vanity numbers such as 1-800-SIX-FLAGS) are supported.
         */
        internal val PATTERN: Pattern = run {
            // Limit on the number of leading (plus) characters.
            val leadLimit = limit(0, 2)
            // Limit on the number of consecutive punctuation characters.
            val punctuationLimit = limit(0, 4)
            // The maximum number of digits allowed in a digit-separated block. As all digits may
            // be in a single block, this accommodates the entire national number and the
            // country calling code.
            val digitBlockLimit = PhoneNumberUtil.MAX_LENGTH_FOR_NSN + PhoneNumberUtil.MAX_LENGTH_COUNTRY_CODE
            // Limit on the number of blocks separated by punctuation. Some formats use spaces to
            // separate each digit.
            val blockLimit = limit(0, digitBlockLimit)

            // A punctuation sequence allowing white space.
            val punctuation = "[${PhoneNumberUtil.VALID_PUNCTUATION}]$punctuationLimit"
            // A digits block without punctuation.
            val digitSequence = "[${UnicodeDigits.regexClass}]${limit(1, digitBlockLimit)}"
            val leadClass = "[$OPENING_PARENS${PhoneNumberUtil.PLUS_CHARS}]"

            Pattern.compile(
                "(?:$leadClass$punctuation)$leadLimit$digitSequence(?:$punctuation$digitSequence)$blockLimit" +
                    "(?:${PhoneNumberUtil.EXTN_PATTERNS_FOR_MATCHING})?",
                PhoneNumberUtil.REGEX_FLAGS_IGNORE_CASE,
            )
        }

        /** Trims away any characters after the first match of [pattern] in [candidate]. */
        private fun trimAfterFirstMatch(pattern: Pattern, candidate: CharSequence): CharSequence {
            val trailingChars = pattern.find(candidate) ?: return candidate
            return candidate.subSequence(0, trailingChars.start)
        }

        private fun trimUnwantedEndChars(candidate: CharSequence): CharSequence {
            val index = PhoneNumberUtil.indexOfUnwantedEndChars(candidate)
            return if (index < 0) candidate else candidate.subSequence(0, index)
        }

        /** Splits around hyphens, dropping trailing empty strings but keeping a lone empty one. */
        private fun splitOnHyphens(text: String): List<String> {
            if ('-' !in text) return listOf(text)
            return text.split('-').dropLastWhile { it.isEmpty() }
        }

        /**
         * Returns whether [letter] is a Latin-script letter. Combining marks count as well, since
         * they are assumed to have been added to a preceding Latin character.
         */
        internal fun isLatinLetter(letter: Char): Boolean {
            // Combining marks are a subset of non-spacing marks.
            if (!letter.isLetter() && letter.category != CharCategory.NON_SPACING_MARK) return false
            return letter in '\u0000'..'\u024F' || // Basic Latin, Latin-1 Supplement, Latin Extended-A and -B
                letter in '\u0300'..'\u036F' || // Combining Diacritical Marks
                letter in '\u1E00'..'\u1EFF' // Latin Extended Additional
        }

        internal fun isInvalidPunctuationSymbol(character: Char): Boolean =
            character == '%' || character.category == CharCategory.CURRENCY_SYMBOL

        internal fun allNumberGroupsRemainGrouped(
            util: PhoneNumberUtil,
            number: PhoneNumber,
            normalizedCandidate: StringBuilder,
            formattedNumberGroups: List<String>,
        ): Boolean {
            var fromIndex = 0
            if (number.countryCodeSource != CountryCodeSource.FROM_DEFAULT_COUNTRY) {
                // First skip the country code if the normalized candidate contained it.
                val countryCode = number.countryCode.toString()
                val countryCodeIndex = normalizedCandidate.indexOf(countryCode)
                if (countryCodeIndex >= 0) fromIndex = countryCodeIndex + countryCode.length
            }
            // Check each group of consecutive digits are not broken into separate groupings in
            // the candidate.
            for ((i, group) in formattedNumberGroups.withIndex()) {
                // Fails if the candidate from fromIndex on doesn't contain the consecutive digits
                // of the group.
                fromIndex = normalizedCandidate.indexOf(group, fromIndex)
                if (fromIndex < 0) return false
                fromIndex += group.length
                if (i == 0 && fromIndex < normalizedCandidate.length) {
                    // We are at the position right after the NDC. The region is taken from the
                    // country calling code rather than the number itself, as there is no need to
                    // distinguish between regions sharing a calling code and this is faster.
                    val region = util.getRegionCodeForCountryCode(number.countryCode)
                    if (util.getNddPrefixForRegion(region, true) != null && UnicodeDigits.isDigit(normalizedCandidate[fromIndex])) {
                        // There is no formatting symbol after the NDC. In this case, the number
                        // is only accepted if there is no formatting symbol at all in it, except
                        // for extensions. This only matters for regions with national prefixes.
                        val nationalSignificantNumber = util.getNationalSignificantNumber(number)
                        return normalizedCandidate.substring(fromIndex - group.length).startsWith(nationalSignificantNumber)
                    }
                }
            }
            // Make sure the extension was not mistakenly used to match the last group of the
            // subscriber number. The extension cannot have formatting between digits.
            return normalizedCandidate.substring(fromIndex).contains(number.extension.orEmpty())
        }

        internal fun allNumberGroupsAreExactlyPresent(
            util: PhoneNumberUtil,
            number: PhoneNumber,
            normalizedCandidate: StringBuilder,
            formattedNumberGroups: List<String>,
        ): Boolean {
            val candidateGroups = PhoneNumberUtil.splitOnNonDigits(normalizedCandidate.toString())
            // Set this to the last group, skipping it if the number has an extension.
            var candidateNumberGroupIndex = if (number.extension != null) candidateGroups.size - 2 else candidateGroups.size - 1
            // First check if the national significant number is formatted as a block. It may be
            // present with a prefix such as a national prefix, or the country code itself, hence
            // contains rather than equals.
            if (candidateGroups.size == 1 ||
                candidateGroups[candidateNumberGroupIndex].contains(util.getNationalSignificantNumber(number))
            ) {
                return true
            }
            // Starting from the end, go through in reverse, excluding the first group, and check
            // the candidate and number groups are the same.
            var formattedNumberGroupIndex = formattedNumberGroups.size - 1
            while (formattedNumberGroupIndex > 0 && candidateNumberGroupIndex >= 0) {
                if (candidateGroups[candidateNumberGroupIndex] != formattedNumberGroups[formattedNumberGroupIndex]) return false
                formattedNumberGroupIndex--
                candidateNumberGroupIndex--
            }
            // Now check the first group. There may be a national prefix at the start, so only
            // check that the candidate group ends with the formatted number group.
            return candidateNumberGroupIndex >= 0 && candidateGroups[candidateNumberGroupIndex].endsWith(formattedNumberGroups[0])
        }

        /**
         * Returns the national number formatted without any national prefix, as the blocks of
         * digits that standard formatting groups together.
         */
        private fun getNationalNumberGroups(util: PhoneNumberUtil, number: PhoneNumber): List<String> {
            // This will be in the format +CC-DG1-DG2-DGX;ext=EXT where DG1..DGX are groups of
            // digits.
            val rfc3966Format = util.format(number, PhoneNumberFormat.RFC3966)
            // Remove the extension part before splitting into groups.
            var endIndex = rfc3966Format.indexOf(';')
            if (endIndex < 0) endIndex = rfc3966Format.length
            // The country calling code is followed by a '-'.
            val startIndex = rfc3966Format.indexOf('-') + 1
            return splitOnHyphens(rfc3966Format.substring(startIndex, endIndex))
        }

        /**
         * Returns the national number formatted without any national prefix, as the blocks of
         * digits that [formattingPattern] groups together.
         */
        private fun getNationalNumberGroups(util: PhoneNumberUtil, number: PhoneNumber, formattingPattern: NumberFormat): List<String> {
            val nationalSignificantNumber = util.getNationalSignificantNumber(number)
            return splitOnHyphens(util.formatNsnUsingPattern(nationalSignificantNumber, formattingPattern, PhoneNumberFormat.RFC3966))
        }

        internal fun containsMoreThanOneSlashInNationalNumber(number: PhoneNumber, candidate: String): Boolean {
            val firstSlashInBodyIndex = candidate.indexOf('/')
            // No slashes, this is okay.
            if (firstSlashInBodyIndex < 0) return false
            // Now look for a second one.
            val secondSlashInBodyIndex = candidate.indexOf('/', firstSlashInBodyIndex + 1)
            // Only one slash, this is okay.
            if (secondSlashInBodyIndex < 0) return false

            // If the first slash is after the country calling code, this is permitted.
            val candidateHasCountryCode = number.countryCodeSource == CountryCodeSource.FROM_NUMBER_WITH_PLUS_SIGN ||
                number.countryCodeSource == CountryCodeSource.FROM_NUMBER_WITHOUT_PLUS_SIGN
            if (candidateHasCountryCode &&
                PhoneNumberUtil.normalizeDigitsOnly(candidate.substring(0, firstSlashInBodyIndex)) == number.countryCode.toString()
            ) {
                // Any more slashes and this is illegal.
                return candidate.substring(secondSlashInBodyIndex + 1).contains('/')
            }
            return true
        }

        internal fun containsOnlyValidXChars(number: PhoneNumber, candidate: String, util: PhoneNumberUtil): Boolean {
            // The characters 'x' and 'X' can be (1) a carrier code, in which case they always
            // precede the national significant number, or (2) an extension sign, in which case
            // they always precede the extension number. A carrier code is assumed to be more
            // than one digit, so the first case has more than one consecutive 'x' or 'X', whereas
            // the second has exactly one. The character is ignored if it is the last one.
            var index = 0
            while (index < candidate.length - 1) {
                val charAtIndex = candidate[index]
                if (charAtIndex == 'x' || charAtIndex == 'X') {
                    val charAtNextIndex = candidate[index + 1]
                    if (charAtNextIndex == 'x' || charAtNextIndex == 'X') {
                        // The carrier code case: the 'x's always precede the national
                        // significant number.
                        index++
                        if (util.isNumberMatch(number, candidate.substring(index)) != MatchType.NSN_MATCH) return false
                    } else if (PhoneNumberUtil.normalizeDigitsOnly(candidate.substring(index)) != number.extension.orEmpty()) {
                        // The extension sign case: the 'x' should always precede the extension
                        // number.
                        return false
                    }
                }
                index++
            }
            return true
        }

        internal fun isNationalPrefixPresentIfRequired(number: PhoneNumber, util: PhoneNumberUtil): Boolean {
            // If the number was written in international format, the national prefix is not
            // required.
            if (number.countryCodeSource != CountryCodeSource.FROM_DEFAULT_COUNTRY) return true
            val phoneNumberRegion = util.getRegionCodeForCountryCode(number.countryCode)
            val metadata = util.getMetadataForRegion(phoneNumberRegion) ?: return true
            // Check if a national prefix should be present when formatting this number.
            val nationalNumber = util.getNationalSignificantNumber(number)
            val formatRule = util.chooseFormattingPatternForNumber(metadata.numberFormats, nationalNumber)
            // To do this, check that a national prefix formatting rule was present and that it
            // wasn't just the first-group symbol ($1) with punctuation.
            if (formatRule != null && formatRule.nationalPrefixFormattingRule.isNotEmpty()) {
                // The national prefix is optional in these cases, so there is no need to check
                // whether it was present.
                if (formatRule.nationalPrefixOptionalWhenFormatting) return true
                // National prefix not needed for this number.
                if (PhoneNumberUtil.formattingRuleHasFirstGroupOnly(formatRule.nationalPrefixFormattingRule)) return true
                // Normalize the remainder, then check whether a national prefix and/or carrier
                // code is found at the start of the raw input.
                val rawInput = StringBuilder(PhoneNumberUtil.normalizeDigitsOnly(number.rawInput.orEmpty()))
                return util.maybeStripNationalPrefixAndCarrierCode(rawInput, metadata, null)
            }
            return true
        }
    }
}

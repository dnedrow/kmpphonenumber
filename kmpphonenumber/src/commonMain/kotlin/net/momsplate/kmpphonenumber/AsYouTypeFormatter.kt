/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */
package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.UnicodeDigits
import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import net.momsplate.kmpphonenumber.internal.regex.Pattern

/**
 * Formats a phone number progressively as it is entered.
 *
 * Obtain an instance from [PhoneNumberUtil.getAsYouTypeFormatter], then pass each entered
 * character to [inputDigit], which returns the partially formatted number so far. Call [clear]
 * before formatting a new number.
 *
 * An instance holds the state of the number being entered and is not safe for concurrent use: it
 * must be confined to one thread at a time.
 */
public class AsYouTypeFormatter internal constructor(
    private val phoneUtil: PhoneNumberUtil,
    private val defaultCountry: String,
) {
    private var currentOutput = ""
    private val formattingTemplate = StringBuilder()

    // The pattern from the number format that is currently used to create formattingTemplate.
    private var currentFormattingPattern = ""
    private val accruedInput = StringBuilder()
    private val accruedInputWithoutFormatting = StringBuilder()

    // Whether the formatter is currently doing the formatting.
    private var ableToFormat = true

    // Set when users enter their own formatting, after which no formatting is done at all.
    private var inputHasFormatting = false

    // Set when the user is known to be entering a full national significant number, because a
    // national prefix or an international dialing prefix was detected. Local number formatting
    // patterns are no longer used from then on.
    private var isCompleteNumber = false
    private var isExpectingCountryCallingCode = false

    private var currentMetadata: PhoneMetadata = getMetadataForRegion(defaultCountry)
    private val defaultMetadata: PhoneMetadata = currentMetadata

    private var lastMatchPosition = 0

    // The position of the digit upon which inputDigitAndRememberPosition was most recently
    // invoked, as found in the original sequence of characters the user entered.
    private var originalPosition = 0

    // The same position, as found in accruedInputWithoutFormatting.
    private var positionToRemember = 0

    // Everything entered so far that precedes the national significant number, formatted (for
    // example with a space inserted). It can hold the IDD, the country calling code and the NDD.
    private val prefixBeforeNationalNumber = StringBuilder()
    private var shouldAddSpaceAfterNationalPrefix = false

    /** The national prefix that has been extracted, digits only, or empty if there is none. */
    internal var extractedNationalPrefix: String = ""
        private set
    private val nationalNumber = StringBuilder()
    private val possibleFormats = ArrayList<NumberFormat>()

    // Compiled international prefix patterns, by region metadata. Not synchronized: an instance
    // is confined to one thread.
    private val regexCache = HashMap<String, Pattern>()

    private fun getPatternForRegex(regex: String): Pattern = regexCache.getOrPut(regex) { Pattern.compile(regex) }

    // The metadata needed by this class is the same for all regions sharing a country calling
    // code, so the metadata of the main region for the calling code is used.
    private fun getMetadataForRegion(regionCode: String): PhoneMetadata {
        val mainCountry = phoneUtil.getCountryCodeForRegion(regionCode)?.let { phoneUtil.getRegionCodeForCountryCode(it) }
        // The empty metadata lets the formatter function with an incorrect region code, even if
        // formatting then only works for numbers entered with "+".
        return phoneUtil.getMetadataForRegion(mainCountry) ?: EMPTY_METADATA
    }

    // Returns true if a new template is created as opposed to reusing the existing template.
    private fun maybeCreateNewTemplate(): Boolean {
        // When there are multiple available formats, the formatter uses the first format where a
        // formatting template could be created.
        val iterator = possibleFormats.iterator()
        while (iterator.hasNext()) {
            val numberFormat = iterator.next()
            val pattern = numberFormat.pattern
            if (currentFormattingPattern == pattern) return false
            if (createFormattingTemplate(numberFormat)) {
                currentFormattingPattern = pattern
                shouldAddSpaceAfterNationalPrefix =
                    NATIONAL_PREFIX_SEPARATORS_PATTERN.find(numberFormat.nationalPrefixFormattingRule) != null
                // With a new formatting template, the matched position using the old template
                // needs to be reset.
                lastMatchPosition = 0
                return true
            }
            iterator.remove()
        }
        ableToFormat = false
        return false
    }

    private fun getAvailableFormats(leadingDigits: String) {
        // First decide whether to use international or national number rules.
        val isInternationalNumber = isCompleteNumber && extractedNationalPrefix.isEmpty()
        val formatList = if (isInternationalNumber && currentMetadata.intlNumberFormats.isNotEmpty()) {
            currentMetadata.intlNumberFormats
        } else {
            currentMetadata.numberFormats
        }
        for (format in formatList) {
            // Discard the formats known not to be relevant based on the presence of the national
            // prefix.
            if (extractedNationalPrefix.isNotEmpty() &&
                PhoneNumberUtil.formattingRuleHasFirstGroupOnly(format.nationalPrefixFormattingRule) &&
                !format.nationalPrefixOptionalWhenFormatting &&
                format.domesticCarrierCodeFormattingRule.isEmpty()
            ) {
                // For a national number that had a national prefix, rules that are not valid with
                // a national prefix are excluded. A rule with a carrier-code formatting rule is
                // kept, since the national prefix might actually be an extracted carrier code: the
                // two are not distinguished when extracting.
                continue
            } else if (extractedNationalPrefix.isEmpty() &&
                !isCompleteNumber &&
                !PhoneNumberUtil.formattingRuleHasFirstGroupOnly(format.nationalPrefixFormattingRule) &&
                !format.nationalPrefixOptionalWhenFormatting
            ) {
                // The number was entered without a national prefix and this rule requires one.
                continue
            }
            if (ELIGIBLE_FORMAT_PATTERN.matches(format.format)) {
                possibleFormats.add(format)
            }
        }
        narrowDownPossibleFormats(leadingDigits)
    }

    private fun narrowDownPossibleFormats(leadingDigits: String) {
        val indexOfLeadingDigitsPattern = leadingDigits.length - MIN_LEADING_DIGITS_LENGTH
        val iterator = possibleFormats.iterator()
        while (iterator.hasNext()) {
            val format = iterator.next()
            // Keep everything that isn't restricted by leading digits.
            if (format.leadingDigitsPatterns.isEmpty()) continue
            val lastLeadingDigitsPattern = minOf(indexOfLeadingDigitsPattern, format.leadingDigitsPatterns.size - 1)
            val leadingDigitsPattern = format.compiledLeadingDigitsPatterns[lastLeadingDigitsPattern]
            if (leadingDigitsPattern.lookingAt(leadingDigits) == null) {
                iterator.remove()
            }
        }
    }

    private fun createFormattingTemplate(format: NumberFormat): Boolean {
        formattingTemplate.setLength(0)
        val tempTemplate = getFormattingTemplate(format)
        if (tempTemplate.isNotEmpty()) {
            formattingTemplate.append(tempTemplate)
            return true
        }
        return false
    }

    // Gets a formatting template which can be used to efficiently format a partial number where
    // digits are added one by one.
    private fun getFormattingTemplate(format: NumberFormat): String {
        // Creates a phone number consisting only of the digit 9 that matches the number pattern,
        // by applying the pattern to the longest phone number string. This always succeeds for
        // the patterns found in metadata.
        val aPhoneNumber = checkNotNull(format.compiledPattern.find(LONGEST_PHONE_NUMBER)) {
            "Number pattern ${format.pattern} does not match a number"
        }.value
        // No formatting template can be created if the number of digits entered so far is longer
        // than the maximum the current formatting rule can accommodate.
        if (aPhoneNumber.length < nationalNumber.length) return ""
        val template = format.compiledPattern.replaceAll(aPhoneNumber, format.format)
        return template.replace("9", DIGIT_PLACEHOLDER)
    }

    /** Clears the internal state of the formatter, so it can be reused for a new number. */
    public fun clear() {
        currentOutput = ""
        accruedInput.setLength(0)
        accruedInputWithoutFormatting.setLength(0)
        formattingTemplate.setLength(0)
        lastMatchPosition = 0
        currentFormattingPattern = ""
        prefixBeforeNationalNumber.setLength(0)
        extractedNationalPrefix = ""
        nationalNumber.setLength(0)
        ableToFormat = true
        inputHasFormatting = false
        positionToRemember = 0
        originalPosition = 0
        isCompleteNumber = false
        isExpectingCountryCallingCode = false
        possibleFormats.clear()
        shouldAddSpaceAfterNationalPrefix = false
        if (currentMetadata !== defaultMetadata) {
            currentMetadata = getMetadataForRegion(defaultCountry)
        }
    }

    /**
     * Formats a phone number on the fly as each digit is entered, and returns the partially
     * formatted number.
     *
     * @param nextChar the most recently entered character. Formatting characters are allowed,
     *   but as soon as one is entered the number is returned as entered and no longer formatted.
     *   Full-width digits and Arabic-Indic digits are allowed, and are shown as they are.
     */
    public fun inputDigit(nextChar: Char): String {
        currentOutput = inputDigitWithOptionToRememberPosition(nextChar, false)
        return currentOutput
    }

    /**
     * Same as [inputDigit], but remembers the position where [nextChar] is inserted, so that it
     * can be retrieved later from [rememberedPosition]. The remembered position is adjusted
     * automatically if formatting characters are later inserted or removed in front of [nextChar].
     */
    public fun inputDigitAndRememberPosition(nextChar: Char): String {
        currentOutput = inputDigitWithOptionToRememberPosition(nextChar, true)
        return currentOutput
    }

    private fun inputDigitWithOptionToRememberPosition(nextChar: Char, rememberPosition: Boolean): String {
        var nextDigit = nextChar
        accruedInput.append(nextDigit)
        if (rememberPosition) {
            originalPosition = accruedInput.length
        }
        // Formatting is done on the fly only while each character entered is either a digit or a
        // plus sign (accepted at the start of the number only).
        if (!isDigitOrLeadingPlusSign(nextDigit)) {
            ableToFormat = false
            inputHasFormatting = true
        } else {
            nextDigit = normalizeAndAccrueDigitsAndPlusSign(nextDigit, rememberPosition)
        }
        if (!ableToFormat) {
            // When formatting stopped for reasons other than formatting characters having been
            // entered, it can be due to really long IDDs or NDDs. If so, formatting might be
            // possible again after extracting them.
            if (inputHasFormatting) {
                return accruedInput.toString()
            } else if (attemptToExtractIdd()) {
                if (attemptToExtractCountryCallingCode()) {
                    return attemptToChoosePatternWithPrefixExtracted()
                }
            } else if (ableToExtractLongerNdd()) {
                // Add a space to separate the long NDD and the national significant number for
                // readability. shouldAddSpaceAfterNationalPrefix is not set, so that this does
                // not change later when formatting templates are chosen.
                prefixBeforeNationalNumber.append(SEPARATOR_BEFORE_NATIONAL_NUMBER)
                return attemptToChoosePatternWithPrefixExtracted()
            }
            return accruedInput.toString()
        }

        // Formatting is attempted only once at least MIN_LEADING_DIGITS_LENGTH digits (the plus
        // sign counts as a digit for this purpose) have been entered.
        val accruedLength = accruedInputWithoutFormatting.length
        if (accruedLength < MIN_LEADING_DIGITS_LENGTH) return accruedInput.toString()
        if (accruedLength == MIN_LEADING_DIGITS_LENGTH) {
            if (attemptToExtractIdd()) {
                isExpectingCountryCallingCode = true
            } else {
                // No IDD or plus sign is found, so the number might be entered in national format.
                extractedNationalPrefix = removeNationalPrefixFromNationalNumber()
                return attemptToChooseFormattingPattern()
            }
        }
        if (isExpectingCountryCallingCode) {
            if (attemptToExtractCountryCallingCode()) {
                isExpectingCountryCallingCode = false
            }
            return prefixBeforeNationalNumber.toString() + nationalNumber.toString()
        }
        if (possibleFormats.isNotEmpty()) {
            // The formatting patterns are already chosen.
            val tempNationalNumber = inputDigitHelper(nextDigit)
            // See if the accrued digits can be formatted properly already. If not, use the result
            // of inputDigitHelper, which formats based on the formatting pattern chosen.
            val formattedNumber = attemptToFormatAccruedDigits()
            if (formattedNumber.isNotEmpty()) return formattedNumber
            narrowDownPossibleFormats(nationalNumber.toString())
            if (maybeCreateNewTemplate()) return inputAccruedNationalNumber()
            return if (ableToFormat) appendNationalNumber(tempNationalNumber) else accruedInput.toString()
        }
        return attemptToChooseFormattingPattern()
    }

    private fun attemptToChoosePatternWithPrefixExtracted(): String {
        ableToFormat = true
        isExpectingCountryCallingCode = false
        possibleFormats.clear()
        lastMatchPosition = 0
        formattingTemplate.setLength(0)
        currentFormattingPattern = ""
        return attemptToChooseFormattingPattern()
    }

    // Some national prefixes are a substring of others. If extracting the shorter NDD does not
    // result in a number that can be formatted, see whether a longer one can be extracted.
    private fun ableToExtractLongerNdd(): Boolean {
        if (extractedNationalPrefix.isNotEmpty()) {
            // Put the extracted NDD back before attempting to extract a new one.
            nationalNumber.insert(0, extractedNationalPrefix)
            // Remove the previously extracted NDD from prefixBeforeNationalNumber. It cannot simply
            // be emptied, because people sometimes incorrectly enter the national prefix after the
            // country code, as in +44 (0)20-1234-5678.
            val indexOfPreviousNdd = prefixBeforeNationalNumber.lastIndexOf(extractedNationalPrefix)
            prefixBeforeNationalNumber.setLength(indexOfPreviousNdd)
        }
        return extractedNationalPrefix != removeNationalPrefixFromNationalNumber()
    }

    private fun isDigitOrLeadingPlusSign(nextChar: Char): Boolean =
        UnicodeDigits.isDigit(nextChar) ||
            (accruedInput.length == 1 && PhoneNumberUtil.PLUS_CHARS_PATTERN.matches(nextChar.toString()))

    /**
     * Checks whether there is an exact pattern match for the digits entered. If so, it is used
     * instead of any other formatting template whose leading digits pattern also matches the
     * input. Returns the formatted number, or an empty string if there is no such match.
     */
    internal fun attemptToFormatAccruedDigits(): String {
        for (numberFormat in possibleFormats) {
            if (numberFormat.compiledPattern.matches(nationalNumber)) {
                shouldAddSpaceAfterNationalPrefix =
                    NATIONAL_PREFIX_SEPARATORS_PATTERN.find(numberFormat.nationalPrefixFormattingRule) != null
                val formattedNumber = numberFormat.compiledPattern.replaceAll(nationalNumber, numberFormat.format)
                // Check that matching this formatting pattern neither removed nor added digits.
                // This usually happens after the last digit is entered. For example, for MX the
                // mobile token (1) is swallowed when formatting, but the formatter must retain
                // every digit entered and not change them in order to match a format.
                val fullOutput = appendNationalNumber(formattedNumber)
                val formattedNumberDigitsOnly = PhoneNumberUtil.normalizeDialableCharsOnly(fullOutput)
                if (formattedNumberDigitsOnly.contentEquals(accruedInputWithoutFormatting)) {
                    // Nothing was lost or added, so it is safe to return the formatted number.
                    return fullOutput
                }
            }
        }
        return ""
    }

    /**
     * The current position, in the partially formatted phone number, of the character that was
     * most recently passed to [inputDigitAndRememberPosition].
     */
    public val rememberedPosition: Int
        get() {
            if (!ableToFormat) return originalPosition
            var accruedInputIndex = 0
            var currentOutputIndex = 0
            while (accruedInputIndex < positionToRemember && currentOutputIndex < currentOutput.length) {
                if (accruedInputWithoutFormatting[accruedInputIndex] == currentOutput[currentOutputIndex]) {
                    accruedInputIndex++
                }
                currentOutputIndex++
            }
            return currentOutputIndex
        }

    // Combines the national number with any prefix (IDD or plus sign and country calling code, or
    // national prefix) that was collected. A space is inserted between them if the current
    // formatting template indicates this to be suitable.
    private fun appendNationalNumber(nationalNumber: String): String {
        val prefixLength = prefixBeforeNationalNumber.length
        return if (shouldAddSpaceAfterNationalPrefix &&
            prefixLength > 0 &&
            prefixBeforeNationalNumber[prefixLength - 1] != SEPARATOR_BEFORE_NATIONAL_NUMBER
        ) {
            // Add a space after the national prefix if the national prefix formatting rule
            // indicates that this would normally be done, unless a space was already appended
            // because the NDD was surprisingly long.
            prefixBeforeNationalNumber.toString() + SEPARATOR_BEFORE_NATIONAL_NUMBER + nationalNumber
        } else {
            prefixBeforeNationalNumber.toString() + nationalNumber
        }
    }

    // Attempts to set the formatting template and returns the formatted version of the digits
    // entered so far.
    private fun attemptToChooseFormattingPattern(): String {
        // Formatting is attempted only once at least MIN_LEADING_DIGITS_LENGTH digits of national
        // number (excluding national prefix) have been entered.
        if (nationalNumber.length >= MIN_LEADING_DIGITS_LENGTH) {
            getAvailableFormats(nationalNumber.toString())
            // See if the accrued digits can be formatted properly already.
            val formattedNumber = attemptToFormatAccruedDigits()
            if (formattedNumber.isNotEmpty()) return formattedNumber
            return if (maybeCreateNewTemplate()) inputAccruedNationalNumber() else accruedInput.toString()
        }
        return appendNationalNumber(nationalNumber.toString())
    }

    // Invokes inputDigitHelper on each digit of the national number accrued, and returns the
    // formatted result.
    private fun inputAccruedNationalNumber(): String {
        val lengthOfNationalNumber = nationalNumber.length
        if (lengthOfNationalNumber == 0) return prefixBeforeNationalNumber.toString()
        var tempNationalNumber = ""
        for (i in 0 until lengthOfNationalNumber) {
            tempNationalNumber = inputDigitHelper(nationalNumber[i])
        }
        return if (ableToFormat) appendNationalNumber(tempNationalNumber) else accruedInput.toString()
    }

    // Returns true if the current country is a NANPA country and the national number begins with
    // the national prefix.
    private fun isNanpaNumberWithNationalPrefix(): Boolean =
        // For NANPA numbers beginning with 1[2-9], treat the 1 as the national prefix, because
        // national significant numbers in NANPA always start with [2-9] after the national prefix.
        // Numbers beginning with 1[01] can only be short or emergency numbers, which do not need
        // the national prefix.
        currentMetadata.countryCode == 1 && nationalNumber[0] == '1' && nationalNumber[1] != '0' && nationalNumber[1] != '1'

    // Returns the national prefix extracted, or an empty string if it is not present.
    private fun removeNationalPrefixFromNationalNumber(): String {
        var startOfNationalNumber = 0
        if (isNanpaNumberWithNationalPrefix()) {
            startOfNationalNumber = 1
            prefixBeforeNationalNumber.append('1').append(SEPARATOR_BEFORE_NATIONAL_NUMBER)
            isCompleteNumber = true
        } else if (currentMetadata.hasNationalPrefixForParsing) {
            val match = currentMetadata.nationalPrefixForParsingPattern.lookingAt(nationalNumber)
            // Since some national prefix patterns are entirely optional, check that a national
            // prefix could actually be extracted.
            if (match != null && match.end > 0) {
                // When the national prefix is detected, international formatting rules are used
                // instead of national ones, because national formatting rules could contain local
                // formatting rules for numbers entered without area code.
                isCompleteNumber = true
                startOfNationalNumber = match.end
                prefixBeforeNationalNumber.append(nationalNumber.substring(0, startOfNationalNumber))
            }
        }
        val nationalPrefix = nationalNumber.substring(0, startOfNationalNumber)
        nationalNumber.deleteRange(0, startOfNationalNumber)
        return nationalPrefix
    }

    // Extracts the IDD or plus sign to prefixBeforeNationalNumber when present, and places the
    // remaining input into nationalNumber. Returns true when accruedInputWithoutFormatting begins
    // with the plus sign or a valid IDD for the default country.
    private fun attemptToExtractIdd(): Boolean {
        val internationalPrefix = getPatternForRegex("\\" + PhoneNumberUtil.PLUS_SIGN + "|" + currentMetadata.internationalPrefix)
        val iddMatch = internationalPrefix.lookingAt(accruedInputWithoutFormatting) ?: return false
        isCompleteNumber = true
        val startOfCountryCallingCode = iddMatch.end
        nationalNumber.setLength(0)
        nationalNumber.append(accruedInputWithoutFormatting.substring(startOfCountryCallingCode))
        prefixBeforeNationalNumber.setLength(0)
        prefixBeforeNationalNumber.append(accruedInputWithoutFormatting.substring(0, startOfCountryCallingCode))
        if (accruedInputWithoutFormatting[0] != PhoneNumberUtil.PLUS_SIGN) {
            prefixBeforeNationalNumber.append(SEPARATOR_BEFORE_NATIONAL_NUMBER)
        }
        return true
    }

    // Extracts the country calling code from the beginning of nationalNumber to
    // prefixBeforeNationalNumber when present, and places the remaining input into nationalNumber.
    // Returns true when a valid country calling code can be found.
    private fun attemptToExtractCountryCallingCode(): Boolean {
        if (nationalNumber.isEmpty()) return false
        val numberWithoutCountryCallingCode = StringBuilder()
        val countryCode = phoneUtil.extractCountryCode(nationalNumber, numberWithoutCountryCallingCode)
        if (countryCode == 0) return false
        nationalNumber.setLength(0)
        nationalNumber.append(numberWithoutCountryCallingCode)
        val newRegionCode = phoneUtil.getRegionCodeForCountryCode(countryCode)
        if (PhoneNumberUtil.REGION_CODE_FOR_NON_GEO_ENTITY == newRegionCode) {
            currentMetadata = checkNotNull(phoneUtil.getMetadataForNonGeographicalRegion(countryCode)) {
                "Missing metadata for country code $countryCode"
            }
        } else if (newRegionCode != null && newRegionCode != defaultCountry) {
            currentMetadata = getMetadataForRegion(newRegionCode)
        }
        prefixBeforeNationalNumber.append(countryCode.toString()).append(SEPARATOR_BEFORE_NATIONAL_NUMBER)
        // When the IDD has been extracted, the previously extracted NDD is no longer valid.
        extractedNationalPrefix = ""
        return true
    }

    // Accrues digits and the plus sign to accruedInputWithoutFormatting for later use. A digit in
    // non-ASCII form (such as a full-width digit) is first normalized to its ASCII version.
    // Returns nextChar itself or its normalized version. Assumes nextChar is either a digit or a
    // plus sign.
    private fun normalizeAndAccrueDigitsAndPlusSign(nextChar: Char, rememberPosition: Boolean): Char {
        val normalizedChar: Char
        if (nextChar == PhoneNumberUtil.PLUS_SIGN) {
            normalizedChar = nextChar
            accruedInputWithoutFormatting.append(nextChar)
        } else {
            // As upstream, a full-width plus sign, which has no digit value, is accrued as U+0000.
            val digit = UnicodeDigits.digitValue(nextChar)
            normalizedChar = if (digit >= 0) '0' + digit else '\u0000'
            accruedInputWithoutFormatting.append(normalizedChar)
            nationalNumber.append(normalizedChar)
        }
        if (rememberPosition) {
            positionToRemember = accruedInputWithoutFormatting.length
        }
        return normalizedChar
    }

    private fun inputDigitHelper(nextChar: Char): String {
        // formattingTemplate is not guaranteed to have a value: it can be empty, for example when
        // the next digit is entered after extracting an IDD or NDD.
        if (DIGIT_PATTERN.find(formattingTemplate, lastMatchPosition) != null) {
            // As upstream, the first placeholder of the whole template is the one replaced.
            val firstPlaceholder = checkNotNull(DIGIT_PATTERN.find(formattingTemplate)).start
            formattingTemplate[firstPlaceholder] = nextChar
            lastMatchPosition = firstPlaceholder
            return formattingTemplate.substring(0, lastMatchPosition + 1)
        }
        if (possibleFormats.size == 1 && formattingTemplate.isNotEmpty()) {
            // More digits are entered than can be handled, and there are no other valid patterns
            // to try. When formattingTemplate is empty (for example after extracting a prefix and
            // returning early on an exact match), ableToFormat stays true so that the caller can
            // match or build a template for the remaining pattern.
            ableToFormat = false
        } // Otherwise just reset the formatting pattern.
        currentFormattingPattern = ""
        return accruedInput.toString()
    }

    internal companion object {
        // Character used when appropriate to separate a prefix, such as a long NDD or a country
        // calling code, from the national number.
        private const val SEPARATOR_BEFORE_NATIONAL_NUMBER = ' '

        private val EMPTY_METADATA = PhoneMetadata(
            id = "<ignored>",
            countryCode = 0,
            internationalPrefix = "NA",
            preferredInternationalPrefix = "",
            nationalPrefix = "",
            preferredExtnPrefix = "",
            nationalPrefixForParsing = "",
            nationalPrefixTransformRule = "",
            leadingDigits = "",
            sameMobileAndFixedLinePattern = false,
            mainCountryForCode = false,
            mobileNumberPortableRegion = false,
            generalDesc = PhoneNumberDesc.EMPTY,
            fixedLine = PhoneNumberDesc.EMPTY,
            mobile = PhoneNumberDesc.EMPTY,
            tollFree = PhoneNumberDesc.EMPTY,
            premiumRate = PhoneNumberDesc.EMPTY,
            sharedCost = PhoneNumberDesc.EMPTY,
            personalNumber = PhoneNumberDesc.EMPTY,
            voip = PhoneNumberDesc.EMPTY,
            pager = PhoneNumberDesc.EMPTY,
            uan = PhoneNumberDesc.EMPTY,
            emergency = PhoneNumberDesc.EMPTY,
            voicemail = PhoneNumberDesc.EMPTY,
            shortCode = PhoneNumberDesc.EMPTY,
            standardRate = PhoneNumberDesc.EMPTY,
            carrierSpecific = PhoneNumberDesc.EMPTY,
            smsServices = PhoneNumberDesc.EMPTY,
            noInternationalDialing = PhoneNumberDesc.EMPTY,
            numberFormats = emptyList(),
            intlNumberFormats = emptyList(),
        )

        /**
         * Decides whether a number format is eligible for as-you-type formatting: its format must
         * consist of groups of a dollar sign followed by a single digit, separated by valid phone
         * number punctuation. This keeps invalid punctuation (such as the star sign of Israeli
         * star numbers) out of the output. The first group must be present so that no digit is
         * lost while formatting.
         */
        internal val ELIGIBLE_FORMAT_PATTERN: Pattern = Pattern.compile(
            "[${PhoneNumberUtil.VALID_PUNCTUATION}]*\\$1[${PhoneNumberUtil.VALID_PUNCTUATION}]*" +
                "(\\$\\d[${PhoneNumberUtil.VALID_PUNCTUATION}]*)*",
        )

        /**
         * Characters that, if found in a national prefix formatting rule, indicate that the
         * national prefix should be separated from the number when formatting.
         */
        internal val NATIONAL_PREFIX_SEPARATORS_PATTERN: Pattern = Pattern.compile("[- ]")

        // The minimum length of national number accrued that is required to trigger the formatter.
        // The first leading digits pattern of each number format matches up to this many digits.
        private const val MIN_LEADING_DIGITS_LENGTH = 3

        /** Stands for a digit that has not been entered yet: U+2008, the punctuation space. */
        internal const val DIGIT_PLACEHOLDER: String = "\u2008"
        internal val DIGIT_PATTERN: Pattern = Pattern.compile(DIGIT_PLACEHOLDER)

        private const val LONGEST_PHONE_NUMBER = "999999999999999"
    }
}

package net.momsplate.kmpphonenumber.internal.metadata

import net.momsplate.kmpphonenumber.NumberFormat
import net.momsplate.kmpphonenumber.internal.regex.Pattern

/**
 * Describes one category of numbers in a region, such as mobile or toll free.
 *
 * Mirrors upstream's `PhoneNumberDesc` message. An empty string stands for an unset field.
 */
internal class PhoneNumberDesc(
    val nationalNumberPattern: String = "",
    /**
     * Lengths a number of this category can have. Empty means "the same as the general
     * description"; a single -1 means the region has no numbers of this category.
     */
    val possibleLengths: List<Int> = emptyList(),
    val possibleLengthsLocalOnly: List<Int> = emptyList(),
    val exampleNumber: String = "",
) {
    val hasNationalNumberPattern: Boolean get() = nationalNumberPattern.isNotEmpty()

    val hasExampleNumber: Boolean get() = exampleNumber.isNotEmpty()

    val nationalNumberMatcher: Pattern by lazy { Pattern.compile(nationalNumberPattern) }

    companion object {
        val EMPTY = PhoneNumberDesc()
    }
}

/**
 * Numbering plan and formatting rules for one region or non-geographical entity.
 *
 * Mirrors upstream's `PhoneMetadata` message. An empty string stands for an unset field.
 */
internal class PhoneMetadata(
    val id: String,
    val countryCode: Int,
    val internationalPrefix: String,
    val preferredInternationalPrefix: String,
    val nationalPrefix: String,
    val preferredExtnPrefix: String,
    val nationalPrefixForParsing: String,
    val nationalPrefixTransformRule: String,
    val leadingDigits: String,
    val sameMobileAndFixedLinePattern: Boolean,
    val mainCountryForCode: Boolean,
    val mobileNumberPortableRegion: Boolean,
    val generalDesc: PhoneNumberDesc,
    val fixedLine: PhoneNumberDesc,
    val mobile: PhoneNumberDesc,
    val tollFree: PhoneNumberDesc,
    val premiumRate: PhoneNumberDesc,
    val sharedCost: PhoneNumberDesc,
    val personalNumber: PhoneNumberDesc,
    val voip: PhoneNumberDesc,
    val pager: PhoneNumberDesc,
    val uan: PhoneNumberDesc,
    val emergency: PhoneNumberDesc,
    val voicemail: PhoneNumberDesc,
    val shortCode: PhoneNumberDesc,
    val standardRate: PhoneNumberDesc,
    val carrierSpecific: PhoneNumberDesc,
    val smsServices: PhoneNumberDesc,
    val noInternationalDialing: PhoneNumberDesc,
    val numberFormats: List<NumberFormat>,
    val intlNumberFormats: List<NumberFormat>,
) {
    val hasInternationalPrefix: Boolean get() = internationalPrefix.isNotEmpty()
    val hasPreferredInternationalPrefix: Boolean get() = preferredInternationalPrefix.isNotEmpty()
    val hasNationalPrefix: Boolean get() = nationalPrefix.isNotEmpty()
    val hasPreferredExtnPrefix: Boolean get() = preferredExtnPrefix.isNotEmpty()
    val hasNationalPrefixForParsing: Boolean get() = nationalPrefixForParsing.isNotEmpty()
    val hasNationalPrefixTransformRule: Boolean get() = nationalPrefixTransformRule.isNotEmpty()
    val hasLeadingDigits: Boolean get() = leadingDigits.isNotEmpty()

    val internationalPrefixPattern: Pattern by lazy { Pattern.compile(internationalPrefix) }
    val nationalPrefixForParsingPattern: Pattern by lazy { Pattern.compile(nationalPrefixForParsing) }
    val leadingDigitsPattern: Pattern by lazy { Pattern.compile(leadingDigits) }
}

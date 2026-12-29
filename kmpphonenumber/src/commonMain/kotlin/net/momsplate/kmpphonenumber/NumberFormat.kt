package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.regex.Pattern

/**
 * A rule for grouping the digits of a national number.
 *
 * The library's own rules come from its bundled metadata. Construct one yourself to format a
 * number with [PhoneNumberUtil.formatByPattern].
 *
 * @property pattern Regular expression that the national number must match in full, with one
 *   capture group per digit group, for example `(\d{3})(\d{3})(\d{4})`.
 * @property format Template applied to the captured groups, for example `($1) $2-$3`.
 * @property leadingDigitsPatterns Patterns the start of the national number must match for this
 *   rule to apply. Only the last one is consulted when formatting; the earlier ones serve
 *   as-you-type formatting, which sees fewer digits.
 * @property nationalPrefixFormattingRule How to add the national prefix to the first group, with
 *   `$NP` for the prefix and `$FG` for the first group, or empty for none.
 * @property nationalPrefixOptionalWhenFormatting Whether the national prefix may be omitted.
 * @property domesticCarrierCodeFormattingRule How to add a carrier code, with `$CC` for the
 *   code, or empty for none.
 */
public data class NumberFormat(
    val pattern: String,
    val format: String,
    val leadingDigitsPatterns: List<String> = emptyList(),
    val nationalPrefixFormattingRule: String = "",
    val nationalPrefixOptionalWhenFormatting: Boolean = false,
    val domesticCarrierCodeFormattingRule: String = "",
) {
    internal val compiledPattern: Pattern by lazy { Pattern.compile(pattern) }

    internal val compiledLeadingDigitsPatterns: List<Pattern> by lazy { leadingDigitsPatterns.map { Pattern.compile(it) } }
}

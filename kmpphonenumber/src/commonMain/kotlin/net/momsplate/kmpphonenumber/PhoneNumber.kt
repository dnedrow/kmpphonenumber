package net.momsplate.kmpphonenumber

/**
 * A phone number in a structured, region-independent form.
 *
 * Instances are immutable; use [copy] to derive a changed number. Obtain one by parsing text with
 * [PhoneNumberUtil.parse], or construct it directly when the parts are already known.
 *
 * @property countryCode The country calling code, for example 1 for the United States or 41 for
 *   Switzerland.
 * @property nationalNumber The national significant number as an integer, without any national
 *   prefix. Leading zeros that are part of the number are recorded in [italianLeadingZero] and
 *   [numberOfLeadingZeros], since an integer cannot hold them.
 * @property extension The extension, or null if the number has none.
 * @property italianLeadingZero Whether the national significant number starts with one or more
 *   zeros that must be kept, as in Italy.
 * @property numberOfLeadingZeros How many leading zeros the national significant number has.
 *   Only meaningful when [italianLeadingZero] is true.
 * @property rawInput The text the number was parsed from, when parsing was asked to keep it.
 * @property countryCodeSource How the country calling code was determined, when parsing was asked
 *   to keep the raw input.
 * @property preferredDomesticCarrierCode The carrier selection code that was dialed with the
 *   number, when parsing was asked to keep the raw input and one was present.
 */
public data class PhoneNumber(
    val countryCode: Int,
    val nationalNumber: Long,
    val extension: String? = null,
    val italianLeadingZero: Boolean = false,
    val numberOfLeadingZeros: Int = 1,
    val rawInput: String? = null,
    val countryCodeSource: CountryCodeSource? = null,
    val preferredDomesticCarrierCode: String? = null,
)

/** How the country calling code of a parsed number was determined. */
public enum class CountryCodeSource {
    /** The text began with a plus sign followed by the calling code, as in `+41 44 668 18 00`. */
    FROM_NUMBER_WITH_PLUS_SIGN,

    /** The text began with an international dialing prefix, as in `011 41 44 668 18 00` from the US. */
    FROM_NUMBER_WITH_IDD,

    /** The text began with the calling code but no plus sign or prefix, as in `41 44 668 18 00`. */
    FROM_NUMBER_WITHOUT_PLUS_SIGN,

    /** The text had no calling code, so the default region's was used. */
    FROM_DEFAULT_COUNTRY,
}

/** The standard textual forms of a phone number. */
public enum class PhoneNumberFormat {
    /** Digits only with a leading plus sign, for example `+41446681800`. */
    E164,

    /** Grouped digits with the country calling code, for example `+41 44 668 18 00`. */
    INTERNATIONAL,

    /** Grouped digits as dialed within the region, for example `044 668 18 00`. */
    NATIONAL,

    /** A `tel:` URI, for example `tel:+41-44-668-18-00`. */
    RFC3966,
}

/** The kind of line or service a phone number belongs to. */
public enum class PhoneNumberType {
    FIXED_LINE,
    MOBILE,

    /** Used where fixed-line and mobile numbers cannot be told apart, as in the United States. */
    FIXED_LINE_OR_MOBILE,
    TOLL_FREE,
    PREMIUM_RATE,

    /** The cost of the call is shared between caller and recipient. */
    SHARED_COST,
    VOIP,

    /** A number tied to a person rather than a location, which may be routed to any line. */
    PERSONAL_NUMBER,
    PAGER,

    /** A universal access number, routing a company's calls to specific offices. */
    UAN,
    VOICEMAIL,

    /** The number does not match any known pattern for its region. */
    UNKNOWN,
}

/** How confidently two phone numbers represent the same number. */
public enum class MatchType {
    /** At least one of the inputs could not be interpreted as a phone number. */
    NOT_A_NUMBER,
    NO_MATCH,

    /** One national significant number is a suffix of the other, and no calling codes conflict. */
    SHORT_NSN_MATCH,

    /** The national significant numbers are equal, but a calling code or extension is missing on one side. */
    NSN_MATCH,
    EXACT_MATCH,
}

/** The outcome of checking whether a number is possible, based on its length alone. */
public enum class ValidationResult {
    IS_POSSIBLE,

    /** The number is too short to dial from elsewhere but can be dialed within its local area. */
    IS_POSSIBLE_LOCAL_ONLY,
    INVALID_COUNTRY_CODE,
    TOO_SHORT,

    /** The length falls between valid lengths, or the region has no numbers of the requested type. */
    INVALID_LENGTH,
    TOO_LONG,
}

/** How strictly candidate numbers found in text are checked before being reported. */
public enum class Leniency {
    /** The number has a possible length for its region. */
    POSSIBLE,

    /** The number is possible and valid, and its surroundings do not suggest it is something else. */
    VALID,

    /** The number is valid and its digit groups could be those of a number from its region. */
    STRICT_GROUPING,

    /** The number is valid and its digit groups are exactly those the region uses. */
    EXACT_GROUPING,
}

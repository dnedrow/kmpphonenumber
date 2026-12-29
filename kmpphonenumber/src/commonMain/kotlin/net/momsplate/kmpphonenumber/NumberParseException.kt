package net.momsplate.kmpphonenumber

/** Thrown when text cannot be parsed as a phone number. [errorType] says why. */
public class NumberParseException(
    public val errorType: ErrorType,
    message: String,
) : Exception(message) {

    /** Why parsing failed. */
    public enum class ErrorType {
        /** The country calling code is missing or does not exist, and no usable default region was given. */
        INVALID_COUNTRY_CODE,

        /** The text does not look like a phone number at all. */
        NOT_A_NUMBER,

        /** Nothing usable follows the international dialing prefix. */
        TOO_SHORT_AFTER_IDD,

        /** The national significant number is too short to be a phone number. */
        TOO_SHORT_NSN,

        /** The text is longer than any phone number can be. */
        TOO_LONG,
    }

    override fun toString(): String = "Error type: $errorType. $message"
}

/** The outcome of [PhoneNumberUtil.tryParse]: either a parsed number or the reason parsing failed. */
public sealed interface ParseResult {
    /** Parsing succeeded. */
    public data class Success(val number: PhoneNumber) : ParseResult

    /** Parsing failed for the reason given by [errorType]. */
    public data class Failure(val errorType: NumberParseException.ErrorType, val message: String) : ParseResult

    /** The parsed number, or null if parsing failed. */
    public fun getOrNull(): PhoneNumber? = (this as? Success)?.number
}

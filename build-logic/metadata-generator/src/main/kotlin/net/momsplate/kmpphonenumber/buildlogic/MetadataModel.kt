package net.momsplate.kmpphonenumber.buildlogic

/** Build-time mirror of upstream's `PhoneNumberDesc` message. */
class GenDesc {
    var nationalNumberPattern: String = ""
    val possibleLengths = mutableListOf<Int>()
    val possibleLengthsLocalOnly = mutableListOf<Int>()
    var exampleNumber: String = ""
}

/** Build-time mirror of upstream's `NumberFormat` message. */
class GenFormat {
    var pattern: String = ""
    var format: String = ""
    val leadingDigitsPatterns = mutableListOf<String>()
    var nationalPrefixFormattingRule: String = ""
    var nationalPrefixOptionalWhenFormatting: Boolean = false
    var domesticCarrierCodeFormattingRule: String = ""

    fun copy(): GenFormat = GenFormat().also {
        it.pattern = pattern
        it.format = format
        it.leadingDigitsPatterns += leadingDigitsPatterns
        it.nationalPrefixFormattingRule = nationalPrefixFormattingRule
        it.nationalPrefixOptionalWhenFormatting = nationalPrefixOptionalWhenFormatting
        it.domesticCarrierCodeFormattingRule = domesticCarrierCodeFormattingRule
    }
}

/** Build-time mirror of upstream's `PhoneMetadata` message. */
class GenMetadata {
    var id: String = ""
    var countryCode: Int = 0
    var internationalPrefix: String = ""
    var preferredInternationalPrefix: String = ""
    var nationalPrefix: String = ""
    var preferredExtnPrefix: String = ""
    var nationalPrefixForParsing: String = ""
    var nationalPrefixTransformRule: String = ""
    var leadingDigits: String = ""
    var sameMobileAndFixedLinePattern: Boolean = false
    var mainCountryForCode: Boolean = false
    var mobileNumberPortableRegion: Boolean = false

    /** Descriptions keyed by [DescType]; a type that upstream never sets is absent. */
    val descs = sortedMapOf<DescType, GenDesc>()
    val numberFormats = mutableListOf<GenFormat>()
    val intlNumberFormats = mutableListOf<GenFormat>()
}

/** Number description slots, in the order the runtime decoder expects. The XML tag is [tag]. */
enum class DescType(val tag: String) {
    GENERAL_DESC("generalDesc"),
    FIXED_LINE("fixedLine"),
    MOBILE("mobile"),
    TOLL_FREE("tollFree"),
    PREMIUM_RATE("premiumRate"),
    SHARED_COST("sharedCost"),
    PERSONAL_NUMBER("personalNumber"),
    VOIP("voip"),
    PAGER("pager"),
    UAN("uan"),
    EMERGENCY("emergency"),
    VOICEMAIL("voicemail"),
    SHORT_CODE("shortCode"),
    STANDARD_RATE("standardRate"),
    CARRIER_SPECIFIC("carrierSpecific"),
    SMS_SERVICES("smsServices"),
    NO_INTERNATIONAL_DIALLING("noInternationalDialling"),
}

/**
 * Serializes metadata into the line-based text form decoded at run time by the core module's
 * `MetadataDecoder`. Fields are tab-separated and records newline-separated; neither character
 * can occur in metadata values.
 *
 * ```
 * id, countryCode, internationalPrefix, preferredInternationalPrefix, nationalPrefix,
 *     preferredExtnPrefix, nationalPrefixForParsing, nationalPrefixTransformRule, leadingDigits, flags
 * D, typeIndex, nationalNumberPattern, possibleLengths, possibleLengthsLocalOnly, exampleNumber
 * F|I, pattern, format, nationalPrefixFormattingRule, optionalFlag, carrierCodeFormattingRule, leadingDigits...
 * ```
 */
object MetadataEncoder {
    const val FLAG_SAME_MOBILE_AND_FIXED_LINE = 1
    const val FLAG_MAIN_COUNTRY_FOR_CODE = 2
    const val FLAG_MOBILE_NUMBER_PORTABLE = 4

    fun encode(metadata: GenMetadata): String = buildString {
        val flags = (if (metadata.sameMobileAndFixedLinePattern) FLAG_SAME_MOBILE_AND_FIXED_LINE else 0) or
            (if (metadata.mainCountryForCode) FLAG_MAIN_COUNTRY_FOR_CODE else 0) or
            (if (metadata.mobileNumberPortableRegion) FLAG_MOBILE_NUMBER_PORTABLE else 0)
        appendRecord(
            metadata.id, metadata.countryCode.toString(), metadata.internationalPrefix,
            metadata.preferredInternationalPrefix, metadata.nationalPrefix, metadata.preferredExtnPrefix,
            metadata.nationalPrefixForParsing, metadata.nationalPrefixTransformRule, metadata.leadingDigits,
            flags.toString(),
        )
        for ((type, desc) in metadata.descs) {
            append('\n')
            appendRecord(
                "D", type.ordinal.toString(), desc.nationalNumberPattern,
                desc.possibleLengths.joinToString(","), desc.possibleLengthsLocalOnly.joinToString(","),
                desc.exampleNumber,
            )
        }
        for ((kind, formats) in listOf("F" to metadata.numberFormats, "I" to metadata.intlNumberFormats)) {
            for (format in formats) {
                append('\n')
                appendRecord(
                    kind, format.pattern, format.format, format.nationalPrefixFormattingRule,
                    if (format.nationalPrefixOptionalWhenFormatting) "1" else "0",
                    format.domesticCarrierCodeFormattingRule, *format.leadingDigitsPatterns.toTypedArray(),
                )
            }
        }
    }

    private fun StringBuilder.appendRecord(vararg fields: String) {
        fields.forEachIndexed { index, field ->
            require('\t' !in field && '\n' !in field) { "Metadata value contains a separator: $field" }
            if (index > 0) append('\t')
            append(field)
        }
    }
}

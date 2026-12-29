package net.momsplate.kmpphonenumber.internal.metadata

import net.momsplate.kmpphonenumber.NumberFormat

/**
 * Decodes the text form written by the build-time generator's `MetadataEncoder`.
 *
 * Records are newline-separated and fields tab-separated:
 *
 * ```
 * id, countryCode, internationalPrefix, preferredInternationalPrefix, nationalPrefix,
 *     preferredExtnPrefix, nationalPrefixForParsing, nationalPrefixTransformRule, leadingDigits, flags
 * D, typeIndex, nationalNumberPattern, possibleLengths, possibleLengthsLocalOnly, exampleNumber
 * F|I, pattern, format, nationalPrefixFormattingRule, optionalFlag, carrierCodeFormattingRule, leadingDigits...
 * ```
 */
internal object MetadataDecoder {
    private const val FLAG_SAME_MOBILE_AND_FIXED_LINE = 1
    private const val FLAG_MAIN_COUNTRY_FOR_CODE = 2
    private const val FLAG_MOBILE_NUMBER_PORTABLE = 4

    /** Number of description slots; the index of each is fixed by the generator's `DescType`. */
    private const val DESC_COUNT = 17

    fun decode(encoded: String): PhoneMetadata {
        val records = encoded.split('\n')
        val header = records[0].split('\t')
        val descs = Array(DESC_COUNT) { PhoneNumberDesc.EMPTY }
        val numberFormats = mutableListOf<NumberFormat>()
        val intlNumberFormats = mutableListOf<NumberFormat>()
        for (index in 1 until records.size) {
            val fields = records[index].split('\t')
            when (fields[0]) {
                "D" -> descs[fields[1].toInt()] = PhoneNumberDesc(
                    nationalNumberPattern = fields[2],
                    possibleLengths = decodeLengths(fields[3]),
                    possibleLengthsLocalOnly = decodeLengths(fields[4]),
                    exampleNumber = fields[5],
                )
                "F" -> numberFormats += decodeFormat(fields)
                "I" -> intlNumberFormats += decodeFormat(fields)
                else -> error("Unknown metadata record '${fields[0]}'")
            }
        }
        val flags = header[9].toInt()
        return PhoneMetadata(
            id = header[0],
            countryCode = header[1].toInt(),
            internationalPrefix = header[2],
            preferredInternationalPrefix = header[3],
            nationalPrefix = header[4],
            preferredExtnPrefix = header[5],
            nationalPrefixForParsing = header[6],
            nationalPrefixTransformRule = header[7],
            leadingDigits = header[8],
            sameMobileAndFixedLinePattern = flags and FLAG_SAME_MOBILE_AND_FIXED_LINE != 0,
            mainCountryForCode = flags and FLAG_MAIN_COUNTRY_FOR_CODE != 0,
            mobileNumberPortableRegion = flags and FLAG_MOBILE_NUMBER_PORTABLE != 0,
            generalDesc = descs[0],
            fixedLine = descs[1],
            mobile = descs[2],
            tollFree = descs[3],
            premiumRate = descs[4],
            sharedCost = descs[5],
            personalNumber = descs[6],
            voip = descs[7],
            pager = descs[8],
            uan = descs[9],
            emergency = descs[10],
            voicemail = descs[11],
            shortCode = descs[12],
            standardRate = descs[13],
            carrierSpecific = descs[14],
            smsServices = descs[15],
            noInternationalDialing = descs[16],
            numberFormats = numberFormats,
            intlNumberFormats = intlNumberFormats,
        )
    }

    /** Decodes `1=US,CA;44=GB,GG` into a map that preserves the encoded region order. */
    fun decodeCountryCodeToRegionCodes(encoded: String): Map<Int, List<String>> {
        if (encoded.isEmpty()) return emptyMap()
        val result = LinkedHashMap<Int, List<String>>()
        for (entry in encoded.split(';')) {
            val separator = entry.indexOf('=')
            val regions = entry.substring(separator + 1)
            result[entry.substring(0, separator).toInt()] = if (regions.isEmpty()) emptyList() else regions.split(',')
        }
        return result
    }

    private fun decodeLengths(field: String): List<Int> = if (field.isEmpty()) emptyList() else field.split(',').map(String::toInt)

    private fun decodeFormat(fields: List<String>): NumberFormat = NumberFormat(
        pattern = fields[1],
        format = fields[2],
        nationalPrefixFormattingRule = fields[3],
        nationalPrefixOptionalWhenFormatting = fields[4] == "1",
        domesticCarrierCodeFormattingRule = fields[5],
        leadingDigitsPatterns = if (fields.size > 6) fields.subList(6, fields.size).toList() else emptyList(),
    )
}

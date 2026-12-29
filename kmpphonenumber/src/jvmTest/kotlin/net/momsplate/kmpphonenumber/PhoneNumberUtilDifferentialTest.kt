package net.momsplate.kmpphonenumber

import com.google.i18n.phonenumbers.NumberParseException as GoogleParseException
import kotlin.random.Random
import kotlin.test.Test

/**
 * Runs the same operations through this library and through Google's Java library, on the real
 * metadata of the pinned release, and requires identical results.
 */
class PhoneNumberUtilDifferentialTest {
    private val google = GoogleUtil.getInstance()
    private val util = PhoneNumberUtil.default

    private val regions = google.supportedRegions.sorted()
    private val callingRegions = listOf("US", "GB", "CH", "AU", "BR", "JP", "MX", "ZZ")
    private val googleFormats = com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat.values()
    private val googleTypes = com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType.values()

    /** Every example number upstream has, for every region and type, plus non-geographical entities. */
    private fun exampleNumbers(): List<GoogleNumber> {
        val numbers = mutableListOf<GoogleNumber>()
        for (region in regions) {
            for (type in googleTypes) google.getExampleNumberForType(region, type)?.let(numbers::add)
            google.getInvalidExampleNumber(region)?.let(numbers::add)
        }
        for (code in google.supportedGlobalNetworkCallingCodes) google.getExampleNumberForNonGeoEntity(code)?.let(numbers::add)
        return numbers
    }

    /** Example numbers plus deterministic mutations of them: wrong lengths, changed digits, leading zeros. */
    private fun corpus(): List<GoogleNumber> {
        val random = Random(20260101)
        val numbers = exampleNumbers().toMutableList()
        for (example in exampleNumbers()) {
            val national = example.nationalNumber.toString()
            val variants = listOf(
                national.dropLast(1),
                national + random.nextInt(10),
                national + "00",
                national.replaceRange(0, 1, random.nextInt(1, 10).toString()),
                national.replaceRange(national.length / 2, national.length / 2 + 1, random.nextInt(10).toString()),
                String(CharArray(national.length) { '0' + random.nextInt(10) }).trimStart('0'),
            )
            for (variant in variants) {
                if (variant.isEmpty() || variant.length > 17) continue
                numbers += GoogleNumber().setCountryCode(example.countryCode).setNationalNumber(variant.toLong())
            }
            numbers += GoogleNumber().setCountryCode(example.countryCode).setNationalNumber(example.nationalNumber)
                .setItalianLeadingZero(true).setNumberOfLeadingZeros(1 + random.nextInt(2))
            numbers += GoogleNumber().setCountryCode(example.countryCode).setNationalNumber(example.nationalNumber).setExtension("1234")
        }
        numbers += GoogleNumber().setCountryCode(999).setNationalNumber(12345678)
        numbers += GoogleNumber().setCountryCode(0).setNationalNumber(12345678)
        return numbers
    }

    @Test
    fun classificationMatchesUpstream() {
        val differences = Differences()
        for (expected in corpus()) {
            val number = expected.toKotlin()
            fun check(what: String, e: Any?, a: Any?) = differences.check({ "$what of +${expected.countryCode} ${expected.nationalNumber}" }, e, a)
            check("isValidNumber", google.isValidNumber(expected), util.isValidNumber(number))
            check("isPossibleNumber", google.isPossibleNumber(expected), util.isPossibleNumber(number))
            check("isPossibleNumberWithReason", google.isPossibleNumberWithReason(expected).name, util.isPossibleNumberWithReason(number).name)
            check("getNumberType", google.getNumberType(expected).name, util.getNumberType(number).name)
            check("getRegionCodeForNumber", google.getRegionCodeForNumber(expected), util.getRegionCodeForNumber(number))
            check("getNationalSignificantNumber", google.getNationalSignificantNumber(expected), util.getNationalSignificantNumber(number))
            check("getLengthOfGeographicalAreaCode", google.getLengthOfGeographicalAreaCode(expected), util.getLengthOfGeographicalAreaCode(number))
            check(
                "getLengthOfNationalDestinationCode",
                google.getLengthOfNationalDestinationCode(expected), util.getLengthOfNationalDestinationCode(number),
            )
            check("isNumberGeographical", google.isNumberGeographical(expected), util.isNumberGeographical(number))
            check("canBeInternationallyDialed", google.canBeInternationallyDialled(expected), util.canBeInternationallyDialed(number))
            for (type in googleTypes) {
                check(
                    "isPossibleNumberForTypeWithReason($type)",
                    google.isPossibleNumberForTypeWithReason(expected, type).name,
                    util.isPossibleNumberForTypeWithReason(number, PhoneNumberType.valueOf(type.name)).name,
                )
            }
            val region = google.getRegionCodeForCountryCode(expected.countryCode)
            check("isValidNumberForRegion", google.isValidNumberForRegion(expected, region), util.isValidNumberForRegion(number, region))
        }
        differences.assertNone()
    }

    @Test
    fun formattingMatchesUpstream() {
        val differences = Differences()
        for (expected in corpus()) {
            val number = expected.toKotlin()
            fun check(what: String, e: Any?, a: Any?) = differences.check({ "$what of +${expected.countryCode} ${expected.nationalNumber}" }, e, a)
            for (format in googleFormats) {
                check("format($format)", google.format(expected, format), util.format(number, PhoneNumberFormat.valueOf(format.name)))
            }
            for (region in callingRegions) {
                check(
                    "formatOutOfCountryCallingNumber($region)",
                    google.formatOutOfCountryCallingNumber(expected, region), util.formatOutOfCountryCallingNumber(number, region),
                )
                for (withFormatting in listOf(true, false)) {
                    check(
                        "formatNumberForMobileDialing($region, $withFormatting)",
                        google.formatNumberForMobileDialing(expected, region, withFormatting),
                        util.formatNumberForMobileDialing(number, region, withFormatting),
                    )
                }
            }
            check(
                "formatNationalNumberWithCarrierCode",
                google.formatNationalNumberWithCarrierCode(expected, "15"), util.formatNationalNumberWithCarrierCode(number, "15"),
            )
        }
        differences.assertNone()
    }

    @Test
    fun parsingMatchesUpstream() {
        val differences = Differences()
        val random = Random(42)
        for (example in exampleNumbers()) {
            val region = google.getRegionCodeForNumber(example) ?: continue
            val texts = mutableListOf<String>()
            for (format in googleFormats) texts += google.format(example, format)
            texts += google.formatOutOfCountryCallingNumber(example, callingRegions.random(random))
            val national = google.format(example, com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
            texts += "$national ext. 123"
            texts += "$national x45"
            texts += "Tel: $national"
            texts += national.replace(' ', '-')
            texts += national.filter(Char::isDigit)
            texts += national.dropLast(3)
            texts += "+${example.countryCode}"
            texts += national.map { if (it in '0'..'9') '\uFF10' + (it - '0') else it }.joinToString("")
            for (text in texts) {
                for (defaultRegion in listOf(region, "US", null)) {
                    for (keepRawInput in listOf(false, true)) {
                        val expected = try {
                            (if (keepRawInput) google.parseAndKeepRawInput(text, defaultRegion) else google.parse(text, defaultRegion)).toKotlin()
                        } catch (e: GoogleParseException) {
                            e.errorType.name
                        }
                        val actual = when (val result = util.tryParse(text, defaultRegion, keepRawInput)) {
                            is ParseResult.Success -> result.number
                            is ParseResult.Failure -> result.errorType.name
                        }
                        differences.check({ "parse('$text', $defaultRegion, keepRawInput=$keepRawInput)" }, expected, actual)
                        if (keepRawInput && expected is PhoneNumber && actual is PhoneNumber) {
                            differences.check(
                                { "formatInOriginalFormat('$text', $defaultRegion)" },
                                google.formatInOriginalFormat(expected.toGoogle(), region), util.formatInOriginalFormat(actual, region),
                            )
                        }
                    }
                }
                differences.check(
                    { "isPossibleNumber('$text', $region)" }, google.isPossibleNumber(text, region), util.isPossibleNumber(text, region),
                )
            }
        }
        differences.assertNone()
    }

    @Test
    fun matchingMatchesUpstream() {
        val differences = Differences()
        val random = Random(7)
        val examples = exampleNumbers()
        for ((index, first) in examples.withIndex()) {
            val national = google.format(first, com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
            val international = google.format(first, com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
            val candidates = listOf(
                international, national, "$international ext. 9", national.filter(Char::isDigit).takeLast(7),
                google.format(examples[(index + 1 + random.nextInt(50)) % examples.size], com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat.E164),
                "not a number",
            )
            for (candidate in candidates) {
                differences.check(
                    { "isNumberMatch(+${first.countryCode} ${first.nationalNumber}, '$candidate')" },
                    google.isNumberMatch(first, candidate).name, util.isNumberMatch(first.toKotlin(), candidate).name,
                )
                differences.check(
                    { "isNumberMatch('$international', '$candidate')" },
                    google.isNumberMatch(international, candidate).name, util.isNumberMatch(international, candidate).name,
                )
            }
        }
        differences.assertNone()
    }

    @Test
    fun regionQueriesMatchUpstream() {
        val differences = Differences()
        for (region in regions + listOf("ZZ", "001", "XX")) {
            fun check(what: String, e: Any?, a: Any?) = differences.check({ "$what for $region" }, e, a)
            check("getCountryCodeForRegion", google.getCountryCodeForRegion(region).takeIf { it != 0 }, util.getCountryCodeForRegion(region))
            check("getNddPrefixForRegion", google.getNddPrefixForRegion(region, true), util.getNddPrefixForRegion(region, true))
            check("isNANPACountry", google.isNANPACountry(region), util.isNANPACountry(region))
            check("isMobileNumberPortableRegion", google.isMobileNumberPortableRegion(region), util.isMobileNumberPortableRegion(region))
            check("getExampleNumber", google.getExampleNumber(region)?.toKotlin(), util.getExampleNumber(region))
            check("getInvalidExampleNumber", google.getInvalidExampleNumber(region)?.toKotlin(), util.getInvalidExampleNumber(region))
            check(
                "getSupportedTypesForRegion",
                google.getSupportedTypesForRegion(region).map { it.name }.toSet(), util.getSupportedTypesForRegion(region).map { it.name }.toSet(),
            )
            for (type in googleTypes) {
                check(
                    "getExampleNumberForType($type)",
                    google.getExampleNumberForType(region, type)?.toKotlin(), util.getExampleNumberForType(region, PhoneNumberType.valueOf(type.name)),
                )
            }
        }
        for (code in 1..999) {
            differences.check(
                { "getRegionCodeForCountryCode($code)" },
                google.getRegionCodeForCountryCode(code).takeIf { it != "ZZ" }, util.getRegionCodeForCountryCode(code),
            )
            differences.check({ "getRegionCodesForCountryCode($code)" }, google.getRegionCodesForCountryCode(code), util.getRegionCodesForCountryCode(code))
        }
        differences.assertNone()
    }
}

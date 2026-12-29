package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** A [PhoneNumberUtil] over upstream's test metadata, which upstream's expected values depend on. */
internal val testUtil: PhoneNumberUtil by lazy { PhoneNumberUtil(testMetadataSource) }

/** Numbers used throughout upstream's `PhoneNumberUtilTest`. */
internal object TestNumbers {
    val ALPHA_NUMERIC_NUMBER = PhoneNumber(1, 80074935247L)
    val AE_UAN = PhoneNumber(971, 600123456L)
    val AR_MOBILE = PhoneNumber(54, 91187654321L)
    val AR_NUMBER = PhoneNumber(54, 1187654321L)
    val AU_NUMBER = PhoneNumber(61, 236618300L)
    val BS_MOBILE = PhoneNumber(1, 2423570000L)
    val BS_NUMBER = PhoneNumber(1, 2423651234L)
    val CO_FIXED_LINE = PhoneNumber(57, 6012345678L)
    val DE_NUMBER = PhoneNumber(49, 30123456L)
    val DE_SHORT_NUMBER = PhoneNumber(49, 1234L)
    val GB_MOBILE = PhoneNumber(44, 7912345678L)
    val GB_NUMBER = PhoneNumber(44, 2070313000L)
    val IT_MOBILE = PhoneNumber(39, 345678901L)
    val IT_NUMBER = PhoneNumber(39, 236618300L, italianLeadingZero = true)
    val JP_STAR_NUMBER = PhoneNumber(81, 2345L)
    val MX_MOBILE1 = PhoneNumber(52, 12345678900L)
    val MX_MOBILE2 = PhoneNumber(52, 15512345678L)
    val MX_NUMBER1 = PhoneNumber(52, 3312345678L)
    val MX_NUMBER2 = PhoneNumber(52, 8211234567L)
    val NZ_NUMBER = PhoneNumber(64, 33316005L)
    val SG_NUMBER = PhoneNumber(65, 65218000L)
    val US_LONG_NUMBER = PhoneNumber(1, 65025300001L)
    val US_NUMBER = PhoneNumber(1, 6502530000L)
    val US_PREMIUM = PhoneNumber(1, 9002530000L)
    val US_LOCAL_NUMBER = PhoneNumber(1, 2530000L)
    val US_SHORT_BY_ONE_NUMBER = PhoneNumber(1, 650253000L)
    val US_TOLLFREE = PhoneNumber(1, 8002530000L)
    val US_SPOOF = PhoneNumber(1, 0L)
    val US_SPOOF_WITH_RAW_INPUT = PhoneNumber(1, 0L, rawInput = "000-000-0000")
    val UZ_FIXED_LINE = PhoneNumber(998, 612201234L)
    val UZ_MOBILE = PhoneNumber(998, 950123456L)
    val INTERNATIONAL_TOLL_FREE = PhoneNumber(800, 12345678L)
    val INTERNATIONAL_TOLL_FREE_TOO_LONG = PhoneNumber(800, 123456789L)
    val UNIVERSAL_PREMIUM_RATE = PhoneNumber(979, 123456789L)
    val UNKNOWN_COUNTRY_CODE_NO_RAW_INPUT = PhoneNumber(2, 12345L)
}

/** Builds metadata with only the fields a test cares about set. */
internal fun phoneMetadata(
    id: String = "ignored",
    countryCode: Int = 0,
    internationalPrefix: String = "",
    nationalPrefix: String = "",
    nationalPrefixForParsing: String = "",
    nationalPrefixTransformRule: String = "",
    generalDesc: PhoneNumberDesc = PhoneNumberDesc.EMPTY,
): PhoneMetadata = PhoneMetadata(
    id = id,
    countryCode = countryCode,
    internationalPrefix = internationalPrefix,
    preferredInternationalPrefix = "",
    nationalPrefix = nationalPrefix,
    preferredExtnPrefix = "",
    nationalPrefixForParsing = nationalPrefixForParsing,
    nationalPrefixTransformRule = nationalPrefixTransformRule,
    leadingDigits = "",
    sameMobileAndFixedLinePattern = false,
    mainCountryForCode = false,
    mobileNumberPortableRegion = false,
    generalDesc = generalDesc,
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

/** Asserts that parsing [text] fails with [errorType], through both entry points. */
internal fun PhoneNumberUtil.assertParseFails(
    errorType: NumberParseException.ErrorType,
    text: String,
    defaultRegion: String?,
    keepRawInput: Boolean = false,
) {
    val exception = assertFailsWith<NumberParseException>(text) { parse(text, defaultRegion, keepRawInput) }
    assertEquals(errorType, exception.errorType, text)
    val result = tryParse(text, defaultRegion, keepRawInput)
    assertEquals(errorType, (result as? ParseResult.Failure)?.errorType, text)
}

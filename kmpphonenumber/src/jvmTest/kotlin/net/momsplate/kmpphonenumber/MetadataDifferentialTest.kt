package net.momsplate.kmpphonenumber

import com.google.i18n.phonenumbers.Phonemetadata
import net.momsplate.kmpphonenumber.internal.metadata.MetadataSource
import net.momsplate.kmpphonenumber.internal.metadata.PhoneMetadata
import net.momsplate.kmpphonenumber.internal.metadata.PhoneNumberDesc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Compares the metadata this library generates from upstream's XML, field by field, with the
 * metadata Google's Java library ships for the same release.
 */
class MetadataDifferentialTest {
    private val google = GoogleUtil.getInstance()
    private val source = MetadataSource.default

    private fun googleMetadata(method: String, argument: Any, type: Class<*>): Phonemetadata.PhoneMetadata? =
        GoogleUtil::class.java.getDeclaredMethod(method, type).apply { isAccessible = true }
            .invoke(google, argument) as Phonemetadata.PhoneMetadata?

    @Test
    fun bundledVersionIsThePinnedUpstreamRelease() {
        assertEquals(System.getProperty("kmpphonenumber.upstreamVersion"), PhoneNumberUtil.metadataVersion)
    }

    @Test
    fun supportedRegionsAndCallingCodesMatchUpstream() {
        assertEquals(google.supportedRegions, source.supportedRegions)
        assertEquals(google.supportedGlobalNetworkCallingCodes, source.nonGeographicalCountryCodes)
        assertEquals(google.supportedCallingCodes, source.countryCodeToRegionCodes.keys)
        for (code in google.supportedCallingCodes) {
            assertEquals(google.getRegionCodesForCountryCode(code), source.countryCodeToRegionCodes[code], "calling code $code")
        }
    }

    @Test
    fun phoneMetadataMatchesUpstreamForEveryRegion() {
        val differences = Differences()
        for (region in google.supportedRegions) {
            val expected = assertNotNull(googleMetadata("getMetadataForRegion", region, String::class.java))
            compare(differences, region, expected, assertNotNull(source.forRegion(region)))
        }
        for (code in google.supportedGlobalNetworkCallingCodes) {
            val expected = assertNotNull(googleMetadata("getMetadataForNonGeographicalRegion", code, Int::class.javaPrimitiveType!!))
            compare(differences, "+$code", expected, assertNotNull(source.forNonGeographicalRegion(code)))
        }
        differences.assertNone()
    }

    private fun compare(differences: Differences, id: String, expected: Phonemetadata.PhoneMetadata, actual: PhoneMetadata) {
        fun check(field: String, e: Any?, a: Any?) = differences.check({ "$id $field" }, e, a)
        check("id", expected.id, actual.id)
        check("countryCode", expected.countryCode, actual.countryCode)
        check("internationalPrefix", expected.internationalPrefix, actual.internationalPrefix)
        check("preferredInternationalPrefix", expected.preferredInternationalPrefix, actual.preferredInternationalPrefix)
        check("nationalPrefix", expected.nationalPrefix, actual.nationalPrefix)
        check("preferredExtnPrefix", expected.preferredExtnPrefix, actual.preferredExtnPrefix)
        check("nationalPrefixForParsing", expected.nationalPrefixForParsing, actual.nationalPrefixForParsing)
        check("nationalPrefixTransformRule", expected.nationalPrefixTransformRule, actual.nationalPrefixTransformRule)
        check("leadingDigits", expected.leadingDigits, actual.leadingDigits)
        check("sameMobileAndFixedLinePattern", expected.sameMobileAndFixedLinePattern, actual.sameMobileAndFixedLinePattern)
        check("mainCountryForCode", expected.mainCountryForCode, actual.mainCountryForCode)
        check("mobileNumberPortableRegion", expected.mobileNumberPortableRegion, actual.mobileNumberPortableRegion)
        val descs = listOf(
            Triple("generalDesc", expected.generalDesc, actual.generalDesc),
            Triple("fixedLine", expected.fixedLine, actual.fixedLine),
            Triple("mobile", expected.mobile, actual.mobile),
            Triple("tollFree", expected.tollFree, actual.tollFree),
            Triple("premiumRate", expected.premiumRate, actual.premiumRate),
            Triple("sharedCost", expected.sharedCost, actual.sharedCost),
            Triple("personalNumber", expected.personalNumber, actual.personalNumber),
            Triple("voip", expected.voip, actual.voip),
            Triple("pager", expected.pager, actual.pager),
            Triple("uan", expected.uan, actual.uan),
            Triple("voicemail", expected.voicemail, actual.voicemail),
            Triple("noInternationalDialing", expected.noInternationalDialling, actual.noInternationalDialing),
        )
        for ((name, e, a) in descs) compareDesc(differences, "$id $name", e, a)
        compareFormats(differences, "$id numberFormat", expected.numberFormatList, actual.numberFormats)
        compareFormats(differences, "$id intlNumberFormat", expected.intlNumberFormatList, actual.intlNumberFormats)
    }

    private fun compareDesc(differences: Differences, id: String, expected: Phonemetadata.PhoneNumberDesc?, actual: PhoneNumberDesc) {
        differences.check({ "$id pattern" }, expected?.nationalNumberPattern.orEmpty(), actual.nationalNumberPattern)
        differences.check({ "$id possibleLengths" }, expected?.possibleLengthList.orEmpty(), actual.possibleLengths)
        differences.check({ "$id localOnly" }, expected?.possibleLengthLocalOnlyList.orEmpty(), actual.possibleLengthsLocalOnly)
        differences.check({ "$id example" }, expected?.exampleNumber.orEmpty(), actual.exampleNumber)
    }

    private fun compareFormats(differences: Differences, id: String, expected: List<Phonemetadata.NumberFormat>, actual: List<NumberFormat>) {
        differences.check({ "$id count" }, expected.size, actual.size)
        for ((index, pair) in expected.zip(actual).withIndex()) {
            val (e, a) = pair
            differences.check({ "$id[$index] pattern" }, e.pattern, a.pattern)
            differences.check({ "$id[$index] format" }, e.format, a.format)
            differences.check({ "$id[$index] leadingDigits" }, (0 until e.leadingDigitsPatternCount).map(e::getLeadingDigitsPattern), a.leadingDigitsPatterns)
            differences.check({ "$id[$index] nationalPrefixFormattingRule" }, e.nationalPrefixFormattingRule, a.nationalPrefixFormattingRule)
            differences.check(
                { "$id[$index] nationalPrefixOptionalWhenFormatting" },
                e.nationalPrefixOptionalWhenFormatting, a.nationalPrefixOptionalWhenFormatting,
            )
            differences.check(
                { "$id[$index] domesticCarrierCodeFormattingRule" },
                e.domesticCarrierCodeFormattingRule, a.domesticCarrierCodeFormattingRule,
            )
        }
    }
}

package net.momsplate.kmpphonenumber.prefixmapper

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi
import net.momsplate.kmpphonenumber.LanguageTag
import net.momsplate.kmpphonenumber.PhoneNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(InternalPhoneNumberApi::class)
class PhonePrefixMapTest {

    private val map = PhonePrefixMap.decode(
        listOf(
            "1212|New York",
            "1480|Arizona",
            "1650|California",
            "1212812|New York, NY",
            "1650345|San Mateo, CA",
            "1650960",
            "1867993|Dawson, YT",
            "1972480|Richardson, TX",
        ).joinToString("\n"),
    )

    @Test
    fun longestMatchingPrefixWins() {
        assertEquals("New York, NY", map.lookup(12128123456))
        assertEquals("New York", map.lookup(12129123456))
        assertEquals("San Mateo, CA", map.lookup(16503451234))
        assertEquals("California", map.lookup(16502531234))
    }

    @Test
    fun recordsWithoutADescriptionReuseThePreviousOne() {
        assertEquals("San Mateo, CA", map.lookup(16509601234))
        assertEquals(8, map.size)
    }

    @Test
    fun numbersWithoutAMatchingPrefixReturnNull() {
        assertNull(map.lookup(12001234567))
        assertNull(map.lookup(19999999999))
        assertNull(map.lookup(1))
        assertNull(PhonePrefixMap.decode("").lookup(16502530000))
    }

    @Test
    fun aNumberEqualToAPrefixMatchesIt() {
        assertEquals("Arizona", map.lookup(1480))
        assertEquals("Dawson, YT", map.lookup(1867993))
    }

    @Test
    fun bestLanguageFollowsUpstreamPrecedence() {
        val available = setOf("en", "zh", "zh_Hant", "pt_BR")
        fun best(language: String, script: String = "", region: String = "") =
            PrefixDescriptions.findBestMatchingLanguage(available, language, script, region)
        assertEquals("en", best("en"))
        assertEquals("en", best("en", region = "US"))
        assertEquals("zh", best("zh"))
        assertEquals("zh", best("zh", region = "CN"))
        assertEquals("zh_Hant", best("zh", region = "TW"))
        assertEquals("zh_Hant", best("zh", region = "HK"))
        assertEquals("zh_Hant", best("zh", script = "Hant"))
        assertEquals("zh_Hant", best("zh", script = "Hant", region = "SG"))
        assertEquals("zh", best("zh", script = "Hans", region = "CN"))
        assertEquals("pt_BR", best("pt", region = "BR"))
        assertEquals("pt_BR", best("pt", script = "Latn", region = "BR"))
        assertNull(best("pt"))
        assertNull(best("fr"))
        assertNull(best(""))
    }

    private object Data : RawPrefixData {
        override val index: String get() = "1650=de,en;82=en,ko;1201=en"

        override fun data(key: Int, language: String): String? = when ("$key/$language") {
            "1650/en" -> "1650|California\n1650960|Mountain View, CA"
            "1650/de" -> "1650|Kalifornien\n1650960|"
            "82/en" -> "822|Seoul\n8231|Gyeonggi"
            "82/ko" -> "822|\uC11C\uC6B8"
            "1201/en" -> "1201|New Jersey"
            else -> null
        }
    }

    private val descriptions = PrefixDescriptions(Data)

    private fun describe(countryCode: Int, nationalNumber: Long, language: String) =
        descriptions.descriptionFor(PhoneNumber(countryCode, nationalNumber), nationalNumber.toString(), LanguageTag.parse(language))

    @Test
    fun descriptionsUseTheRequestedLanguage() {
        assertEquals("Kalifornien", describe(1, 6502530000, "de"))
        assertEquals("California", describe(1, 6502530000, "en-GB"))
        assertEquals("\uC11C\uC6B8", describe(82, 21234567, "ko"))
    }

    @Test
    fun emptyOrMissingDescriptionsFallBackToEnglish() {
        assertEquals("Mountain View, CA", describe(1, 6509601234, "de"))
        assertEquals("New Jersey", describe(1, 2015550123, "de"))
        assertEquals("Seoul", describe(82, 21234567, "fr"))
    }

    @Test
    fun chineseJapaneseAndKoreanDoNotFallBackToEnglish() {
        assertEquals("", describe(82, 311234567, "ko"))
        assertEquals("", describe(1, 6502530000, "ja"))
        assertEquals("", describe(1, 6502530000, "zh-Hant-TW"))
    }

    @Test
    fun unknownKeysHaveNoDescription() {
        assertEquals("", describe(44, 2012345678, "en"))
        assertEquals("", describe(1, 2125550123, "en"))
    }
}

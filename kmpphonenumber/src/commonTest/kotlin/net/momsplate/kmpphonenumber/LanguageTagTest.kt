package net.momsplate.kmpphonenumber

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class LanguageTagTest {

    @Test
    fun parsesLanguageOnly() {
        val tag = LanguageTag.parse("de")
        assertEquals("de", tag.language)
        assertEquals("", tag.script)
        assertEquals("", tag.region)
        assertEquals("de", tag.toString())
    }

    @Test
    fun parsesLanguageWithRegion() {
        val tag = LanguageTag.parse("pt-BR")
        assertEquals("pt", tag.language)
        assertEquals("", tag.script)
        assertEquals("BR", tag.region)
    }

    @Test
    fun parsesLanguageWithScript() {
        val tag = LanguageTag.parse("zh-Hant")
        assertEquals("zh", tag.language)
        assertEquals("Hant", tag.script)
        assertEquals("", tag.region)
    }

    @Test
    fun parsesLanguageWithScriptAndRegion() {
        val tag = LanguageTag.parse("zh-Hant-TW")
        assertEquals("zh", tag.language)
        assertEquals("Hant", tag.script)
        assertEquals("TW", tag.region)
        assertEquals("zh-Hant-TW", tag.toString())
    }

    @Test
    fun normalizesCaseAndAcceptsUnderscores() {
        assertEquals(LanguageTag.parse("zh-Hant-TW"), LanguageTag.parse("ZH_hANT_tw"))
        assertEquals(LanguageTag.of("EN", region = "us"), LanguageTag.parse("en-US"))
        assertEquals(LanguageTag.parse("en-US").hashCode(), LanguageTag.parse("EN_us").hashCode())
        assertNotEquals(LanguageTag.parse("en-US"), LanguageTag.parse("en-GB"))
        assertEquals(LanguageTag.ENGLISH, LanguageTag.parse("en"))
    }

    @Test
    fun parsesNumericRegionAndIgnoresLaterSubtags() {
        assertEquals("419", LanguageTag.parse("es-419").region)
        val tag = LanguageTag.parse("de-CH-1996-u-co-phonebk")
        assertEquals("de", tag.language)
        assertEquals("CH", tag.region)
        assertEquals("", LanguageTag.parse("sl-rozaj").region)
    }

    @Test
    fun rejectsMalformedTags() {
        for (tag in listOf("", "e", "-", "en-", "-US", "e1", "en--US", "en US", "toolongsubtag", "en-abcdefghi", "en-U\$")) {
            assertNull(LanguageTag.parseOrNull(tag), "'$tag'")
            assertFailsWith<IllegalArgumentException>("'$tag'") { LanguageTag.parse(tag) }
        }
    }

    @Test
    fun ofRejectsMalformedParts() {
        assertFailsWith<IllegalArgumentException> { LanguageTag.of("") }
        assertFailsWith<IllegalArgumentException> { LanguageTag.of("en", script = "Latin") }
        assertFailsWith<IllegalArgumentException> { LanguageTag.of("en", region = "USA") }
        assertFailsWith<IllegalArgumentException> { LanguageTag.of("en", region = "1") }
    }
}

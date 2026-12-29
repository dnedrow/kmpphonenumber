package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.Leniency
import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Exercises the character tests and hand-written patterns of [PhoneNumberMatcher] on the Unicode
 * tables and regex engine of the target under test, so that a target which reads one of them
 * differently fails here.
 */
class PhoneNumberMatcherPortabilityTest {
    private val util = PhoneNumberUtil(testMetadataSource)

    private fun describe(c: Char): String = "U+" + c.code.toString(16).uppercase().padStart(4, '0')

    @Test
    fun latinLettersOfEveryAcceptedBlock() {
        val latin = charArrayOf(
            'a', 'z', 'A', 'Z', // Basic Latin
            '\u00AA', '\u00B5', '\u00C0', '\u00D6', '\u00D8', '\u00F6', '\u00F8', '\u00FF', // Latin-1 Supplement
            '\u0100', '\u0131', '\u017F', // Latin Extended-A
            '\u0180', '\u01BB', '\u01C5', '\u0241', '\u024F', // Latin Extended-B
            '\u1E00', '\u1E9E', '\u1EF9', '\u1EFF', // Latin Extended Additional
            '\u0300', '\u0301', '\u0308', '\u0327', '\u036F', // Combining Diacritical Marks
        )
        for (c in latin) assertTrue(PhoneNumberMatcher.isLatinLetter(c), describe(c))
    }

    @Test
    fun nonLettersAndOtherScriptsAreNotLatinLetters() {
        val notLatin = charArrayOf(
            '0', '9', ' ', '@', '[', '`', '{', '_', // Basic Latin
            '\u00A0', '\u00A3', '\u00AB', '\u00B2', '\u00BF', '\u00D7', '\u00F7', // Latin-1 Supplement
            '\u0250', '\u02B0', '\u02C6', // IPA Extensions, Spacing Modifier Letters
            '\u0370', '\u03B1', '\u0430', '\u05D0', '\u0627', // Greek, Cyrillic, Hebrew, Arabic
            '\u0483', '\u0591', '\u064B', '\u1AB0', '\u1DC0', '\u20D0', '\uFE20', // marks outside the accepted block
            '\u1D00', '\u1F00', '\u2C60', '\uA722', '\uFF21', '\uFF41', // Latin-looking letters of other blocks
            '\u0660', '\uFF11', '\u2460', // digits and numbers
            '\u3042', '\u30A2', '\u4E00', '\uAC00', // Hiragana, Katakana, Han, Hangul
        )
        for (c in notLatin) assertFalse(PhoneNumberMatcher.isLatinLetter(c), describe(c))
    }

    @Test
    fun percentAndCurrencySymbolsAreInvalidPunctuation() {
        val invalid = charArrayOf(
            '%', '$', '\u00A2', '\u00A3', '\u00A4', '\u00A5', '\u058F', '\u060B', '\u09F2', '\u09F3', '\u0E3F', '\u17DB',
            '\u20A0', '\u20A9', '\u20AC', '\u20B9', '\u20BA', '\u20BD', '\u20BF',
            '\uFDFC', '\uFE69', '\uFF04', '\uFFE0', '\uFFE1', '\uFFE5', '\uFFE6',
        )
        for (c in invalid) assertTrue(PhoneNumberMatcher.isInvalidPunctuationSymbol(c), describe(c))
    }

    @Test
    fun otherSymbolsAreNotInvalidPunctuation() {
        val valid = charArrayOf(
            '#', '+', '-', '.', '/', ':', '^', '~', ' ', '0', 'a', 'E',
            '\u00A0', '\u00A6', '\u00B0', '\u00B1', '\u2030', '\u20D0', '\u2116', '\u2122', '\uFF05', '\uFE6A', '\u066A',
        )
        for (c in valid) assertFalse(PhoneNumberMatcher.isInvalidPunctuationSymbol(c), describe(c))
    }

    @Test
    fun separatorClassCoversSpaceLineAndParagraphSeparators() {
        val breakOnSpace = PhoneNumberMatcher.INNER_MATCHES[5]
        val separators = buildList {
            add(' ')
            add('\u00A0')
            add('\u1680')
            for (c in '\u2000'..'\u200A') add(c)
            add('\u202F')
            add('\u205F')
            add('\u3000')
            add('\u2028')
            add('\u2029')
        }
        for (c in separators) {
            val match = assertNotNull(breakOnSpace.find("12${c}34"), describe(c))
            assertEquals(2, match.start, describe(c))
            assertEquals("34", match.group(1), describe(c))
        }
        // Controls, format characters and other white space are not separators.
        val others = charArrayOf('\t', '\n', '\r', '\u000B', '\u000C', '\u0085', '\u180E', '\u200B', '\u200C', '\u2060', '\uFEFF', '-', '.')
        for (c in others) {
            assertNull(breakOnSpace.find("12${c}34"), describe(c))
            assertEquals("3${c}4", breakOnSpace.find("12 3${c}4")?.group(1), describe(c))
        }
    }

    @Test
    fun innerMatchPatterns() {
        fun groups(index: Int): (String) -> List<String?> =
            { input -> PhoneNumberMatcher.INNER_MATCHES[index].findAll(input).map { it.group(1) }.toList() }
        val slash = groups(0)
        val bracket = groups(1)
        val hyphen = groups(2)
        val wideHyphen = groups(3)
        val fullStop = groups(4)
        val space = groups(5)
        assertEquals(6, PhoneNumberMatcher.INNER_MATCHES.size)

        assertEquals(listOf("332-445-1234"), slash("651-234-2345/332-445-1234"))
        assertEquals(listOf("332/445"), slash("651//332/445"))
        assertEquals(listOf(""), slash("651/"))
        // An unescaped dot stops at line terminators.
        assertEquals(listOf("23"), slash("1/23\n45"))
        assertEquals(listOf("23"), slash("1/23\r45"))
        assertEquals(listOf("23"), slash("1/23\u008545"))
        assertEquals(listOf("23"), slash("1/23\u202845"))
        assertEquals(listOf("23"), slash("1/23\u202945"))
        assertEquals(listOf("23\t45\u000B6"), slash("1/23\t45\u000B6"))

        assertEquals(listOf("(650) 223 3345 ", "(754) 223 3321"), bracket("(650) 223 3345 (754) 223 3321"))
        assertEquals(emptyList(), bracket("650) 223 3345"))

        assertEquals(listOf("332-445-1234 is my number."), hyphen("12345 - 332-445-1234 is my number."))
        assertEquals(listOf("332"), hyphen("12345 -332"))
        assertEquals(listOf("332"), hyphen("12345-\u00A0\u3000332"))
        assertEquals(emptyList(), hyphen("12345-332-445"))

        for (c in charArrayOf('\u2012', '\u2013', '\u2014', '\u2015', '\uFF0D')) {
            assertEquals(listOf("332 445"), wideHyphen("12345$c 332 445"), describe(c))
            assertEquals(listOf("332"), wideHyphen("12345${c}332"), describe(c))
        }
        assertEquals(emptyList(), wideHyphen("12345-332\u2010445\u2011667\u2212889"))

        assertEquals(listOf("332-445-1234 is my number"), fullStop("12345. 332-445-1234 is my number."))
        assertEquals(listOf("23", "45"), fullStop("1..23.\u200945"))
        assertEquals(emptyList(), fullStop("12345."))

        assertEquals(listOf("8002341234"), space("3324451234 8002341234"))
        assertEquals(listOf("2", "3-4"), space("1  2\u00A0 3-4"))
    }

    @Test
    fun publicationPagesPattern() {
        val pattern = PhoneNumberMatcher.PUB_PAGES
        assertNotNull(pattern.find("211-227 (2003)"))
        assertNotNull(pattern.find("211--227(2003"))
        assertNotNull(pattern.find("12345-12345 \t\n\r(1"))
        assertNotNull(pattern.find("1-2\u000B\u000C(1"))
        assertNull(pattern.find("211-227     (2003)"))
        assertNull(pattern.find("211-227\u00A0(2003)"))
        assertNull(pattern.find("211-227\u3000(2003)"))
        assertNull(pattern.find("211-227 2003"))
        assertNull(pattern.find("211 227 (2003)"))
        // Only ASCII digits count.
        assertNull(pattern.find("\uFF12\uFF11\uFF11-\uFF12\uFF12\uFF17 (\uFF12\uFF10\uFF10\uFF13)"))
    }

    @Test
    fun slashSeparatedDatesPattern() {
        val pattern = PhoneNumberMatcher.SLASH_SEPARATED_DATES
        for (date in listOf("3/10/2011", "31/10/96", "08/31/95", "1/1/11", "12/31/1999")) assertNotNull(pattern.find(date), date)
        for (text in listOf("3/10", "40/40/2011", "3-10-2011", "3/10/1", "\uFF13/\uFF11\uFF10/\uFF19\uFF16")) {
            assertNull(pattern.find(text), text)
        }
    }

    @Test
    fun timeStampPatterns() {
        val timeStamps = PhoneNumberMatcher.TIME_STAMPS
        for (text in listOf("2012-01-02 08", "2012/01/02 08", "20120102 08", "2012-01-02   23", "1999-12-31 00", "552012-01-02 08")) {
            assertNotNull(timeStamps.find(text), text)
        }
        // The hour must end the text.
        for (text in listOf("2012-01-02 08:00", "2012-01-02 08 ", "2012-01-02 081", "2012-01-02", "3012-01-02 08", "2012-21-02 08",
            "2012-01-42 08", "2012-01-02 38", "2012-01-02\u00A008", "2012-01-02\t08", "2012.01.02 08")) {
            assertNull(timeStamps.find(text), text)
        }

        val suffix = PhoneNumberMatcher.TIME_STAMPS_SUFFIX
        assertNotNull(suffix.lookingAt(":00"))
        assertNotNull(suffix.lookingAt(":59"))
        assertNull(suffix.lookingAt(":60"))
        assertNull(suffix.lookingAt(":0"))
        assertNull(suffix.lookingAt(" :00"))
        assertNull(suffix.lookingAt(":\uFF10\uFF10"))
    }

    @Test
    fun matchingBracketsPattern() {
        val pattern = PhoneNumberMatcher.MATCHING_BRACKETS
        val balanced = listOf(
            "650 253 0000", "(650) 253 0000", "650) 253 0000", "(650 253 0000", "[650] 253 0000",
            "\uFF08650\uFF09 253 0000", "\uFF3B650\uFF3D 253 0000", "(650] 253 0000",
            "(1) 2 (3) 4", "1) 2 (3)(4)(5) 6", "1 (2)(3)(4) 5", "650 253) 0000", "650 253\uFF09 0000", "(650)1",
        )
        for (text in balanced) assertTrue(pattern.matches(text), text)
        val unbalanced = listOf(
            "", "()", "(650)", "650 (253 0000", "650 ((253) 0000", "650 () 253", "650 253 0000)",
            "(1) (2) (3) (4)", "1 (2)(3)(4)(5)", "650 \uFF08253 0000", "650 \uFF3B253 0000",
        )
        for (text in unbalanced) assertFalse(pattern.matches(text), text)
    }

    @Test
    fun leadClassPattern() {
        val pattern = PhoneNumberMatcher.LEAD_CLASS
        for (c in charArrayOf('(', '[', '\uFF08', '\uFF3B', '+', '\uFF0B')) assertNotNull(pattern.lookingAt("${c}1"), describe(c))
        for (c in charArrayOf(')', ']', '\uFF09', '\uFF3D', '-', '1', ' ', '{', '\\')) assertNull(pattern.lookingAt("${c}1"), describe(c))
        assertNull(pattern.lookingAt("1+"))
    }

    @Test
    fun candidatePattern() {
        val pattern = PhoneNumberMatcher.PATTERN
        fun candidate(text: String): String? = pattern.find(text)?.value

        assertEquals("650-253-0000", candidate("Call 650-253-0000 now"))
        assertEquals("+1 (650) 253-0000", candidate("at +1 (650) 253-0000."))
        assertEquals("((650) 253-0000", candidate("at ((650) 253-0000."))
        assertEquals("++1 650", candidate("+++1 650"))
        assertEquals("[650] 253.0000", candidate("x [650] 253.0000 ]"))
        // No white space at the start or end, and at most four punctuation characters in a row.
        assertEquals("1 2", candidate(" 1 2 "))
        assertEquals("1 -- 2", candidate("1 -- 2"))
        assertEquals("1", candidate("1 --- 2"))
        // At most 21 blocks of at most 20 digits each.
        assertEquals("1".repeat(420), candidate("1".repeat(500)))
        assertEquals(List(21) { "1" }.joinToString(" "), candidate(List(30) { "1" }.joinToString(" ")))
        // Decimal digits of any script, and full-width punctuation.
        assertEquals("\uFF16\uFF15\uFF10\uFF0D\uFF12\uFF15\uFF13", candidate("\u662F\uFF16\uFF15\uFF10\uFF0D\uFF12\uFF15\uFF13\u662F"))
        assertEquals("\u0661\u0662\u0663 \u0664\u0665", candidate("\u0661\u0662\u0663 \u0664\u0665"))
        assertEquals("\uFF0B1\u3000\uFF08650\uFF09\u3000253", candidate("\uFF0B1\u3000\uFF08650\uFF09\u3000253\uFF09"))
        // 'x' is punctuation, in either case, but other letters are not.
        assertEquals("011xx5481429712", candidate("011xx5481429712"))
        assertEquals("011XX5481429712", candidate("011XX5481429712"))
        assertEquals("011", candidate("011ab5481429712"))
        // Extensions, ignoring case; a lone comma or semicolon does not introduce one.
        assertEquals("650 253 0000 ext. 123", candidate("650 253 0000 ext. 123 "))
        assertEquals("650 253 0000 EXT. 123", candidate("650 253 0000 EXT. 123 "))
        assertEquals("650 253 0000 Extensi\u00D3n 123", candidate("650 253 0000 Extensi\u00D3n 123"))
        assertEquals("650 253 0000;ext=123", candidate("650 253 0000;ext=123"))
        assertEquals("650 253 0000 #123", candidate("650 253 0000 #123"))
        assertEquals("650 253 0000 ext 123#", candidate("650 253 0000 ext 123#"))
        assertEquals("650 253 0000 \u0434\u043E\u0431 123", candidate("650 253 0000 \u0434\u043E\u0431 123"))
        assertEquals("650 253 0000", candidate("650 253 0000, 123"))
        assertEquals("650 253 0000", candidate("650 253 0000;123"))
        assertNull(candidate("no digits here"))
        // Searching from an index.
        assertEquals(6, pattern.find("12345 67890", 6)?.start)
        assertEquals("345", pattern.find("12345a", 2)?.value)
    }

    @Test
    fun numbersAreSplitOnEverySeparatorCharacter() {
        // Two valid numbers that are no number together, separated by each separator character.
        for (c in charArrayOf(' ', '\u00A0', '\u3000')) {
            val text = "4156667777${c}8004431223"
            val matches = util.findNumbers(text, "US").map { it.rawString }.toList()
            assertEquals(listOf("4156667777", "8004431223"), matches, describe(c))
        }
    }

    @Test
    fun surroundingCharactersAreJudgedByTheTargetsUnicodeTables() {
        val number = "415-666-7777"
        fun found(text: String): List<String> = util.findNumbers(text, "US", Leniency.VALID).map { it.rawString }.toList()

        for (c in charArrayOf('\u00FF', '\u017F', '\u024F', '\u1E9E', '\u0308', '\u20AC', '\u20B9', '\uFF04', '%')) {
            assertEquals(emptyList(), found("$c$number"), "before, " + describe(c))
            assertEquals(emptyList(), found("$number$c"), "after, " + describe(c))
        }
        for (c in charArrayOf('\u03B1', '\u0430', '\u4E00', '\u00D7', '\u00B0', '\uFF05', '\u0250', '\uFF41', '#', ':')) {
            assertEquals(listOf(number), found("$c$number"), "before, " + describe(c))
            assertEquals(listOf(number), found("$number$c"), "after, " + describe(c))
        }
    }
}

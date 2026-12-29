package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.PhoneNumberUtil
import net.momsplate.kmpphonenumber.internal.regex.Pattern
import net.momsplate.kmpphonenumber.testing.testMetadataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Exercises every hand-written pattern of [PhoneNumberUtil] on the regex engine of the target
 * under test, so that an engine which reads one of them differently fails here.
 */
class HandWrittenPatternsTest {
    private val util = PhoneNumberUtil(testMetadataSource)

    /** Returns what is left of [text] and the extension stripped from it. */
    private fun stripExtension(text: String): Pair<String, String> {
        val number = StringBuilder(text)
        val extension = util.maybeStripExtension(number)
        return number.toString() to extension
    }

    @Test
    fun viableNumberPatternAcceptsAsciiNumbers() {
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1+1+1"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("80+0"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("00"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("111"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("0800-4-pizza"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("0800-4-PIZZA"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("08-PIZZA"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("8-PIZZA"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("12. March"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("++1 (650) 253-0000"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+81 *2345"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("030/1234 [5]~6.7"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("650 253 0000\n"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("650&253"))
    }

    @Test
    fun viableNumberPatternAcceptsNonAsciiNumbers() {
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("1\u300034"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("1\u30003+4"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("\uFF081\uFF09\u30003456789"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+1\uFF09\u30003456789"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("\uFF0B\uFF11\u3000\uFF08\uFF16\uFF15\uFF10\uFF09\u3000\uFF12\uFF15\uFF13\u30FC\uFF10\uFF10\uFF10\uFF10"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("\u1811 \u1816\u1815\u1810 \u1812\u1815\u1813 \u1810\u1810\u1810\u1810"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("\u0661\u0662"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("1 (650) 253\u00AD-0000"))
    }

    @Test
    fun viableNumberPatternAcceptsATrailingExtension() {
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("03 331 6005 ext 3456"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+44-2034567890;ext=456"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("8 (423) 202-25-11, \u0434\u043E\u0431. 100"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+12679000000,,123456789012345#"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("+12679000000,,1234567890123456#"))
        assertFalse(PhoneNumberUtil.isViablePhoneNumber("+6433316005;ext=012345678901234567890"))
        assertTrue(PhoneNumberUtil.isViablePhoneNumber("+6433316005;ext=01234567890123456789"))
    }

    @Test
    fun viableNumberPatternSourceCompilesOnItsOwn() {
        val pattern = Pattern.compile(PhoneNumberUtil.VALID_PHONE_NUMBER, PhoneNumberUtil.REGEX_FLAGS_IGNORE_CASE)
        assertTrue(pattern.matches("15"))
        assertTrue(pattern.matches("\uFF11\uFF15"))
        assertFalse(pattern.matches("1-5"))
        assertTrue(pattern.matches("+1 (650) 253-0000"))
        assertTrue(pattern.matches("1-800-FLOWERS"))
        assertFalse(pattern.matches("1-800-FLOWERS;5"))
        assertEquals(13, pattern.lookingAt("+650 253 0000;5")?.end)
        // The two-digit alternative comes first, as upstream.
        assertEquals(2, pattern.lookingAt("650 253 0000")?.end)
    }

    @Test
    fun extensionPatternRecognizesExplicitLabels() {
        assertEquals("03 331 6005" to "3456", stripExtension("03 331 6005 ext 3456"))
        assertEquals("03 331 6005" to "3456", stripExtension("03 331 6005 EXT. 3456"))
        assertEquals("03 3316005" to "1", stripExtension("03 3316005ext:1"))
        assertEquals("03 3316005" to "12345678901234567890", stripExtension("03 3316005 xtn:12345678901234567890"))
        assertEquals("03 3316005" to "12345678901234567890", stripExtension("03 3316005 extension\t12345678901234567890"))
        assertEquals("03 3316005" to "12345678901234567890", stripExtension("03 3316005 xtensio:12345678901234567890"))
        assertEquals("03 3316005" to "12345678901234567890", stripExtension("03 3316005 xtensi\u00F3n, 12345678901234567890#"))
        assertEquals("03 3316005" to "12345678901234567890", stripExtension("03 3316005extension.12345678901234567890"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 , ext 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ,extension 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ,extensi\u00F3n 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ,extensio\u0301n 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ,EXTENSI\u00D3N 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ext: 7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ext\uFF0E\u00A07246433"))
        assertEquals("+34 91 123 4567" to "12", stripExtension("+34 91 123 4567 anexo 12"))
        assertEquals("+34 91 123 4567" to "12", stripExtension("+34 91 123 4567 Anexo 12"))
        assertEquals("+1 (645) 123 1234" to "910", stripExtension("+1 (645) 123 1234 ext. 910#"))
    }

    @Test
    fun extensionPatternRecognizesNonAsciiLabels() {
        assertEquals("+442034567890" to "456", stripExtension("+442034567890\uFF45\uFF58\uFF54\uFF4E456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890\uFF58\uFF54\uFF4E456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890\uFF58\uFF54456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890\uFF25\uFF38\uFF34\uFF2E456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890\uFF58456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890 \uFF49\uFF4E\uFF54 456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890 \uFF03456"))
        assertEquals("+442034567890" to "456", stripExtension("+442034567890 \uFF5E456"))
        assertEquals("8 (423) 202-25-11" to "100", stripExtension("8 (423) 202-25-11, \u0434\u043E\u0431. 100"))
        assertEquals("8 (423) 202-25-11" to "100", stripExtension("8 (423) 202-25-11 \u0434\u043E\u0431. 100"))
        assertEquals("8 (423) 202-25-11" to "100", stripExtension("8 (423) 202-25-11, \u0434\u043E\u0431 100"))
        assertEquals("8 (423) 202-25-11" to "100", stripExtension("8 (423) 202-25-11\u0434\u043E\u0431100"))
        assertEquals("8 (423) 202-25-11" to "100", stripExtension("8 (423) 202-25-11, \u0414\u041E\u0411. 100"))
        assertEquals("03 3316005" to "\uFF11\uFF12", stripExtension("03 3316005 ext \uFF11\uFF12"))
    }

    @Test
    fun extensionPatternRecognizesAmbiguousAndAutoDialingForms() {
        assertEquals("03-3316005" to "3456", stripExtension("03-3316005x3456"))
        assertEquals("03-3316005" to "3456", stripExtension("03-3316005 int.3456"))
        assertEquals("03 3316005" to "3456", stripExtension("03 3316005 #3456"))
        assertEquals("0~0 1800 7493 5247" to "1234", stripExtension("0~0 1800 7493 5247 ~1234"))
        assertEquals("+44 2034567890" to "456", stripExtension("+44 2034567890 X  456"))
        assertEquals("+44 2034567890" to "456", stripExtension("+44 2034567890  X 456"))
        assertEquals("+44-2034567890" to "456", stripExtension("+44-2034567890;ext=456"))
        assertEquals("03 3316005" to "123456789", stripExtension("03 3316005 x. 123456789"))
        assertEquals("03 3316005" to "123456789", stripExtension("03 3316005 #123456789#"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 ;7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355;7246433"))
        assertEquals("(800) 901-3355" to "7246433", stripExtension("(800) 901-3355 , 7246433"))
        assertEquals("+12679000000" to "123456789012345", stripExtension("+12679000000,,123456789012345#"))
        assertEquals("+12679000000" to "123456789012345", stripExtension("+12679000000;123456789012345#"))
        assertEquals("+1 (645) 123 1234" to "910", stripExtension("+1 (645) 123 1234-910#"))
        assertEquals("+1123-456-7890" to "666666", stripExtension("+1123-456-7890 666666#"))
        assertEquals("+11234567890" to "6", stripExtension("+11234567890-6#"))
    }

    @Test
    fun extensionPatternRejectsWhatIsNotAnExtension() {
        assertEquals("03 331 6005" to "", stripExtension("03 331 6005"))
        assertEquals("1800 six-flags" to "", stripExtension("1800 six-flags"))
        // Too many digits for the label, so the number is left alone.
        assertEquals("+1123-456-7890 7777777#" to "", stripExtension("+1123-456-7890 7777777#"))
        // What precedes the extension must be a viable number.
        assertEquals("1 ext 3456" to "", stripExtension("1 ext 3456"))
        // The extension must be at the end.
        assertEquals("03 331 6005 ext 3456 or so" to "", stripExtension("03 331 6005 ext 3456 or so"))
    }

    @Test
    fun extensionPatternEndAnchorBehavesLikeJavaDollar() {
        assertEquals("+44 2034567890" to "456", stripExtension("+44 2034567890x456\n"))
        assertEquals("+44 2034567890" to "456", stripExtension("+44 2034567890x456\r\n"))
        assertEquals("+44 2034567890" to "456", stripExtension("+44 2034567890x456\u2028"))
        assertEquals("+44 2034567890x456\n\n" to "", stripExtension("+44 2034567890x456\n\n"))
        assertEquals("+44 2034567890x456\na" to "", stripExtension("+44 2034567890x456\na"))
    }

    @Test
    fun extensionPatternCapturesExactlyOneGroupPerAlternative() {
        val match = assertNotNull(PhoneNumberUtil.EXTN_PATTERN.find("03-3316005x3456"))
        assertEquals(6, match.groupCount)
        assertEquals(10, match.start)
        assertEquals(listOf(null, null, "3456", null, null, null), (1..6).map { match.group(it) })
    }

    @Test
    fun extensionPatternForMatchingOmitsAutoDialingForms() {
        val forMatching = Pattern.compile(PhoneNumberUtil.EXTN_PATTERNS_FOR_MATCHING, PhoneNumberUtil.REGEX_FLAGS_IGNORE_CASE)
        val forParsing = Pattern.compile(PhoneNumberUtil.createExtnPattern(true), PhoneNumberUtil.REGEX_FLAGS_IGNORE_CASE)
        for (text in listOf(";ext=123", " ext. 123", "x123", " X 123", "\u0434\u043E\u0431 123", " 123#")) {
            assertTrue(forMatching.matches(text), text)
            assertTrue(forParsing.matches(text), text)
        }
        for (text in listOf(";123", ",,123", " , 123")) {
            assertFalse(forMatching.matches(text), text)
            assertTrue(forParsing.matches(text), text)
        }
        assertEquals(4, forMatching.matchEntire("x123")?.groupCount)
    }

    @Test
    fun plusCharsPatternMatchesAsciiAndFullWidthPlus() {
        assertEquals(1, PhoneNumberUtil.PLUS_CHARS_PATTERN.lookingAt("+64")?.end)
        assertEquals(3, PhoneNumberUtil.PLUS_CHARS_PATTERN.lookingAt("+\uFF0B+64")?.end)
        assertEquals(1, PhoneNumberUtil.PLUS_CHARS_PATTERN.lookingAt("\uFF0B64")?.end)
        assertNull(PhoneNumberUtil.PLUS_CHARS_PATTERN.lookingAt("64+"))
    }

    @Test
    fun separatorPatternMatchesEveryPunctuationCharacter() {
        val punctuation = "-x\u2010\u2011\u2012\u2013\u2014\u2015\u2212\u30FC\uFF0D\uFF0E\uFF0F \u00A0\u00AD\u200B\u2060\u3000" +
            "()\uFF08\uFF09\uFF3B\uFF3D.[]/~\u2053\u223C\uFF5E"
        for (c in punctuation) assertTrue(PhoneNumberUtil.SEPARATOR_PATTERN.matches(c.toString()), "U+${c.code.toString(16)}")
        assertTrue(PhoneNumberUtil.SEPARATOR_PATTERN.matches(punctuation))
        for (c in "0a+*#,;:\\X_\u2016\uFF0C") assertFalse(PhoneNumberUtil.SEPARATOR_PATTERN.matches(c.toString()), "U+${c.code.toString(16)}")
        assertEquals("650-253-0000", PhoneNumberUtil.SEPARATOR_PATTERN.replaceAll("650 253-0000", "-"))
        assertEquals("-03-1234-5678", PhoneNumberUtil.SEPARATOR_PATTERN.replaceAll("\uFF0803\uFF09\u30001234\uFF0D5678", "-"))
        assertEquals(2, PhoneNumberUtil.SEPARATOR_PATTERN.lookingAt("( 30/1234")?.end)
        assertNull(PhoneNumberUtil.SEPARATOR_PATTERN.lookingAt("30/1234"))
        assertTrue(Pattern.compile("[${PhoneNumberUtil.VALID_PUNCTUATION}]{3}").matches("-]["))
    }

    @Test
    fun secondNumberStartPatternFindsASecondExtension() {
        assertEquals(18, PhoneNumberUtil.SECOND_NUMBER_START_PATTERN.find("(212)123-1234 x508/x1234")?.start)
        assertEquals(18, PhoneNumberUtil.SECOND_NUMBER_START_PATTERN.find("(212)123-1234 x508/ x1234")?.start)
        assertEquals(18, PhoneNumberUtil.SECOND_NUMBER_START_PATTERN.find("(212)123-1234 x508\\x1234")?.start)
        assertNull(PhoneNumberUtil.SECOND_NUMBER_START_PATTERN.find("(212)123-1234 x508/1234"))
        assertNull(PhoneNumberUtil.SECOND_NUMBER_START_PATTERN.find("030/1234"))
    }

    @Test
    fun unwantedEndCharsAreEverythingButLettersNumbersAndHash() {
        assertEquals(14, PhoneNumberUtil.indexOfUnwantedEndChars("(650) 253-0000..- .."))
        assertEquals(14, PhoneNumberUtil.indexOfUnwantedEndChars("(650) 253-0000."))
        assertEquals(14, PhoneNumberUtil.indexOfUnwantedEndChars("(650) 253-0000\u200F"))
        assertEquals(14, PhoneNumberUtil.indexOfUnwantedEndChars("(650) 253-0000 \n"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("(650) 253-0000"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("1234 ext 5#"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("0800 FOR PIZZA"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("\uFF11\uFF12\uFF13"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("123 \u0434\u043E\u0431"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("123 \u4E2D"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("123\u00BD"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("123\u2167"))
        assertEquals(3, PhoneNumberUtil.indexOfUnwantedEndChars("123 \uD83D\uDE00"))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars("123\uD840\uDC00"))
        assertEquals(3, PhoneNumberUtil.indexOfUnwantedEndChars("123\uDC00"))
        assertEquals(0, PhoneNumberUtil.indexOfUnwantedEndChars("...."))
        assertEquals(-1, PhoneNumberUtil.indexOfUnwantedEndChars(""))
    }

    @Test
    fun extractPossibleNumberTrimsBothEnds() {
        assertEquals("0800-345-600", PhoneNumberUtil.extractPossibleNumber("Tel:0800-345-600").toString())
        assertEquals("0800 FOR PIZZA", PhoneNumberUtil.extractPossibleNumber("Tel:0800 FOR PIZZA").toString())
        assertEquals("+800-345-600", PhoneNumberUtil.extractPossibleNumber("Tel:+800-345-600").toString())
        assertEquals("\uFF10\uFF12\uFF13", PhoneNumberUtil.extractPossibleNumber("\uFF10\uFF12\uFF13").toString())
        assertEquals("\uFF11\uFF12\uFF13", PhoneNumberUtil.extractPossibleNumber("Num-\uFF11\uFF12\uFF13").toString())
        assertEquals("", PhoneNumberUtil.extractPossibleNumber("Num-....").toString())
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000").toString())
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000..- ..").toString())
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000.").toString())
        assertEquals("650) 253-0000", PhoneNumberUtil.extractPossibleNumber("(650) 253-0000\u200F").toString())
        assertEquals("\uFF0B64 3", PhoneNumberUtil.extractPossibleNumber("Tel: \uFF0B64 3").toString())
        assertEquals("212)123-1234 x508", PhoneNumberUtil.extractPossibleNumber("(212)123-1234 x508/x1234").toString())
    }

    @Test
    fun splitOnNonDigitsFollowsJavaSplit() {
        assertEquals(listOf("", "41", "44", "668", "18", "00"), PhoneNumberUtil.splitOnNonDigits("+41 44 668 18 00"))
        assertEquals(listOf("123"), PhoneNumberUtil.splitOnNonDigits("123"))
        assertEquals(listOf("12"), PhoneNumberUtil.splitOnNonDigits("12-"))
        assertEquals(listOf("12", "34"), PhoneNumberUtil.splitOnNonDigits("12-/34"))
        assertEquals(listOf(""), PhoneNumberUtil.splitOnNonDigits(""))
        assertEquals(emptyList(), PhoneNumberUtil.splitOnNonDigits("--"))
        assertEquals(listOf("", "1"), PhoneNumberUtil.splitOnNonDigits("\uFF111"))
    }

    @Test
    fun rfc3966GlobalNumberDigitsPattern() {
        for (context in listOf("+64", "+64-3", "+(555)", "+-1-2.3()", "+\uFF16\uFF14")) {
            assertTrue(PhoneNumberUtil.RFC3966_GLOBAL_NUMBER_DIGITS_PATTERN.matches(context), context)
        }
        for (context in listOf("+", "64", "++64", "+abc", "+64 3", "+-.()", "+64\n")) {
            assertFalse(PhoneNumberUtil.RFC3966_GLOBAL_NUMBER_DIGITS_PATTERN.matches(context), context)
        }
    }

    @Test
    fun rfc3966DomainNamePattern() {
        for (context in listOf("abc.nz", "www.PHONE-numb3r.com", "a", "3phone.J.", "a--z", "www.google.com", "1234.com")) {
            assertTrue(PhoneNumberUtil.RFC3966_DOMAINNAME_PATTERN.matches(context), context)
        }
        for (context in listOf(".", "3phone", "a-.nz", "a{b}c", "-a.nz", "a..nz", "abc.nz;", "64")) {
            assertFalse(PhoneNumberUtil.RFC3966_DOMAINNAME_PATTERN.matches(context), context)
        }
    }

    @Test
    fun singleInternationalPrefixPattern() {
        for (prefix in listOf("011", "00", "8~10", "0~0", "8\uFF5E10")) {
            assertTrue(PhoneNumberUtil.SINGLE_INTERNATIONAL_PREFIX.matches(prefix), prefix)
        }
        for (prefix in listOf("00[39]", "0(?:0|11)", "001[14-689]|14(?:1[14]|34|4[17]|[56]6|7[47]|88)0011", "~10", "8~", "")) {
            assertFalse(PhoneNumberUtil.SINGLE_INTERNATIONAL_PREFIX.matches(prefix), prefix)
        }
    }

    @Test
    fun firstGroupPatterns() {
        assertEquals("0\$1 \$2-\$3", PhoneNumberUtil.FIRST_GROUP_PATTERN.replaceFirst("\$1 \$2-\$3", "0\$1"))
        assertEquals("0\$2 15 \$3-\$4", PhoneNumberUtil.FIRST_GROUP_PATTERN.replaceFirst("\$2 15 \$3-\$4", "0\$1"))
        assertEquals("(\$1) 14 \$2", PhoneNumberUtil.FIRST_GROUP_PATTERN.replaceFirst("\$1 \$2", "(\$1) 14"))
        for (rule in listOf("", "\$1", "(\$1)", "(\$1", "\$1)")) assertTrue(PhoneNumberUtil.formattingRuleHasFirstGroupOnly(rule), rule)
        for (rule in listOf("0\$1", "(0\$1)", "\$1 x", "\$2", "((\$1))")) assertFalse(PhoneNumberUtil.formattingRuleHasFirstGroupOnly(rule), rule)
    }
}

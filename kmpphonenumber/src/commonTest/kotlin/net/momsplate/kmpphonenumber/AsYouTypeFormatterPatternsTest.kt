package net.momsplate.kmpphonenumber

import net.momsplate.kmpphonenumber.internal.regex.Pattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Exercises every hand-written pattern of [AsYouTypeFormatter], and the pattern text it derives
 * from metadata, on the regex engine of the target under test, so that an engine which reads one
 * of them differently fails here.
 */
class AsYouTypeFormatterPatternsTest {
    private val placeholder = AsYouTypeFormatter.DIGIT_PLACEHOLDER

    @Test
    fun eligibleFormatPatternAcceptsGroupsSeparatedByPunctuation() {
        val eligible = AsYouTypeFormatter.ELIGIBLE_FORMAT_PATTERN
        assertTrue(eligible.matches("\$1"))
        assertTrue(eligible.matches("\$1\$2"))
        assertTrue(eligible.matches("\$1 \$2 \$3"))
        assertTrue(eligible.matches("\$1-\$2-\$3"))
        assertTrue(eligible.matches("(\$1) \$2-\$3"))
        assertTrue(eligible.matches("\$1 \$2 \$3 \$4 \$5"))
        assertTrue(eligible.matches("\$1.\$2/\$3"))
        assertTrue(eligible.matches("[\$1]~\$2"))
        assertTrue(eligible.matches("\$1 x\$2"))
        assertTrue(eligible.matches("\$1\u00A0\$2\u2010\$3\uFF0D\$4\u3000\$5"))
        assertTrue(eligible.matches("\uFF08\$1\uFF09\u30FC\$2\uFF3B\$3\uFF3D\uFF5E\$4"))
        assertTrue(eligible.matches("\$1 \$3 \$2"))
    }

    @Test
    fun eligibleFormatPatternRejectsOtherFormats() {
        val eligible = AsYouTypeFormatter.ELIGIBLE_FORMAT_PATTERN
        assertFalse(eligible.matches(""))
        assertFalse(eligible.matches("*\$1"))
        assertFalse(eligible.matches("\$1*\$2"))
        assertFalse(eligible.matches("\$2 \$1"))
        assertFalse(eligible.matches("\$2"))
        assertFalse(eligible.matches("15 \$1"))
        assertFalse(eligible.matches("\$1 15 \$2"))
        assertFalse(eligible.matches("\$1 \$22"))
        assertFalse(eligible.matches("\$1 \$"))
        assertFalse(eligible.matches("\$1 \$\u0663"))
        assertFalse(eligible.matches("\$1,\$2"))
        assertFalse(eligible.matches("\$1 ext \$2"))
        assertFalse(eligible.matches("\$1\n"))
        assertFalse(eligible.matches("\$1 \$2\n"))
    }

    @Test
    fun nationalPrefixSeparatorsPatternFindsHyphenOrSpace() {
        val separators = AsYouTypeFormatter.NATIONAL_PREFIX_SEPARATORS_PATTERN
        assertEquals(3, separators.find("\$NP \$FG")?.start)
        assertEquals(3, separators.find("\$NP-\$FG")?.start)
        assertEquals(5, separators.find("(\$NP) \$FG")?.start)
        assertNull(separators.find("\$NP\$FG"))
        assertNull(separators.find("(\$NP\$FG)"))
        assertNull(separators.find("\$NP\u00A0\$FG"))
        assertNull(separators.find("\$NP\u2010\$FG"))
        assertNull(separators.find("\$NP\u2008\$FG"))
        assertNull(separators.find(""))
    }

    @Test
    fun digitPatternFindsOnlyThePlaceholder() {
        val digit = AsYouTypeFormatter.DIGIT_PATTERN
        assertEquals("\u2008", placeholder)
        val template = "65$placeholder $placeholder$placeholder$placeholder-$placeholder"
        val first = assertNotNull(digit.find(template))
        assertEquals(2, first.start)
        assertEquals(3, first.end)
        assertEquals(4, digit.find(template, 3)?.start)
        assertEquals(4, digit.find(template, 4)?.start)
        assertEquals(8, digit.find(template, 7)?.start)
        assertNull(digit.find(template, 9))
        assertNull(digit.find(""))
        // Neither an ordinary space nor any other space character stands for a digit.
        assertNull(digit.find("650 253-0000 \u00A0\u2007\u2009\u3000\t"))
        assertEquals("659 $placeholder", digit.replaceFirst("65$placeholder $placeholder", "9"))
    }

    @Test
    fun templateIsBuiltFromANumberPatternAndFormat() {
        val format = NumberFormat(pattern = "(\\d{3})(\\d{3})(\\d{4})", format = "(\$1) \$2-\$3")
        val longest = "999999999999999"
        val number = assertNotNull(format.compiledPattern.find(longest)).value
        assertEquals("9999999999", number)
        val template = format.compiledPattern.replaceAll(number, format.format).replace("9", placeholder)
        assertEquals("($placeholder$placeholder$placeholder) $placeholder$placeholder$placeholder-$placeholder$placeholder$placeholder$placeholder", template)

        val variable = NumberFormat(pattern = "(\\d{2})(\\d{3,4})(\\d{4})", format = "\$1 \$2 \$3")
        assertEquals("9999999999", variable.compiledPattern.find(longest)?.value)
        val alternatives = NumberFormat(pattern = "(1[5-7]\\d|9)(\\d{4})(\\d{2,4})", format = "\$1-\$2-\$3")
        assertEquals("999999999", alternatives.compiledPattern.find(longest)?.value)
        assertEquals("9-9999-9999", alternatives.compiledPattern.replaceAll("999999999", alternatives.format))
    }

    @Test
    fun internationalPrefixPatternIsPrecededByAPlusSignAlternative() {
        fun idd(internationalPrefix: String) = Pattern.compile("\\" + PhoneNumberUtil.PLUS_SIGN + "|" + internationalPrefix)

        val australia = idd("001[12]")
        assertEquals(1, australia.lookingAt("+61")?.end)
        assertEquals(4, australia.lookingAt("00116")?.end)
        assertEquals(4, australia.lookingAt("0012")?.end)
        assertNull(australia.lookingAt("0013"))
        assertNull(australia.lookingAt("001"))
        assertNull(australia.lookingAt("\uFF0B61"))
        assertNull(australia.lookingAt("6+1"))

        val korea = idd("00(?:[124-68]|[37]\\d{2})")
        assertEquals(3, korea.lookingAt("0018")?.end)
        assertEquals(5, korea.lookingAt("003001")?.end)
        assertNull(korea.lookingAt("0030"))
        assertNull(korea.lookingAt("00\u0663"))

        val unknownRegion = idd("NA")
        assertEquals(1, unknownRegion.lookingAt("+48")?.end)
        assertNull(unknownRegion.lookingAt("0048"))
        assertNull(unknownRegion.lookingAt("\u00004"))
    }
}

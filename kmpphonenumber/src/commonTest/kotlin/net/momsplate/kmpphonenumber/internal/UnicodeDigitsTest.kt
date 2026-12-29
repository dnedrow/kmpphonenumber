package net.momsplate.kmpphonenumber.internal

import net.momsplate.kmpphonenumber.internal.regex.Pattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnicodeDigitsTest {

    @Test
    fun digitValueCoversEveryScript() {
        assertEquals(0, UnicodeDigits.digitValue('0'))
        assertEquals(9, UnicodeDigits.digitValue('9'))
        assertEquals(3, UnicodeDigits.digitValue('\u0663')) // Arabic-Indic
        assertEquals(5, UnicodeDigits.digitValue('\u06F5')) // Eastern Arabic-Indic
        assertEquals(7, UnicodeDigits.digitValue('\u096D')) // Devanagari
        assertEquals(1, UnicodeDigits.digitValue('\uFF11')) // Full-width
        assertEquals(9, UnicodeDigits.digitValue('\uFF19'))
    }

    @Test
    fun nonDigitsAreRejected() {
        for (c in "aZ+- \u00B2\u2460\uFF10".dropLast(1) + "\uFF1A\u065F\u066A") {
            assertEquals(-1, UnicodeDigits.digitValue(c), "U+${c.code.toString(16)}")
            assertFalse(UnicodeDigits.isDigit(c))
        }
    }

    @Test
    fun regexClassAgreesWithDigitValue() {
        val pattern = Pattern.compile("[${UnicodeDigits.regexClass}]")
        for (code in 0..0xFFFF) {
            val c = code.toChar()
            if (c.isSurrogate()) continue
            assertEquals(UnicodeDigits.isDigit(c), pattern.matches(c.toString()), "U+${code.toString(16)}")
        }
        assertTrue(Pattern.compile("[${UnicodeDigits.regexClass}]+").matches("0\u0663\uFF19"))
    }
}

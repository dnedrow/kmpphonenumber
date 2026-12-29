package net.momsplate.kmpphonenumber.internal.regex

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternTest {

    @Test
    fun matchesRequiresTheWholeInput() {
        val pattern = Pattern.compile("\\d{3}")
        assertTrue(pattern.matches("123"))
        assertFalse(pattern.matches("1234"))
        assertFalse(pattern.matches("12"))
        assertFalse(pattern.matches("123\n"))
    }

    @Test
    fun matchesTriesEveryAlternative() {
        // A prefix match would stop at "1"; a whole-input match must backtrack into the second branch.
        val pattern = Pattern.compile("1|12")
        assertTrue(pattern.matches("12"))
        assertEquals(1, pattern.lookingAt("12")?.end)
    }

    @Test
    fun matchesHonorsAnEndAnchorInsideAnAlternative() {
        val pattern = Pattern.compile("([2-9]\\d{6})\$|1")
        assertTrue(pattern.matches("2345678"))
        assertTrue(pattern.matches("1"))
        assertFalse(pattern.matches("23456789"))
        assertEquals("2345678", pattern.matchEntire("2345678")?.group(1))
        assertNull(pattern.matchEntire("1")?.group(1))
    }

    @Test
    fun lookingAtMatchesOnlyAtTheStart() {
        val pattern = Pattern.compile("0(?:(11|343)15)?")
        val match = assertNotNull(pattern.lookingAt("0111599"))
        assertEquals(0, match.start)
        assertEquals(5, match.end)
        assertEquals("01115", match.value)
        assertEquals(1, match.groupCount)
        assertEquals("11", match.group(1))
        assertNull(pattern.lookingAt("90111"))
        assertNull(assertNotNull(pattern.lookingAt("099")).group(1))
    }

    @Test
    fun findSearchesFromTheGivenIndex() {
        val pattern = Pattern.compile("\\d+")
        val first = assertNotNull(pattern.find("ab12cd345"))
        assertEquals(2, first.start)
        assertEquals(4, first.end)
        val second = assertNotNull(pattern.find("ab12cd345", first.end))
        assertEquals("345", second.value)
        assertNull(pattern.find("ab12cd345", 9))
        assertNull(pattern.find("ab", 5))
        assertEquals(listOf("12", "345"), pattern.findAll("ab12cd345").map { it.value }.toList())
    }

    @Test
    fun digitEscapeMatchesOnlyAsciiDigits() {
        assertFalse(Pattern.compile("\\d").matches("\u0663"))
        assertFalse(Pattern.compile("[\\d]").matches("\uFF11"))
        assertTrue(Pattern.compile("[a\\d]+").matches("a1"))
        assertEquals("[0-9]{2}[a0-9]\\\\d", Pattern.rewriteDigitEscapes("\\d{2}[a\\d]\\\\d"))
    }

    @Test
    fun ignoreCaseAppliesToLetters() {
        assertTrue(Pattern.compile("ext", ignoreCase = true).matches("EXT"))
        assertFalse(Pattern.compile("ext").matches("EXT"))
    }

    @Test
    fun replaceFirstExpandsGroupReferences() {
        val pattern = Pattern.compile("(\\d{3})(\\d{3})(\\d{4})")
        assertEquals("(650) 253-0000", pattern.replaceFirst("6502530000", "(\$1) \$2-\$3"))
        assertEquals("x650-253-0000y6502530000", pattern.replaceFirst("x6502530000y6502530000", "\$1-\$2-\$3"))
        assertEquals("unchanged", pattern.replaceFirst("unchanged", "\$1"))
    }

    @Test
    fun replaceAllReplacesEveryMatch() {
        assertEquals("a-b-c", Pattern.compile("\\d+").replaceAll("a1b22c", "-"))
        assertEquals("[1][22]", Pattern.compile("(\\d+)").replaceAll("1 22", "[\$1]").replace(" ", ""))
    }

    @Test
    fun templateFollowsJavaGroupReferenceRules() {
        val oneGroup = Pattern.compile("(\\d)\\d")
        // "$12" is group 1 followed by a literal 2, because there is no group 12.
        assertEquals("12", oneGroup.replaceFirst("19", "\$12"))
        // A group that did not participate expands to nothing.
        assertEquals("[]", Pattern.compile("(a)?b").replaceFirst("b", "[\$1]"))
        // A backslash makes the next character literal.
        assertEquals("\$1", oneGroup.replaceFirst("19", "\\\$1"))
        assertFailsWith<IllegalArgumentException> { oneGroup.replaceFirst("19", "\$2") }
    }
}

package net.momsplate.kmpphonenumber.buildlogic

import java.util.regex.Pattern
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MetadataPatternTest {

    @Test
    fun `allowed constructs are preserved in canonical form`() {
        val patterns = listOf(
            "123",
            "8~10",
            "\\d",
            "[13-689]\\d{9}|2[0-35-9]\\d{8}",
            "(?:0|80)?",
            "(\\d{3})(\\d{3})(\\d{4})",
            "0(?:(11|343|3715)15)?",
            "([2-9]\\d{6})\$|1",
            "\\d{2,}",
            "\\d{4,6}",
            "1\\d*2\\d+",
        )
        for (pattern in patterns) assertEquals(pattern, MetadataPattern.parse(pattern).canonical)
    }

    @Test
    fun `equivalent spellings are rewritten to one canonical form`() {
        assertEquals("[0-9]{2}", MetadataPattern.parse("[\\d]{2}").canonical)
        assertEquals("[1-35]", MetadataPattern.parse("[1-35]").canonical)
    }

    @Test
    fun `samples match their pattern`() {
        val random = Random(42)
        for (pattern in listOf("[13-689]\\d{9}|2[0-35-9]\\d{8}", "0(?:(11|343|3715)15)?", "([2-9]\\d{6})\$|1", "1\\d*2\\d+")) {
            val parsed = MetadataPattern.parse(pattern)
            repeat(50) {
                val sample = parsed.sample(random)
                assertTrue(Pattern.matches(pattern, sample), "'$sample' should match '$pattern'")
            }
        }
    }

    @Test
    fun `disallowed constructs fail and name the offending pattern`() {
        val disallowed = listOf(
            "\\p{Nd}+", "[^0-9]", "a\\d", "\\d+?", "\\d++", "(?=1)\\d", "(?i)1", "\\s", ".", "^1", "[a-z]", "\\d{2", "(1", "[1",
            "1{3,2}", "\$?", "[]",
        )
        for (pattern in disallowed) {
            val failure = assertFailsWith<UnsupportedPatternException>(pattern) { MetadataPattern.parse(pattern) }
            assertEquals(pattern, failure.pattern)
            assertContains(failure.message!!, "'$pattern'")
        }
    }
}

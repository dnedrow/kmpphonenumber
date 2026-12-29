package net.momsplate.kmpphonenumber.internal.regex

import net.momsplate.kmpphonenumber.testing.generated.formatConformanceFixtures
import net.momsplate.kmpphonenumber.testing.generated.regexConformanceFixtures
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Replays, on the current target, what `java.util.regex` did with every upstream metadata pattern
 * when the fixtures were generated. A failure here means this target's regex engine disagrees
 * with the reference for a pattern the library ships.
 */
class RegexConformanceTest {

    @Test
    fun metadataPatternsMatchLikeTheReferenceEngine() {
        val mismatches = mutableListOf<String>()
        var cases = 0
        for (line in regexConformanceFixtures()) {
            val fields = line.split('\t')
            val pattern = Pattern.compile(fields[0])
            for (case in fields.drop(1)) {
                cases++
                val (input, fullMatch, prefixEnd, groups) = case.split(';')
                val expected = "$fullMatch;$prefixEnd;$groups"
                val prefix = pattern.lookingAt(input)
                val actualGroups = prefix?.let { match -> (1..match.groupCount).joinToString(",") { match.group(it) ?: "-" } } ?: ""
                val actual = "${if (pattern.matches(input)) 1 else 0};${prefix?.end ?: -1};$actualGroups"
                if (actual != expected) mismatches += "pattern '${fields[0]}' input '$input': expected $expected but was $actual"
            }
        }
        assertTrue(cases > 10_000, "Expected a full fixture set but only saw $cases cases")
        if (mismatches.isNotEmpty()) fail("${mismatches.size} of $cases cases differ:\n" + mismatches.take(20).joinToString("\n"))
    }

    @Test
    fun formatTemplatesExpandLikeTheReferenceEngine() {
        val mismatches = mutableListOf<String>()
        var cases = 0
        for (line in formatConformanceFixtures()) {
            cases++
            val (pattern, template, input, expected) = line.split('\t')
            val actual = Pattern.compile(pattern).replaceFirst(input, template)
            if (actual != expected) mismatches += "pattern '$pattern' template '$template' input '$input': expected '$expected' but was '$actual'"
        }
        assertTrue(cases > 300, "Expected a full fixture set but only saw $cases cases")
        if (mismatches.isNotEmpty()) fail("${mismatches.size} of $cases cases differ:\n" + mismatches.take(20).joinToString("\n"))
    }
}

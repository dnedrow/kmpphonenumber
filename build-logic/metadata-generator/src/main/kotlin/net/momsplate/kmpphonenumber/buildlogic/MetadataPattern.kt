package net.momsplate.kmpphonenumber.buildlogic

import kotlin.random.Random

/** Thrown when an upstream metadata pattern uses a construct outside the portable allow-list. */
class UnsupportedPatternException(val pattern: String, reason: String) :
    IllegalArgumentException("Unsupported construct in metadata pattern '$pattern': $reason")

sealed interface PatternNode

/** A literal character: an ASCII digit, or `~`, which international prefixes use for "wait for tone". */
data class Digit(val value: Char) : PatternNode

data object AnyDigit : PatternNode

/** A character class of digits. Each item is a single digit (first == last) or a range. */
data class DigitClass(val items: List<CharRange>) : PatternNode

data class Group(val capturing: Boolean, val body: Alternation) : PatternNode

data class Repeat(val node: PatternNode, val min: Int, val max: Int?, val source: String) : PatternNode

data object EndAnchor : PatternNode

data class Alternation(val branches: List<List<PatternNode>>)

/**
 * Parser for the regular expression subset that upstream phone metadata is allowed to use:
 * ASCII digit literals, the `~` literal, `\d`, digit character classes, capturing and non-capturing groups,
 * alternation, greedy quantifiers and the `$` end anchor.
 *
 * Every regex engine Kotlin targets agrees on this subset, so a pattern accepted here behaves
 * identically on every platform. Anything else fails the build.
 */
class MetadataPattern private constructor(val source: String, val root: Alternation) {

    /** The pattern re-emitted from its syntax tree in a single canonical spelling. */
    val canonical: String by lazy { buildString { emit(root, this) } }

    /** Produces a string that the pattern matches in full. */
    fun sample(random: Random): String = buildString { sample(root, random, this) }

    companion object {
        fun parse(pattern: String): MetadataPattern {
            val parser = Parser(pattern)
            val root = parser.alternation()
            if (!parser.atEnd()) parser.fail("unexpected '${parser.peek()}' at index ${parser.position}")
            return MetadataPattern(pattern, root)
        }

        private fun emit(alternation: Alternation, out: StringBuilder) {
            alternation.branches.forEachIndexed { index, branch ->
                if (index > 0) out.append('|')
                branch.forEach { emit(it, out) }
            }
        }

        private fun emit(node: PatternNode, out: StringBuilder) {
            when (node) {
                is Digit -> out.append(node.value)
                AnyDigit -> out.append("\\d")
                is DigitClass -> {
                    out.append('[')
                    for (item in node.items) {
                        out.append(item.first)
                        if (item.last != item.first) out.append('-').append(item.last)
                    }
                    out.append(']')
                }
                is Group -> {
                    out.append(if (node.capturing) "(" else "(?:")
                    emit(node.body, out)
                    out.append(')')
                }
                is Repeat -> {
                    emit(node.node, out)
                    out.append(node.source)
                }
                EndAnchor -> out.append('$')
            }
        }

        private fun sample(alternation: Alternation, random: Random, out: StringBuilder) {
            alternation.branches.random(random).forEach { sample(it, random, out) }
        }

        private fun sample(node: PatternNode, random: Random, out: StringBuilder) {
            when (node) {
                is Digit -> out.append(node.value)
                AnyDigit -> out.append('0' + random.nextInt(10))
                is DigitClass -> out.append(node.items.random(random).toList().random(random))
                is Group -> sample(node.body, random, out)
                is Repeat -> {
                    val max = minOf(node.max ?: (node.min + 3), node.min + 3)
                    repeat(random.nextInt(node.min, max + 1)) { sample(node.node, random, out) }
                }
                EndAnchor -> Unit
            }
        }
    }

    private class Parser(private val pattern: String) {
        var position = 0

        fun atEnd() = position >= pattern.length
        fun peek(): Char = pattern[position]
        fun fail(reason: String): Nothing = throw UnsupportedPatternException(pattern, reason)

        fun alternation(): Alternation {
            val branches = mutableListOf(sequence())
            while (!atEnd() && peek() == '|') {
                position++
                branches += sequence()
            }
            return Alternation(branches)
        }

        private fun sequence(): List<PatternNode> {
            val nodes = mutableListOf<PatternNode>()
            while (!atEnd() && peek() != '|' && peek() != ')') {
                nodes += quantified(atom())
            }
            return nodes
        }

        private fun atom(): PatternNode {
            val c = pattern[position++]
            return when {
                c in '0'..'9' || c == '~' -> Digit(c)
                c == '\\' -> {
                    if (atEnd()) fail("dangling backslash")
                    val escaped = pattern[position++]
                    if (escaped != 'd') fail("escape '\\$escaped'")
                    AnyDigit
                }
                c == '[' -> digitClass()
                c == '(' -> group()
                c == '$' -> EndAnchor
                else -> fail("character '$c' at index ${position - 1}")
            }
        }

        private fun digitClass(): PatternNode {
            val items = mutableListOf<CharRange>()
            while (true) {
                if (atEnd()) fail("unterminated character class")
                val c = pattern[position++]
                when {
                    c == ']' -> break
                    c == '\\' -> {
                        if (atEnd() || pattern[position++] != 'd') fail("escape inside character class")
                        items += '0'..'9'
                    }
                    c in '0'..'9' -> {
                        if (!atEnd() && peek() == '-' && position + 1 < pattern.length && pattern[position + 1] != ']') {
                            val end = pattern[position + 1]
                            if (end !in '0'..'9' || end < c) fail("character class range '$c-$end'")
                            position += 2
                            items += c..end
                        } else {
                            items += c..c
                        }
                    }
                    else -> fail("character '$c' inside character class")
                }
            }
            if (items.isEmpty()) fail("empty character class")
            return DigitClass(items)
        }

        private fun group(): PatternNode {
            var capturing = true
            if (!atEnd() && peek() == '?') {
                if (position + 1 >= pattern.length || pattern[position + 1] != ':') {
                    fail("group construct '(?${pattern.getOrNull(position + 1) ?: ""}'")
                }
                position += 2
                capturing = false
            }
            val body = alternation()
            if (atEnd() || peek() != ')') fail("unterminated group")
            position++
            return Group(capturing, body)
        }

        private fun quantified(node: PatternNode): PatternNode {
            if (atEnd()) return node
            val start = position
            val result = when (peek()) {
                '?' -> { position++; Repeat(node, 0, 1, "?") }
                '*' -> { position++; Repeat(node, 0, null, "*") }
                '+' -> { position++; Repeat(node, 1, null, "+") }
                '{' -> {
                    val close = pattern.indexOf('}', position)
                    if (close < 0) fail("unterminated quantifier")
                    val body = pattern.substring(position + 1, close)
                    val match = QUANTIFIER.matchEntire(body) ?: fail("quantifier '{$body}'")
                    position = close + 1
                    val min = match.groupValues[1].toInt()
                    val max = when {
                        match.groupValues[2].isEmpty() -> min
                        match.groupValues[3].isEmpty() -> null
                        else -> match.groupValues[3].toInt()
                    }
                    if (max != null && max < min) fail("quantifier '{$body}'")
                    Repeat(node, min, max, pattern.substring(start, position))
                }
                else -> return node
            }
            if (node == EndAnchor) fail("quantified anchor")
            if (!atEnd() && peek() in "?+*{") fail("quantifier modifier '${peek()}' at index $position")
            return result
        }

        private companion object {
            val QUANTIFIER = Regex("(\\d+)(,(\\d*))?")
        }
    }
}

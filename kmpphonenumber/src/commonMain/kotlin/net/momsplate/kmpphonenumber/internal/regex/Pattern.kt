package net.momsplate.kmpphonenumber.internal.regex

/**
 * The single entry point for regular expression matching in the library.
 *
 * Kotlin's [Regex] is backed by a different engine on each platform, and the engines disagree at
 * the edges. This facade keeps behavior identical everywhere by:
 *
 * - rewriting `\d` to `[0-9]`, because some engines treat `\d` as any Unicode digit;
 * - implementing whole-input matching with an explicit end-of-input assertion instead of relying
 *   on each platform's own `matchEntire`;
 * - expanding `$n` group references in replacement templates itself rather than passing them to
 *   an engine-specific replacement syntax.
 *
 * Patterns must stay within syntax that every engine accepts, including JavaScript's Unicode
 * mode, which rejects unnecessary escapes. The conformance tests enforce this on every target.
 */
internal class Pattern private constructor(
    /** The pattern exactly as supplied, before any rewriting. */
    val pattern: String,
    private val regex: Regex,
    private val entireRegex: Regex,
) {
    /** Returns true if the whole of [input] matches. */
    fun matches(input: CharSequence): Boolean = entireRegex.matchAt(input, 0) != null

    /** Matches the whole of [input], or returns null. */
    fun matchEntire(input: CharSequence): Match? = entireRegex.matchAt(input, 0)?.let(::Match)

    /** Matches a prefix of [input] starting at index 0, or returns null. */
    fun lookingAt(input: CharSequence): Match? = regex.matchAt(input, 0)?.let(::Match)

    /** Finds the first match at or after [startIndex], or returns null. */
    fun find(input: CharSequence, startIndex: Int = 0): Match? {
        if (startIndex > input.length) return null
        return regex.find(input, startIndex)?.let(::Match)
    }

    fun findAll(input: CharSequence, startIndex: Int = 0): Sequence<Match> = regex.findAll(input, startIndex).map(::Match)

    /** Replaces the first match with [template], in which `$n` refers to capture group n. */
    fun replaceFirst(input: CharSequence, template: String): String {
        val match = find(input) ?: return input.toString()
        return buildString(input.length + template.length) {
            append(input, 0, match.start)
            appendExpanded(template, match)
            append(input, match.end, input.length)
        }
    }

    /** Replaces every match with [template], in which `$n` refers to capture group n. */
    fun replaceAll(input: CharSequence, template: String): String {
        var position = 0
        val result = StringBuilder(input.length)
        for (match in findAll(input)) {
            result.append(input, position, match.start)
            result.appendExpanded(template, match)
            position = match.end
        }
        result.append(input, position, input.length)
        return result.toString()
    }

    override fun toString(): String = pattern

    companion object {
        fun compile(pattern: String, ignoreCase: Boolean = false): Pattern {
            val portable = rewriteDigitEscapes(pattern)
            val options = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            // `(?![\s\S])` asserts the true end of input on every engine, unlike `$`, which some
            // engines also allow before a trailing line terminator.
            return Pattern(pattern, Regex(portable, options), Regex("(?:$portable)(?![\\s\\S])", options))
        }

        /** Rewrites `\d` to an explicit ASCII digit range, inside and outside character classes. */
        internal fun rewriteDigitEscapes(pattern: String): String {
            if (!pattern.contains("\\d")) return pattern
            val result = StringBuilder(pattern.length + 16)
            var inClass = false
            var index = 0
            while (index < pattern.length) {
                val c = pattern[index]
                when {
                    c == '\\' && index + 1 < pattern.length -> {
                        val next = pattern[index + 1]
                        if (next == 'd') result.append(if (inClass) "0-9" else "[0-9]") else result.append(c).append(next)
                        index++
                    }
                    c == '[' && !inClass -> {
                        inClass = true
                        result.append(c)
                    }
                    c == ']' && inClass -> {
                        inClass = false
                        result.append(c)
                    }
                    else -> result.append(c)
                }
                index++
            }
            return result.toString()
        }

        /**
         * Appends [template] with `$n` replaced by group n of [match]. As in `java.util.regex`,
         * a group number takes as many digits as still name an existing group, a group that did
         * not participate expands to nothing, and a backslash makes the next character literal.
         */
        private fun StringBuilder.appendExpanded(template: String, match: Match) {
            var index = 0
            while (index < template.length) {
                val c = template[index]
                when {
                    c == '\\' && index + 1 < template.length -> {
                        append(template[index + 1])
                        index += 2
                    }
                    c == '$' && index + 1 < template.length && template[index + 1] in '0'..'9' -> {
                        var group = template[index + 1] - '0'
                        require(group <= match.groupCount) { "No group $group in pattern for template '$template'" }
                        index += 2
                        while (index < template.length && template[index] in '0'..'9') {
                            val extended = group * 10 + (template[index] - '0')
                            if (extended > match.groupCount) break
                            group = extended
                            index++
                        }
                        match.group(group)?.let(::append)
                    }
                    else -> {
                        append(c)
                        index++
                    }
                }
            }
        }
    }
}

/** A successful match. Indices refer to the input that was matched. */
internal class Match(private val result: MatchResult) {
    /** Index of the first matched character. */
    val start: Int get() = result.range.first

    /** Index after the last matched character. */
    val end: Int get() = result.range.last + 1

    /** The matched text. */
    val value: String get() = result.value

    /** Number of capture groups in the pattern, excluding the whole match. */
    val groupCount: Int get() = result.groups.size - 1

    /** Text captured by group [index], or null if the group did not participate. Group 0 is the whole match. */
    fun group(index: Int): String? = result.groups[index]?.value
}

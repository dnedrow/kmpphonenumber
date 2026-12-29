package net.momsplate.kmpphonenumber.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KotlinSourceTest {

    @Test
    fun `literals escape everything that is special in a Kotlin string`() {
        assertEquals("\"a\\\\d\\\$1\\\"\\t\\n\"", KotlinSource.literal("a\\d\$1\"\t\n"))
        assertEquals("\"\\u00e9\\u4e2d\"", KotlinSource.literal("\u00e9\u4e2d"))
        assertEquals("\"\u00e9\u4e2d\\u00a0\\u2028\"", KotlinSource.literal("\u00e9\u4e2d\u00a0\u2028", asciiOnly = false))
    }

    @Test
    fun `long values are split into literals of legal size`() {
        val value = "x".repeat(50_000)
        val function = KotlinSource.stringFunction("big", value)
        assertEquals(3, Regex("append\\(").findAll(function).count())
        assertTrue(function.startsWith("internal fun big(): String = buildString(50000) {"))
    }

    @Test
    fun `line chunks never exceed one literal and keep every line`() {
        val lines = List(5_000) { "line-$it-" + "y".repeat(20) }
        val chunks = KotlinSource.chunkLines(lines)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 20_000 })
        assertEquals(lines, chunks.flatMap { it.split('\n') })
    }
}

package net.momsplate.kmpphonenumber.buildlogic

import java.io.File
import java.nio.file.Files
import java.util.TreeMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PrefixDataProcessorTest {

    private fun dataDir(vararg files: Pair<String, String>): File {
        val root = Files.createTempDirectory("prefix-data").toFile()
        for ((path, content) in files) File(root, path).apply { parentFile.mkdirs() }.writeText(content)
        return root
    }

    @Test
    fun `comments and blank lines are skipped and duplicates rejected`() {
        val dir = dataDir("en/33.txt" to "# comment\n\n331|Paris\n332|Lyon\n")
        assertEquals(mapOf(331 to "Paris", 332 to "Lyon"), PrefixDataProcessor.readMappings(File(dir, "en/33.txt")))
        val duplicated = dataDir("en/33.txt" to "331|Paris\n331|Lyon\n")
        assertFailsWith<IllegalArgumentException> { PrefixDataProcessor.readMappings(File(duplicated, "en/33.txt")) }
        val malformed = dataDir("en/33.txt" to "331 Paris\n")
        assertFailsWith<IllegalArgumentException> { PrefixDataProcessor.readMappings(File(malformed, "en/33.txt")) }
    }

    @Test
    fun `empty english descriptions are removed`() {
        val dir = dataDir("en/33.txt" to "331|Paris\n332|\n")
        assertEquals(mapOf(331 to "Paris"), PrefixDataProcessor.process(dir).getValue("en").getValue(33))
    }

    @Test
    fun `non english entries repeating english are removed so lookups fall back`() {
        val english = mapOf(331 to "Paris", 332 to "Lyon")
        val french = TreeMap(mapOf(331 to "Paris", 332 to "Lyon traduit"))
        PrefixDataProcessor.compressAccordingToEnglishData(english, french)
        assertEquals(mapOf(332 to "Lyon traduit"), french)
    }

    @Test
    fun `a repeated entry under a shorter prefix is kept empty so it still falls back`() {
        val english = mapOf(33 to "France", 331 to "Paris")
        val french = TreeMap(mapOf(33 to "La France", 331 to "Paris"))
        PrefixDataProcessor.compressAccordingToEnglishData(english, french)
        assertEquals(mapOf(33 to "La France", 331 to ""), french)
    }

    @Test
    fun `north american data is split by area code and other countries are not`() {
        val dir = dataDir(
            "en/1.txt" to "1201|New Jersey\n1212812|New York, NY\n1212|New York\n",
            "en/44.txt" to "4420|London\n44131|Edinburgh\n",
            "de/44.txt" to "4420|London\n44131|Edinburg\n",
        )
        val processed = PrefixDataProcessor.process(dir)
        assertEquals(setOf(1201, 1212, 44), processed.getValue("en").keys)
        assertEquals(mapOf(1212 to "New York", 1212812 to "New York, NY"), processed.getValue("en").getValue(1212))
        assertEquals(mapOf(44131 to "Edinburg"), processed.getValue("de").getValue(44))
    }

    @Test
    fun `encoding reuses the previous description`() {
        val mappings = TreeMap(mapOf(1 to "a", 2 to "a", 3 to "b|c", 4 to "", 5 to ""))
        assertEquals("1|a\n2\n3|b|c\n4|\n5", PrefixDataProcessor.encode(mappings))
    }
}

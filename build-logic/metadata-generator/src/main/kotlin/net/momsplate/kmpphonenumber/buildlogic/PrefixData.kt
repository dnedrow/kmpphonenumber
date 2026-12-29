package net.momsplate.kmpphonenumber.buildlogic

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.SortedMap
import java.util.TreeMap

/**
 * Prepares upstream's prefix-to-description text files (geocoding and carrier data) for bundling.
 *
 * This is a port of the data processing in upstream's `GeneratePhonePrefixData` build tool
 * (Apache License 2.0, The Libphonenumber Authors): empty English mappings are dropped,
 * non-English data that merely repeats English is removed so lookups fall back to English, and
 * the North American data is split by area code.
 */
object PrefixDataProcessor {
    private const val NANPA_COUNTRY_CODE = 1

    /** Processed mappings: language directory name -> data key -> prefix -> description. */
    fun process(inputDir: File): SortedMap<String, SortedMap<Int, SortedMap<Int, String>>> {
        val result = TreeMap<String, SortedMap<Int, SortedMap<Int, String>>>()
        val englishMaps = HashMap<Int, SortedMap<Int, String>>()
        val languageDirs = inputDir.listFiles { file -> file.isDirectory && !file.isHidden }.orEmpty().sortedBy { it.name }
        for (languageDir in languageDirs) {
            val language = languageDir.name
            for (file in languageDir.listFiles { file -> !file.isHidden }.orEmpty().sortedBy { it.name }) {
                val countryCode = countryCodeOf(file.name)
                val mappings = readMappings(file)
                if (language == "en") mappings.values.removeIf(String::isEmpty)
                val englishFile = File(File(inputDir, "en"), file.name)
                if (language != "en" && englishFile.exists()) {
                    compressAccordingToEnglishData(englishMaps.getOrPut(countryCode) { readMappings(englishFile) }, mappings)
                }
                val byKey = result.getOrPut(language) { TreeMap() }
                for ((prefix, description) in mappings) {
                    val key = if (countryCode == NANPA_COUNTRY_CODE) prefix.toString().substring(0, 4).toInt() else countryCode
                    byKey.getOrPut(key) { TreeMap() }[prefix] = description
                }
            }
        }
        return result
    }

    fun readMappings(file: File): SortedMap<Int, String> {
        val mappings = TreeMap<Int, String>()
        file.useLines { lines ->
            lines.forEachIndexed { index, raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
                val pipe = line.indexOf('|')
                require(pipe >= 0) { "${file.path} line ${index + 1}: malformatted data, expected '|'" }
                val prefix = line.substring(0, pipe).toInt()
                require(mappings.put(prefix, line.substring(pipe + 1)) == null) { "${file.path}: duplicated prefix $prefix" }
            }
        }
        return mappings
    }

    /**
     * Removes entries that repeat the English description. Where a shorter prefix exists in the
     * same map, the entry is kept with an empty description instead, so that the shorter prefix
     * does not shadow the English fallback.
     */
    fun compressAccordingToEnglishData(englishMap: Map<Int, String>, nonEnglishMap: SortedMap<Int, String>) {
        val iterator = nonEnglishMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (englishMap[entry.key] != entry.value) continue
            if (hasOverlappingPrefix(entry.key, nonEnglishMap)) entry.setValue("") else iterator.remove()
        }
    }

    private fun hasOverlappingPrefix(number: Int, mappings: Map<Int, String>): Boolean {
        var shorter = number / 10
        while (shorter > 0) {
            if (mappings[shorter] != null) return true
            shorter /= 10
        }
        return false
    }

    private fun countryCodeOf(fileName: String): Int {
        val dot = fileName.indexOf('.')
        require(dot >= 1) { "unexpected file name $fileName, expected pattern [1-9][0-9]*.txt" }
        return fileName.substring(0, dot).toInt()
    }

    /**
     * Encodes one prefix map as newline-separated `prefix|description` records in ascending prefix
     * order. A record without a `|` reuses the description of the record before it.
     */
    fun encode(mappings: SortedMap<Int, String>): String = buildString {
        var previous: String? = null
        for ((prefix, description) in mappings) {
            if (isNotEmpty()) append('\n')
            append(prefix)
            if (description != previous) append('|').append(description)
            previous = description
        }
    }
}

/** Generates bundled prefix data (geocoding or carrier names) as Kotlin sources. */
@CacheableTask
abstract class GeneratePrefixData : UpstreamResourcesTask() {
    /** Directory under upstream's `resources` holding one sub-directory per language. */
    @get:Input
    abstract val dataDirectory: Property<String>

    @get:Input
    abstract val packageName: Property<String>

    /** Name of the generated object, which is also used to prefix generated functions. */
    @get:Input
    abstract val objectName: Property<String>

    /** Defaults to [dataDirectory] under the upstream resources. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val output = cleanOutput()
        val pkg = packageName.get()
        val name = objectName.get()
        val prefix = name.replaceFirstChar(Char::lowercase)
        val processed = PrefixDataProcessor.process(inputDir.get().asFile)

        val languagesByKey = TreeMap<Int, MutableList<String>>()
        for ((language, byKey) in processed) {
            // Group a country calling code's keys into one file; only North America has several.
            val byCountryCode = byKey.entries.groupBy { (key, _) -> if (key >= 1000) 1 else key }
            val lookup = StringBuilder("internal fun ${prefix}_$language(key: Int): String? = when (key) {\n")
            for ((countryCode, entries) in byCountryCode.toSortedMap()) {
                val body = StringBuilder()
                for ((key, mappings) in entries) {
                    languagesByKey.getOrPut(key) { mutableListOf() } += language
                    val function = "${prefix}_${language}_$key"
                    body.append(KotlinSource.stringFunction(function, PrefixDataProcessor.encode(mappings), asciiOnly = false))
                    lookup.append("    $key -> $function()\n")
                }
                KotlinSource.write(output, pkg, "${name}_${language}_$countryCode.kt", body.toString())
            }
            lookup.append("    else -> null\n}\n")
            KotlinSource.write(output, pkg, "${name}_$language.kt", lookup.toString())
        }

        val index = languagesByKey.entries.joinToString(";") { (key, languages) -> "$key=${languages.joinToString(",")}" }
        val body = buildString {
            append("import net.momsplate.kmpphonenumber.InternalPhoneNumberApi\n")
            append("import net.momsplate.kmpphonenumber.prefixmapper.RawPrefixData\n\n")
            append(KotlinSource.stringFunction("${prefix}Index", index))
            append("\n@OptIn(InternalPhoneNumberApi::class)\n")
            append("internal object $name : RawPrefixData {\n")
            append("    override val index: String get() = ${prefix}Index()\n\n")
            append("    override fun data(key: Int, language: String): String? = when (language) {\n")
            for (language in processed.keys) append("        ${KotlinSource.literal(language)} -> ${prefix}_$language(key)\n")
            append("        else -> null\n    }\n}\n")
        }
        KotlinSource.write(output, pkg, "$name.kt", body)
    }
}

/** Generates the bundled prefix-to-time-zones map as Kotlin source. */
@CacheableTask
abstract class GenerateTimeZoneData : UpstreamResourcesTask() {
    /** Path of the `map_data.txt` file relative to upstream's `resources`. */
    @get:Input
    abstract val dataFile: Property<String>

    @get:Input
    abstract val packageName: Property<String>

    /** Name of the generated function returning the encoded map. */
    @get:Input
    abstract val functionName: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val inputFile get() = resourcesDir.file(dataFile)

    @TaskAction
    fun generate() {
        val mappings = PrefixDataProcessor.readMappings(inputFile.get().asFile)
        KotlinSource.write(
            cleanOutput(), packageName.get(), "${functionName.get().replaceFirstChar(Char::uppercase)}.kt",
            "/** Prefix to `&`-separated IANA time zone identifiers, in the prefix map encoding. */\n" +
                KotlinSource.stringFunction(functionName.get(), PrefixDataProcessor.encode(mappings)),
        )
    }
}

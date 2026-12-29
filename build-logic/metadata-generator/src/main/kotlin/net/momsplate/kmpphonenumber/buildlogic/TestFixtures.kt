package net.momsplate.kmpphonenumber.buildlogic

import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import java.io.File
import java.util.regex.Pattern
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.random.Random

/**
 * Generates test-only sources for the core module:
 *
 * - upstream's test metadata, so ported upstream unit tests run on every target;
 * - regular expression conformance fixtures: every metadata pattern with inputs and the results
 *   `java.util.regex` produced for them at generation time;
 * - raw XML values for sampled regions, used to check the encode/decode round trip.
 */
@CacheableTask
abstract class GenerateTestFixtures : UpstreamResourcesTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val testXml get() = resourcesDir.file("PhoneNumberMetadataForTesting.xml")

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val phoneNumberXml get() = resourcesDir.file("PhoneNumberMetadata.xml")

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val shortNumberXml get() = resourcesDir.file("ShortNumberMetadata.xml")

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val alternateFormatsXml get() = resourcesDir.file("PhoneNumberAlternateFormats.xml")

    @TaskAction
    fun generate() {
        val output = cleanOutput()
        val test = XmlMetadataBuilder.build(testXml.get().asFile, MetadataKind.PHONE_NUMBER)
        val phone = XmlMetadataBuilder.build(phoneNumberXml.get().asFile, MetadataKind.PHONE_NUMBER)
        val short = XmlMetadataBuilder.build(shortNumberXml.get().asFile, MetadataKind.SHORT_NUMBER)
        val alternate = XmlMetadataBuilder.build(alternateFormatsXml.get().asFile, MetadataKind.ALTERNATE_FORMATS)

        writeTestMetadata(output, test)
        val all = test + phone + short + alternate
        writeChunked(output, "RegexConformanceFixtures", "regexConformanceFixtures", ConformanceFixtures.matching(all))
        writeChunked(output, "FormatConformanceFixtures", "formatConformanceFixtures", ConformanceFixtures.formatting(all))
        writeChunked(
            output, "XmlRoundTripFixtures", "xmlRoundTripFixtures",
            XmlSampler.sample(phoneNumberXml.get().asFile, SAMPLED_REGIONS, short = false) +
                XmlSampler.sample(shortNumberXml.get().asFile, SAMPLED_REGIONS, short = true),
        )
    }

    private fun writeTestMetadata(output: File, test: List<GenMetadata>) {
        val generator = MetadataSourceGenerator(output, PACKAGE)
        val set = generator.writeRegions("testPhoneMetadata", test)
        val index = buildString {
            append("import net.momsplate.kmpphonenumber.internal.metadata.RawRegionMetadata\n\n")
            append("internal object GeneratedTestMetadata : RawRegionMetadata {\n")
            append(generator.stringList("regionCodes", set.byRegion.keys))
            append(generator.intList("nonGeographicalCountryCodes", set.byCountryCode.keys))
            append(generator.countryCodeMap(test))
            append('\n').append(generator.regionLookup("region", set.byRegion))
            append('\n').append(generator.countryCodeLookup("nonGeographical", set.byCountryCode))
            append("}\n")
        }
        KotlinSource.write(output, PACKAGE, "GeneratedTestMetadata.kt", index)
    }

    /** Emits `fun name(): List<String>` whose elements are chunks of newline-separated records. */
    private fun writeChunked(output: File, fileName: String, functionName: String, lines: List<String>) {
        val chunks = KotlinSource.chunkLines(lines)
        chunks.chunked(CHUNKS_PER_FILE).forEachIndexed { fileIndex, group ->
            val body = buildString {
                group.forEachIndexed { index, chunk ->
                    append(KotlinSource.stringFunction("${functionName}_${fileIndex * CHUNKS_PER_FILE + index}", chunk))
                }
            }
            KotlinSource.write(output, PACKAGE, "${fileName}_$fileIndex.kt", body)
        }
        val index = buildString {
            append("/** Records, one per line, across all chunks. */\n")
            append("internal fun $functionName(): Sequence<String> = sequence {\n")
            for (i in chunks.indices) append("    yieldAll(${functionName}_$i().lineSequence())\n")
            append("}\n")
        }
        KotlinSource.write(output, PACKAGE, "$fileName.kt", index)
    }

    companion object {
        const val PACKAGE = "net.momsplate.kmpphonenumber.testing.generated"
        private const val CHUNKS_PER_FILE = 8
        private val SAMPLED_REGIONS = setOf("US", "GB", "CH", "DE", "AR", "MX", "BR", "IN", "CN", "JP", "IT", "FR")
    }
}

/** Records what `java.util.regex` does with each metadata pattern, for replay on every target. */
object ConformanceFixtures {
    private const val SAMPLES_PER_PATTERN = 2

    /**
     * One line per distinct pattern: `pattern TAB case TAB case...`, where a case is
     * `input;fullMatch;prefixEnd;groups`. `fullMatch` is 0 or 1, `prefixEnd` is the end index of a
     * match anchored at the start or -1, and `groups` are the comma-separated capture groups of
     * that prefix match with `-` for a group that did not participate.
     */
    fun matching(metadata: List<GenMetadata>): List<String> = patterns(metadata).map { pattern ->
        val compiled = Pattern.compile(pattern)
        val cases = inputsFor(pattern).map { input ->
            val full = if (compiled.matcher(input).matches()) 1 else 0
            val prefix = compiled.matcher(input)
            if (prefix.lookingAt()) {
                val groups = (1..prefix.groupCount()).joinToString(",") { prefix.group(it) ?: "-" }
                "$input;$full;${prefix.end()};$groups"
            } else {
                "$input;$full;-1;"
            }
        }
        (listOf(pattern) + cases).joinToString("\t")
    }

    /** One line per distinct format: `pattern TAB template TAB input TAB replaced`. */
    fun formatting(metadata: List<GenMetadata>): List<String> {
        val lines = sortedSetOf<String>()
        for (entry in metadata) {
            for (format in entry.numberFormats + entry.intlNumberFormats) {
                val input = MetadataPattern.parse(format.pattern).sample(Random(format.pattern.hashCode()))
                val replaced = Pattern.compile(format.pattern).matcher(input).replaceFirst(format.format)
                lines += listOf(format.pattern, format.format, input, replaced).joinToString("\t")
            }
        }
        return lines.toList()
    }

    private fun patterns(metadata: List<GenMetadata>): List<String> {
        val patterns = sortedSetOf<String>()
        for (entry in metadata) {
            patterns += entry.internationalPrefix
            patterns += entry.nationalPrefixForParsing
            patterns += entry.leadingDigits
            entry.descs.values.forEach { patterns += it.nationalNumberPattern }
            for (format in entry.numberFormats + entry.intlNumberFormats) {
                patterns += format.pattern
                patterns += format.leadingDigitsPatterns
            }
        }
        patterns.remove("")
        return patterns.toList()
    }

    private fun inputsFor(pattern: String): List<String> {
        val random = Random(pattern.hashCode())
        val parsed = MetadataPattern.parse(pattern)
        val inputs = linkedSetOf<String>()
        repeat(SAMPLES_PER_PATTERN) { inputs += parsed.sample(random) }
        val first = inputs.first()
        if (first.isNotEmpty()) {
            inputs += first.dropLast(1)
            inputs += first.replaceRange(0, 1, ((first[0] - '0' + 1 + random.nextInt(9)) % 10).toString())
        }
        inputs += first + random.nextInt(10)
        inputs += String(CharArray(maxOf(first.length, 1)) { '0' + random.nextInt(10) })
        inputs.remove("")
        return inputs.toList()
    }
}

/** Reads values straight from the XML, bypassing [XmlMetadataBuilder], as an independent reference. */
object XmlSampler {
    private val WHITESPACE = Regex("\\s")

    /** Lines of `scope TAB region TAB key TAB value`, where scope is `phone` or `short`. */
    fun sample(xmlFile: File, regions: Set<String>, short: Boolean): List<String> {
        val scope = if (short) "short" else "phone"
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
        val territories = document.documentElement.getElementsByTagName("territory")
        val lines = mutableListOf<String>()
        for (i in 0 until territories.length) {
            val territory = territories.item(i) as Element
            val region = territory.getAttribute("id")
            if (region !in regions) continue
            fun add(key: String, value: String) { lines += listOf(scope, region, key, value).joinToString("\t") }
            for (attribute in listOf("countryCode", "internationalPrefix", "nationalPrefix", "preferredExtnPrefix")) {
                if (territory.hasAttribute(attribute)) add(attribute, territory.getAttribute(attribute))
            }
            for (type in DescType.values()) {
                val descs = territory.getElementsByTagName(type.tag)
                if (descs.length == 0) continue
                val desc = descs.item(0) as Element
                desc.getElementsByTagName("nationalNumberPattern").item(0)?.let {
                    add("${type.ordinal}.pattern", it.textContent.replace(WHITESPACE, ""))
                }
                desc.getElementsByTagName("exampleNumber").item(0)?.let { add("${type.ordinal}.example", it.textContent) }
            }
            val formats = territory.getElementsByTagName("numberFormat")
            for (f in 0 until formats.length) {
                val format = formats.item(f) as Element
                add("format.$f.pattern", format.getAttribute("pattern"))
                add("format.$f.format", format.getElementsByTagName("format").item(0).textContent)
                val leadingDigits = format.getElementsByTagName("leadingDigits")
                for (l in 0 until leadingDigits.length) {
                    add("format.$f.leadingDigits.$l", leadingDigits.item(l).textContent.replace(WHITESPACE, ""))
                }
            }
        }
        return lines
    }
}

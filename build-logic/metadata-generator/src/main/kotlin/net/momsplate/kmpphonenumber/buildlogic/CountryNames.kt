package net.momsplate.kmpphonenumber.buildlogic

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Maps upstream's geocoding language directory names to CLDR locale names. */
object CldrLocales {
    /** Directory names that differ from the CLDR locale holding the same language. */
    private val RENAMED = mapOf("iw" to "he", "zh_Hant" to "zh-Hant")

    fun forGeocodingLanguage(directoryName: String): String = RENAMED[directoryName] ?: directoryName

    /** File name under which a locale's territory names are stored after download. */
    fun fileName(cldrLocale: String): String = "$cldrLocale.json"

    fun url(version: String, cldrLocale: String): String =
        "https://raw.githubusercontent.com/unicode-org/cldr-json/$version/cldr-json/cldr-localenames-full/main/$cldrLocale/territories.json"

    /** Checksum key for a locale in `gradle/upstream-checksums.properties`. */
    fun checksumKey(cldrLocale: String): String = "cldr.$cldrLocale"
}

/**
 * Generates localized country names for the geocoder from CLDR territory names, for every
 * language upstream ships geocoding data in and every region the phone metadata supports.
 */
@CacheableTask
abstract class GenerateCountryNames : UpstreamResourcesTask() {
    /** Directory holding the downloaded CLDR territory files, one `<locale>.json` per locale. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val cldrDir: DirectoryProperty

    @get:Input
    abstract val cldrVersion: Property<String>

    @get:Input
    abstract val packageName: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val phoneNumberXml get() = resourcesDir.file("PhoneNumberMetadata.xml")

    /** Only the names of the language directories are used. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val geocodingDir get() = resourcesDir.dir("geocoding")

    @TaskAction
    fun generate() {
        val output = cleanOutput()
        val pkg = packageName.get()
        val regions = supportedRegions(phoneNumberXml.get().asFile)
        val languages = geocodingDir.get().asFile.listFiles { file -> file.isDirectory && !file.isHidden }.orEmpty()
            .map { it.name }.sorted()

        val lookup = StringBuilder()
        for (language in languages) {
            val locale = CldrLocales.forGeocodingLanguage(language)
            val file = File(cldrDir.get().asFile, CldrLocales.fileName(locale))
            if (!file.isFile) {
                throw GradleException(
                    "Upstream ships geocoding data for '$language' but no CLDR territory names were downloaded for " +
                        "'$locale'. Add '${CldrLocales.checksumKey(locale)}' to gradle/upstream-checksums.properties " +
                        "(run ./gradlew updateUpstreamChecksums).",
                )
            }
            val names = territoryNames(file, locale)
            val encoded = regions.mapNotNull { region -> names[region]?.let { "$region=$it" } }.joinToString("\n")
            val function = "countryNames_$language"
            KotlinSource.write(output, pkg, "CountryNames_$language.kt", KotlinSource.stringFunction(function, encoded, asciiOnly = false))
            lookup.append("        ${KotlinSource.literal(language)} -> $function()\n")
        }
        val body = buildString {
            append("/** The CLDR release the country names were generated from. */\n")
            append("internal const val CLDR_VERSION: String = ${KotlinSource.literal(cldrVersion.get())}\n\n")
            append("internal object GeneratedCountryNames {\n")
            append("    /** Languages with country names, named as upstream names its geocoding data directories. */\n")
            append("    val languages: List<String> by lazy { ${KotlinSource.literal(languages.joinToString(","))}.split(',') }\n\n")
            append("    /** Newline-separated `REGION=name` records for [language], or null if there are none. */\n")
            append("    fun names(language: String): String? = when (language) {\n")
            append(lookup)
            append("        else -> null\n    }\n}\n")
        }
        KotlinSource.write(output, pkg, "GeneratedCountryNames.kt", body)
    }

    private fun supportedRegions(xml: File): List<String> {
        val territories = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml)
            .documentElement.getElementsByTagName("territory")
        return (0 until territories.length).map { (territories.item(it) as Element).getAttribute("id") }
            .filter { it != MetadataSourceGenerator.NON_GEO_REGION }.sorted()
    }

    @Suppress("UNCHECKED_CAST")
    private fun territoryNames(file: File, locale: String): Map<String, String> {
        val root = JsonSlurper().parse(file) as Map<String, Any?>
        val main = root["main"] as Map<String, Any?>
        val localeData = (main[locale] ?: main.values.single()) as Map<String, Any?>
        val displayNames = localeData["localeDisplayNames"] as Map<String, Any?>
        return displayNames["territories"] as Map<String, String>
    }
}

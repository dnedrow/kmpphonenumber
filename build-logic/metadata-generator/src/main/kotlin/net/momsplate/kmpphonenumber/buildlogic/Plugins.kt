package net.momsplate.kmpphonenumber.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.publish.tasks.GenerateModuleMetadata
import org.gradle.api.tasks.Sync
import java.util.Properties

private const val EXTRACT_LIBPHONENUMBER = "extractLibphonenumberResources"
private const val DOWNLOAD_CLDR = "downloadCldrTerritories"
private const val UPSTREAM_RESOURCES = "upstream/libphonenumber/resources"

internal fun Project.catalogVersion(alias: String): String =
    extensions.getByType(VersionCatalogsExtension::class.java).named("libs")
        .findVersion(alias).orElseThrow { IllegalStateException("Version '$alias' is missing from the version catalog") }
        .requiredVersion

private const val CHECKSUM_FILE = "gradle/upstream-checksums.properties"
private const val CLDR_TERRITORIES = "upstream/cldr-territories"

internal fun Project.upstreamChecksums(): Map<String, String> {
    val properties = Properties().apply { rootProject.file(CHECKSUM_FILE).inputStream().use(::load) }
    return properties.stringPropertyNames().associateWith(properties::getProperty)
}

internal fun libphonenumberUrl(version: String): String =
    "https://github.com/google/libphonenumber/archive/refs/tags/v$version.tar.gz"

/**
 * Applied to the root project. Downloads the pinned libphonenumber release, verifies it against the
 * recorded checksum, and extracts its `resources` directory for the generator tasks.
 */
class UpstreamPlugin : Plugin<Project> {
    override fun apply(project: Project) = with(project) {
        val version = catalogVersion("libphonenumber")
        val cldrVersion = catalogVersion("cldr")
        val recorded = upstreamChecksums()
        // The CLDR locales to fetch are exactly those with a recorded checksum.
        val cldrLocales = recorded.keys.filter { it.startsWith("cldr.") }.map { it.removePrefix("cldr.") }.sorted()
        val certificates = providers.environmentVariable("SSL_CERT_FILE")

        val download = tasks.register("downloadLibphonenumber", DownloadVerifiedFile::class.java) {
            group = "upstream"
            description = "Downloads the pinned libphonenumber release and verifies its checksum."
            url.set(libphonenumberUrl(version))
            sha256.set(recorded["libphonenumber"] ?: error("Checksum 'libphonenumber' is missing from $CHECKSUM_FILE"))
            destination.set(layout.buildDirectory.file("upstream/libphonenumber-$version.tar.gz"))
            extraCertificates.set(certificates)
        }
        tasks.register(EXTRACT_LIBPHONENUMBER, Sync::class.java) {
            group = "upstream"
            description = "Extracts the resources directory of the pinned libphonenumber release."
            dependsOn(download)
            from(tarTree(resources.gzip(download.flatMap { it.destination }))) {
                include("*/resources/**")
                eachFile { path = path.substringAfter("/resources/") }
                includeEmptyDirs = false
            }
            into(layout.buildDirectory.dir(UPSTREAM_RESOURCES))
        }
        tasks.register(DOWNLOAD_CLDR, DownloadVerifiedFiles::class.java) {
            group = "upstream"
            description = "Downloads the pinned CLDR territory names and verifies their checksums."
            files.set(cldrLocales.associate { CldrLocales.fileName(it) to CldrLocales.url(cldrVersion, it) })
            checksums.set(cldrLocales.associate { CldrLocales.fileName(it) to recorded.getValue(CldrLocales.checksumKey(it)) })
            destination.set(layout.buildDirectory.dir("$CLDR_TERRITORIES-$cldrVersion"))
            extraCertificates.set(certificates)
        }
        tasks.register("updateUpstreamChecksums", WriteUpstreamChecksums::class.java) {
            group = "upstream"
            description = "Rewrites $CHECKSUM_FILE for the versions pinned in the version catalog."
            urls.set(
                mapOf("libphonenumber" to libphonenumberUrl(version)) +
                    cldrLocales.associate { CldrLocales.checksumKey(it) to CldrLocales.url(cldrVersion, it) },
            )
            checksumFile.set(rootProject.layout.projectDirectory.file(CHECKSUM_FILE))
            extraCertificates.set(certificates)
        }
        Unit
    }
}

/**
 * Applied to each library module. Points generator tasks at the extracted upstream resources and
 * supplies the pinned upstream version.
 */
class MetadataPlugin : Plugin<Project> {
    override fun apply(project: Project) = with(project) {
        tasks.withType(UpstreamResourcesTask::class.java).configureEach {
            group = "metadata"
            resourcesDir.convention(rootProject.layout.buildDirectory.dir(UPSTREAM_RESOURCES))
            dependsOn(":$EXTRACT_LIBPHONENUMBER")
        }
        tasks.withType(GenerateCoreMetadata::class.java).configureEach {
            upstreamVersion.convention(catalogVersion("libphonenumber"))
        }
        val verify = tasks.register("verifyRuntimeDependencies", VerifyRuntimeDependencies::class.java) {
            group = "verification"
            description = "Checks that published artifacts depend only on the Kotlin standard library and sibling modules."
            ownGroup.set(provider { project.group.toString() })
            moduleMetadata.from(tasks.withType(GenerateModuleMetadata::class.java).map { it.outputFile })
        }
        tasks.matching { it.name == "check" }.configureEach { dependsOn(verify) }
        tasks.withType(GeneratePrefixData::class.java).configureEach {
            inputDir.convention(resourcesDir.dir(dataDirectory))
        }
        tasks.withType(GenerateCountryNames::class.java).configureEach {
            val version = catalogVersion("cldr")
            cldrVersion.convention(version)
            cldrDir.convention(rootProject.layout.buildDirectory.dir("$CLDR_TERRITORIES-$version"))
            dependsOn(":$DOWNLOAD_CLDR")
        }
    }
}

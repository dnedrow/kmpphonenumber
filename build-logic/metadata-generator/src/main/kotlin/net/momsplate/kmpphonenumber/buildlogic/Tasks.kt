package net.momsplate.kmpphonenumber.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Downloads over HTTPS and computes checksums for the upstream download tasks. */
internal object Downloader {
    /**
     * Downloads [url] to [target]. [extraCertificates] is an optional PEM bundle of certificate
     * authorities trusted in addition to the JVM's own.
     */
    fun download(url: String, target: File, extraCertificates: String?) {
        target.parentFile.mkdirs()
        // The file body handler does not truncate, so a leftover longer file would corrupt the result.
        target.delete()
        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .sslContext(sslContext(extraCertificates))
            .build()
        val response = client.send(HttpRequest.newBuilder(URI(url)).GET().build(), HttpResponse.BodyHandlers.ofFile(target.toPath()))
        if (response.statusCode() != 200) {
            target.delete()
            throw GradleException("Download of $url failed with HTTP ${response.statusCode()}")
        }
    }

    /** Downloads [url] to [target], deleting it and failing unless its SHA-256 equals [expected]. */
    fun downloadVerified(url: String, expected: String, target: File, extraCertificates: String?) {
        val temporary = File(target.parentFile, "${target.name}.part")
        download(url, temporary, extraCertificates)
        val actual = sha256Of(temporary)
        if (!actual.equals(expected.trim(), ignoreCase = true)) {
            temporary.delete()
            target.delete()
            throw GradleException(
                "Checksum mismatch for $url\n  expected: ${expected.trim()}\n  actual:   $actual\n" +
                    "If the pinned version changed, update gradle/upstream-checksums.properties.",
            )
        }
        Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sslContext(extraCertificates: String?): SSLContext {
        val bundle = extraCertificates?.let(::File)?.takeIf(File::isFile) ?: return SSLContext.getDefault()
        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
        val defaults = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(null as KeyStore?) }
        val anchors = defaults.trustManagers.filterIsInstance<X509TrustManager>().flatMap { it.acceptedIssuers.toList() }
        val extras = bundle.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificates(it) }
        (anchors + extras).forEachIndexed { index, certificate -> keyStore.setCertificateEntry("ca-$index", certificate) }
        val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(keyStore) }
        return SSLContext.getInstance("TLS").apply { init(null, trust.trustManagers, null) }
    }
}

/** Common inputs of the upstream download tasks. */
abstract class DownloadTask : DefaultTask() {
    /**
     * Optional PEM bundle of extra certificate authorities, trusted in addition to the JVM's own.
     * Defaults to the `SSL_CERT_FILE` environment variable so downloads work behind a TLS-inspecting
     * proxy the same way they do for curl and git.
     */
    @get:Internal
    abstract val extraCertificates: Property<String>
}

/** Downloads a pinned upstream archive and refuses it unless its SHA-256 checksum matches. */
abstract class DownloadVerifiedFile : DownloadTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputFile
    abstract val destination: RegularFileProperty

    @TaskAction
    fun download() {
        Downloader.downloadVerified(url.get(), sha256.get(), destination.get().asFile, extraCertificates.orNull)
    }
}

/**
 * Downloads a set of pinned upstream files into one directory, refusing any whose SHA-256 checksum
 * does not match. [files] maps each file name to its URL and [checksums] to its expected checksum.
 */
abstract class DownloadVerifiedFiles : DownloadTask() {
    @get:Input
    abstract val files: MapProperty<String, String>

    @get:Input
    abstract val checksums: MapProperty<String, String>

    @get:OutputDirectory
    abstract val destination: DirectoryProperty

    @TaskAction
    fun download() {
        val directory = destination.get().asFile.apply {
            deleteRecursively()
            mkdirs()
        }
        for ((name, url) in files.get().toSortedMap()) {
            val expected = checksums.get()[name] ?: throw GradleException("No checksum recorded for $name ($url)")
            Downloader.downloadVerified(url, expected, File(directory, name), extraCertificates.orNull)
        }
    }
}

/**
 * Recomputes the checksums of every pinned upstream download and rewrites the checksum file.
 * Run this only when deliberately moving to a new upstream version, then review the diff.
 */
abstract class WriteUpstreamChecksums : DownloadTask() {
    /** Checksum key to download URL. */
    @get:Input
    abstract val urls: MapProperty<String, String>

    @get:Internal
    abstract val checksumFile: RegularFileProperty

    @TaskAction
    fun write() {
        val scratch = File(temporaryDir, "download")
        val lines = mutableListOf(
            "# SHA-256 checksums of the pinned upstream downloads. Regenerate with ./gradlew updateUpstreamChecksums",
            "# after changing the versions in libs.versions.toml, and review the result.",
        )
        for ((key, url) in urls.get().toSortedMap()) {
            Downloader.download(url, scratch, extraCertificates.orNull)
            lines += "$key=${Downloader.sha256Of(scratch)}"
        }
        scratch.delete()
        checksumFile.get().asFile.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}

/** Base for tasks that read upstream's `resources` directory. */
abstract class UpstreamResourcesTask : DefaultTask() {
    /** The extracted upstream `resources` directory. Declared inputs are the individual files read. */
    @get:Internal
    abstract val resourcesDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    protected fun resource(name: String): File = resourcesDir.file(name).get().asFile

    protected fun cleanOutput(): File = outputDir.get().asFile.apply {
        deleteRecursively()
        mkdirs()
    }
}

/** Generates the core module's bundled metadata from upstream's XML files. */
@CacheableTask
abstract class GenerateCoreMetadata : UpstreamResourcesTask() {
    @get:Input
    abstract val upstreamVersion: Property<String>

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
        val generator = MetadataSourceGenerator(cleanOutput(), PACKAGE)
        val phone = XmlMetadataBuilder.build(phoneNumberXml.get().asFile, MetadataKind.PHONE_NUMBER)
        val short = XmlMetadataBuilder.build(shortNumberXml.get().asFile, MetadataKind.SHORT_NUMBER)
        val alternate = XmlMetadataBuilder.build(alternateFormatsXml.get().asFile, MetadataKind.ALTERNATE_FORMATS)

        val phoneSet = generator.writeRegions("phoneMetadata", phone)
        val shortSet = generator.writeRegions("shortNumberMetadata", short)
        val alternateSet = generator.writeRegions("alternateFormats", alternate)

        val index = buildString {
            append("import net.momsplate.kmpphonenumber.internal.metadata.RawMetadata\n\n")
            append("/** The libphonenumber release the bundled metadata was generated from. */\n")
            append("internal const val UPSTREAM_VERSION: String = ${KotlinSource.literal(upstreamVersion.get())}\n\n")
            append("internal object GeneratedMetadata : RawMetadata {\n")
            append(generator.stringList("regionCodes", phoneSet.byRegion.keys))
            append(generator.intList("nonGeographicalCountryCodes", phoneSet.byCountryCode.keys))
            append(generator.stringList("shortNumberRegionCodes", shortSet.byRegion.keys))
            append(generator.intList("alternateFormatsCountryCodes", alternateSet.byCountryCode.keys))
            append(generator.countryCodeMap(phone))
            append('\n').append(generator.regionLookup("region", phoneSet.byRegion))
            append('\n').append(generator.countryCodeLookup("nonGeographical", phoneSet.byCountryCode))
            append('\n').append(generator.regionLookup("shortNumber", shortSet.byRegion))
            append('\n').append(generator.countryCodeLookup("alternateFormats", alternateSet.byCountryCode))
            append("}\n")
        }
        KotlinSource.write(outputDir.get().asFile, PACKAGE, "GeneratedMetadata.kt", index)
        KotlinSource.write(
            outputDir.get().asFile, PACKAGE, "UnicodeDigits.kt",
            "/** The zero digit of every decimal digit block in the Basic Multilingual Plane. */\n" +
                "internal const val DECIMAL_DIGIT_ZEROS: String = ${KotlinSource.literal(decimalDigitZeros())}\n",
        )
    }

    private fun decimalDigitZeros(): String = buildString {
        for (code in 0..0xFFFF) {
            val c = code.toChar()
            if (Character.getType(c) == Character.DECIMAL_DIGIT_NUMBER.toInt() && Character.digit(c, 10) == 0) append(c)
        }
    }

    companion object {
        const val PACKAGE = "net.momsplate.kmpphonenumber.internal.metadata.generated"
    }
}

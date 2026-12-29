import net.momsplate.kmpphonenumber.buildlogic.GenerateCoreMetadata
import net.momsplate.kmpphonenumber.buildlogic.GenerateTestFixtures
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.vanniktech.mavenPublish)
    id("kmpphonenumber.metadata")
}

group = "net.momsplate.kmpphonenumber"
version = "1.0.0"

val generateMetadata = tasks.register<GenerateCoreMetadata>("generateMetadata") {
    description = "Generates bundled phone number metadata from the pinned libphonenumber release."
    outputDir = layout.buildDirectory.dir("generated/kmpphonenumber/commonMain/kotlin")
}

val generateTestFixtures = tasks.register<GenerateTestFixtures>("generateTestFixtures") {
    description = "Generates test metadata and conformance fixtures from the pinned libphonenumber release."
    outputDir = layout.buildDirectory.dir("generated/kmpphonenumber/commonTest/kotlin")
}

kotlin {
    explicitApi()

    jvm()
    android {
        namespace = "net.momsplate.kmpphonenumber"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        withJava() // enable java compilation support
        withHostTestBuilder {}.configure {}
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
    iosArm64()
    iosSimulatorArm64()
    linuxX64()
    js {
        browser()
        nodejs()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateMetadata.map { it.outputDir })
        }

        commonTest {
            kotlin.srcDir(generateTestFixtures.map { it.outputDir })
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        jvmTest.dependencies {
            implementation(libs.google.libphonenumber)
        }
    }
}

// Lets tests check that the bundled metadata reports the release pinned in the version catalog.
val pinnedUpstreamVersion: String = libs.versions.libphonenumber.asProvider().get()
tasks.withType<Test>().configureEach {
    systemProperty("kmpphonenumber.upstreamVersion", pinnedUpstreamVersion)
}

// Ship attribution for the ported code and bundled data inside every archive Gradle assembles:
// jars, JS and Wasm klibs, and the Android AAR. Native klibs are written by the Kotlin/Native
// compiler and cannot carry extra files; their publications include it through the sources jar.
tasks.withType<Zip>().matching { it is org.gradle.jvm.tasks.Jar || it.name.endsWith("Aar") }.configureEach {
    from(rootProject.files("LICENSE", "NOTICE")) {
        into("META-INF")
    }
}

mavenPublishing {
    publishToMavenCentral()

    signAllPublications()

    coordinates(group.toString(), "kmpphonenumber", version.toString())

    pom {
        name = "KMP Phone Number"
        description = "A Kotlin Multiplatform phone number library."
        inceptionYear = "2024"
        url = "https://github.com/dnedrow/kmpphonenumber"
        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "http://www.apache.org/licenses/LICENSE-2.0"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "dnedrow"
                name = "David Nedrow"
                url = "https://github.com/dnedrow"
            }
        }
        scm {
            url = "https://github.com/dnedrow/kmpphonenumber"
            connection = "scm:git:git://github.com/dnedrow/kmpphonenumber.git"
            developerConnection = "scm:git:ssh://github.com:dnedrow/kmpphonenumber.git"
        }
    }
}

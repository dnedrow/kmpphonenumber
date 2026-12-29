package net.momsplate.kmpphonenumber.buildlogic

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Fails the build if anything the module publishes depends on more than the Kotlin standard
 * library and the library's own modules. The library promises consumers exactly that.
 *
 * The check reads the Gradle module metadata of every publication, which is what consumers'
 * builds resolve dependencies from.
 */
abstract class VerifyRuntimeDependencies : DefaultTask() {
    /** The `module.json` file generated for each publication. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val moduleMetadata: ConfigurableFileCollection

    /** Maven group of the library's own modules. */
    @get:Input
    abstract val ownGroup: Property<String>

    @TaskAction
    fun verify() {
        val files = moduleMetadata.files.filter { it.isFile }
        if (files.isEmpty()) throw GradleException("No publication metadata was found to inspect")
        val forbidden = sortedSetOf<String>()
        for (file in files) {
            @Suppress("UNCHECKED_CAST")
            val variants = (JsonSlurper().parse(file) as Map<String, Any?>)["variants"] as List<Map<String, Any?>>? ?: continue
            for (variant in variants) {
                @Suppress("UNCHECKED_CAST")
                val dependencies = variant["dependencies"] as List<Map<String, Any?>>? ?: continue
                for (dependency in dependencies) {
                    val group = dependency["group"].toString()
                    val module = dependency["module"].toString()
                    if (!isAllowed(group, module)) {
                        forbidden += "$group:$module (variant ${variant["name"]} of ${file.parentFile.name})"
                    }
                }
            }
        }
        if (forbidden.isNotEmpty()) {
            throw GradleException(
                "Published artifacts may only depend on the Kotlin standard library and on sibling modules, but found:\n" +
                    forbidden.joinToString("\n") { "  $it" },
            )
        }
    }

    private fun isAllowed(group: String, module: String): Boolean =
        group == ownGroup.get() || (group == KOTLIN_GROUP && module.startsWith(STDLIB_PREFIX))

    private companion object {
        const val KOTLIN_GROUP = "org.jetbrains.kotlin"
        const val STDLIB_PREFIX = "kotlin-stdlib"
    }
}

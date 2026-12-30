package dev.thebjoredcraft.railway.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project

class RailwayPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            // does nothing if they are already applied
            project.pluginManager.apply("com.google.devtools.ksp")
            project.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            val version = RailwayPlugin::class.java.`package`.implementationVersion

            for (module in listOf("railway-config", "railway-database", "railway-redis")) {
                project.dependencies.add("implementation", "$GROUP:$module:$version")
            }

            project.dependencies.add("ksp", "$GROUP:railway-redis-ksp:$version")
        }

        project.afterEvaluate {
            // project repositories would override the ones declared in settings.gradle.kts
            if (project.repositories.isNotEmpty()) {
                project.repositories.maven {
                    it.setUrl("https://jitpack.io")
                    it.content { content -> content.includeGroup(GROUP) }
                }
            }
        }
    }

    private companion object {
        const val GROUP = "com.github.TheBjoRedCraft.railway"
    }
}

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    `maven-publish`
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.google.devtools.ksp:symbol-processing-gradle-plugin:2.3.16")
    implementation("org.jetbrains.kotlin:kotlin-serialization:2.4.0")
}

// runs inside the gradle daemon of the user, which may be older than 25
kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

java {
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.jar {
    manifest {
        attributes("Implementation-Version" to project.version)
    }
}

gradlePlugin {
    plugins {
        create("railway") {
            // has to match the jitpack group, otherwise jitpack can't resolve the plugin by its id
            id = "com.github.TheBjoRedCraft.railway"
            implementationClass = "dev.thebjoredcraft.railway.gradle.RailwayPlugin"
        }
    }
}

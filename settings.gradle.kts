pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    // Automatically provisions a Java 21 toolchain (Adoptium/Zulu) when the local
    // machine has no JDK 21 installed. Remove this block if you prefer a local JDK.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "java-interview-lab"

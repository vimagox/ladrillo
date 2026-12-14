// -Pabanico.source=../abanico builds Abanico from a clone instead of taking its release from Maven Central, for working on both
// at once (that clone's own Java setting is -Pabanico.java, 8 by default)
pluginManagement {
    settings.providers.gradleProperty("abanico.source").orNull?.let { includeBuild("$it/gradle-plugin") }
    repositories {
        mavenCentral()          // the co.vimagox.abanico plugin is on Maven Central, not the Plugin Portal
        gradlePluginPortal()
    }
}

plugins {
    // Downloads the JDK of -Pladrillo.java when no installed one matches.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "ladrillo"

// Abanico's libraries (abanico-app, abanico-test) are for the workbench only: the library never depends on them.
providers.gradleProperty("abanico.source").orNull?.let { includeBuild(it) }

include("ladrillo", "ladrillo-plot", "ladrillo-variants", "ladrillo-workbench", "ladrillo-site")

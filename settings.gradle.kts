pluginManagement {
    // the co.vimagox.abanico Gradle plugin, from Abanico's sources beside this repository (until it is on Maven Central)
    includeBuild("../abanico/gradle-plugin")
}

plugins {
    // Downloads the JDK of -Pladrillo.java when no installed one matches.
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

rootProject.name = "ladrillo"

// Abanico's libraries (abanico-app, abanico-test), for the workbench only: the library never depends on them.
includeBuild("../abanico")

include("ladrillo", "ladrillo-workbench")

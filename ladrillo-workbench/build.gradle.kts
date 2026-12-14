// The workbench: the variants of every component in :ladrillo, shown and checked with Abanico. The components themselves
// live in :ladrillo; nothing is promoted from here.
plugins {
    id("ladrillo-java-library")
    application
    alias(libs.plugins.abanico)
}

description = "Ladrillo's workbench: its components in all their variants, shown and checked with Abanico."

abanico {
    title.set("Ladrillo")
    // looks are checked from resolved styles in :ladrillo's tests (PLAN.md, item 7): abanicoCheck checks builds and accessibility
    pictures.set(false)
}

dependencies {
    implementation(project(":ladrillo"))
    implementation(project(":ladrillo-plot"))
    implementation(libs.abanico.app)
    testImplementation(libs.abanico.test)
    testImplementation(libs.testfx.junit)
}

tasks.test {
    // each test class gets its own JavaFX toolkit
    setForkEvery(1)
}

val ladrilloJava = (findProperty("ladrillo.java") as String? ?: "8").toInt()

application {
    mainClass.set("co.vimagox.ladrillo.workbench.Workbench")
}

tasks.named<JavaExec>("run") {
    workingDir = projectDir
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(ladrilloJava)) })
    if (ladrilloJava >= 9) {
        // OpenJFX is compileOnly in the library: the app (here, the workbench) brings it
        val platform = run {
            val os = System.getProperty("os.name").lowercase()
            val arm = System.getProperty("os.arch").let { it == "aarch64" || it == "arm64" }
            when {
                os.contains("win") -> "win"
                os.contains("mac") -> if (arm) "mac-aarch64" else "mac"
                else -> if (arm) "linux-aarch64" else "linux"
            }
        }
        val fx = if (ladrilloJava >= 23) "25.0.5" else if (ladrilloJava >= 17) "21.0.13" else "17.0.13"
        classpath += configurations.detachedConfiguration(
            *listOf("base", "graphics", "controls").map { dependencies.create("org.openjfx:javafx-$it:$fx:$platform") }.toTypedArray()
        )
    }
}

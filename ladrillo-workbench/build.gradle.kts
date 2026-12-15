// The workbench: the variants in :ladrillo-variants, shown and checked with Abanico, and each component's style test. The
// components themselves live in :ladrillo; nothing is promoted from here.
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
    // the accessibility rules also in a dark theme and at twice the text size
    themes.put("Dark", "/co/vimagox/ladrillo/workbench/dark.css")
    textScales.add(2.0)
    // a person accepts each component in the workbench (abanico/accepted.txt); a release requires its list accepted and unchanged
    accepted.set("abanico/accepted.txt")
    toAccept.put("0.1", "abanico/0.1.txt")
    requireAccepted.add("0.1")
}

dependencies {
    implementation(project(":ladrillo-variants"))
    implementation(libs.abanico.app)
    testImplementation(libs.abanico.test)
    testImplementation(libs.testfx.junit)
}

// :ladrillo-variants as its class and resource folders, not its jar: Abanico takes a set that names its library() from a jar for
// another library's, shown but never checked, and these are the workbench's own. A project offers its classes and its
// resources as two folders; other dependencies stay jars.
fun folders(c: Configuration): FileCollection {
    fun view(elements: String) = c.incoming.artifactView {
        attributes { attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(elements)) }
    }.files
    return view(LibraryElements.CLASSES) + view(LibraryElements.RESOURCES)
}
sourceSets {
    main { runtimeClasspath = output + folders(configurations.runtimeClasspath.get()) }
    test { runtimeClasspath = output + sourceSets.main.get().output + folders(configurations.testRuntimeClasspath.get()) }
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
    // who accepts, as the public repository and catalog show it: a public handle, never the machine's user name
    systemProperty("abanico.approver", providers.gradleProperty("abanico.approver").getOrElse("vimagox"))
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

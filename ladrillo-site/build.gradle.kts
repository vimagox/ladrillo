// Ladrillo's web site (vimagox.dev/ladrillo): the landing page and the docs, rendered from site/ and docs/, and the workbench's
// catalog. Not published. ./gradlew :ladrillo-site:site writes it to ladrillo-site/build/site.
plugins {
    id("ladrillo-java-library")
}

description = "Ladrillo's web site: the landing page, the docs and the components' catalog."

dependencies {
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)
    implementation(libs.commonmark.anchors)
}

val workbench = project(":ladrillo-workbench")

tasks.register<JavaExec>("site") {
    group = "ladrillo"
    description = "Writes Ladrillo's web site to build/site: the landing page, the docs and the components' catalog."
    dependsOn(workbench.tasks.named("abanicoExport"))
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("co.vimagox.ladrillo.site.SiteBuilder")
    val root = rootProject.layout.projectDirectory
    val out = layout.buildDirectory.dir("site")
    inputs.dir(root.dir("site"))
    inputs.dir(root.dir("docs"))
    inputs.dir(root.dir("brand"))
    outputs.dir(out)
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "--site", root.dir("site").asFile.path,
            "--docs", root.dir("docs").asFile.path,
            "--brand", root.dir("brand").asFile.path,
            "--catalog", workbench.layout.buildDirectory.dir("abanico/site").get().asFile.path,
            "--out", out.get().asFile.path,
        )
    })
}

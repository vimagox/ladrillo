// Ladrillo from Maven local (./gradlew publishLocal), for a project that is set up as the docs say: Central only. Give it to that
// project's Gradle, which then also looks in Maven local, for Ladrillo's group alone:
//
//     ./gradlew build --init-script <ladrillo>/gradle/try-local.init.gradle.kts
//
// The project itself never names Maven local, so a docs snippet that is wrong fails here too.
fun RepositoryHandler.ladrilloLocal() = mavenLocal { content { includeGroup("co.vimagox.ladrillo") } }

settingsEvaluated {
    // where the settings list repositories, there (a project may not add its own); else in every project
    val shared = dependencyResolutionManagement.repositories
    if (shared.isNotEmpty()) shared.ladrilloLocal()
    else gradle.allprojects { repositories.ladrilloLocal() }
}

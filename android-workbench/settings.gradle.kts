// v1.2.1: Google's Maven Central mirror sits ahead of repo.maven.apache.org.
// GitHub Actions runners share egress IPs that Maven Central rate-limits
// (run #4 failed with 429 on every fetch from the first one). The mirror
// is a faithful copy of Central; Central stays as fallback.
pluginManagement {
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
        mavenCentral()
    }
}
rootProject.name = "openforge-workbench-android"
include(":app")

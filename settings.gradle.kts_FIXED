// FIX: root settings — sebelumnya tidak dikirim, jadi versi plugin tidak terpusat & rawan mismatch.
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
    // FIX: Version Catalog terpusat. Semua versi di 1 tempat -> CameraX/Media3/Compose tidak bentrok.
    versionCatalogs { create("libs") { from(files("gradle/libs.versions.toml")) } }
}
rootProject.name = "eMARK"
include(":app")

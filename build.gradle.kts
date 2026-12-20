// Plugins are declared here once, without applying them, so every module
// resolves the same versions from gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.mavenPublish) apply false
    alias(libs.plugins.dokka)
}

allprojects {
    group = property("GROUP")!!
    version = property("VERSION_NAME")!!
}

dependencies {
    dokka(project(":tapeline-core"))
    dokka(project(":tapeline-compose"))
}

dokka {
    moduleName = "Tapeline"
}

// Plugins are declared here once, without applying them, so every module
// resolves the same versions from gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.dokka)
}

// Published as io.github.jacob-peterson:tapeline-core and tapeline-compose.
allprojects {
    group = "io.github.jacob-peterson"
    version = "0.1.0-SNAPSHOT"
}

dependencies {
    dokka(project(":tapeline-core"))
    dokka(project(":tapeline-compose"))
}

dokka {
    moduleName = "Tapeline"
}

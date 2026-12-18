rootProject.name = "tapeline"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

// PREFER_PROJECT, not FAIL_ON_PROJECT_REPOS, because the Kotlin plugin adds
// a project repository to download Node.js for the JS and Wasm tests.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":core", ":compose", ":sample")

// A composite build matches a dependency to a project by group and project
// name, so this makes "io.github.jacob-peterson:tapeline-core" and
// "tapeline-compose" resolve to :core and :compose in TrimLab.
project(":core").name = "tapeline-core"
project(":compose").name = "tapeline-compose"

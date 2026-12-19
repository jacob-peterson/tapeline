plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "sample.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":tapeline-compose"))
            implementation(libs.compose.material3)
            implementation(libs.compose.ui.tooling.preview)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test)
        }
    }
}

compose.desktop {
    application {
        mainClass = "io.github.jacobpeterson.tapeline.sample.MainKt"
    }
}

val readmeGif by tasks.registering(Exec::class) {
    dependsOn("jvmTest")
    val frames = layout.buildDirectory.dir("readme-gif")
    inputs.dir(frames)
    outputs.file("../docs/media/tapeline.gif")
    commandLine(
        "ffmpeg", "-y", "-loglevel", "error",
        "-framerate", "25", "-i", frames.get().file("frame-%03d.png").asFile.path,
        "-vf", "crop=720:1000:0:0,scale=480:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=64[p];[b][p]paletteuse=dither=none:diff_mode=rectangle",
        "../docs/media/tapeline.gif",
    )
}

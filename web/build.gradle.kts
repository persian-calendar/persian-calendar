@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// Use the Binaryen repository declared in settings.gradle.kts.
plugins.withType<BinaryenPlugin> {
    extensions.getByType<BinaryenEnvSpec>().downloadBaseUrl.unset()
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }

    jvm("desktop")
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "persian-calendar.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
        wasmJsMain.dependencies { implementation(libs.kotlinx.browser) }
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.multiplatform.ui)
            implementation(libs.compose.multiplatform.material3)
        }
    }
}

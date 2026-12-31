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

val webResources = tasks.register<Sync>("prepareWebResources") {
    into(layout.buildDirectory.dir("generated/webResources"))
    from("src/commonMain/composeResources")
    // Read the same version as the Android release without depending on an APK build.
    from("../PersianCalendar/build.gradle.kts") {
        into("values")
        rename { "version.xml" }
        val version = Regex("""versionName\s*=\s*"([^"]+)"""")
        filter { line ->
            version.matchEntire(line.trim())?.let {
                """<resources><string name="app_version">${it.groupValues[1]}</string></resources>"""
            }
        }
    }
    from("../shared/src/androidMain/res/font") {
        include("notosanssymbolsregularzodiacsubset.ttf", "dseg7classicminibolditalicsubset.ttf")
        into("font")
    }
    // Compose vector resources require literal colors.
    val styles = layout.projectDirectory.file("../PersianCalendar/src/main/res/values/styles.xml")
    inputs.file(styles)
    val colors = Regex("""<color name="(splash_icon_color_\w+)">([^<]+)</color>""")
        .findAll(styles.asFile.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    from("../PersianCalendar/src/main/res/drawable") {
        include("splash_icon.xml", "kaaba.xml")
        into("drawable")
        filter { line -> colors.entries.fold(line) { text, (name, value) -> text.replace("@color/$name", value) } }
    }
}

compose.resources {
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = webResources.map { layout.buildDirectory.dir("generated/webResources").get() },
    )
    generateResClass = always
    packageOfResClass = "com.byagowi.persiancalendar.web.resources"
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

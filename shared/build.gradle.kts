@file:OptIn(
    org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class,
    org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class,
)

import com.android.build.api.dsl.Lint

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.plugin.parcelize)
    alias(libs.plugins.kotlin.plugin.serialization)
    id("io.github.persiancalendar.appbuildplugin")
    id("com.android.lint")
}

val generatedAppSrcDir =
    layout.buildDirectory
        .dir("generated/source/appsrc/main")
        .get()
        .asFile

kotlin {
    jvmToolchain(21)

    compilerOptions {
        allWarningsAsErrors = true
    }

    android {
        namespace = "com.byagowi.persiancalendar.shared"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 23
        withHostTest {}

        androidResources {
            enable = true
        }

        // The KMP Android target has its own lint DSL, separate from the standalone lint
        // plugin extension which drives the JVM component.
        lint { applyProjectLintOptions() }

        compilerOptions {
            freeCompilerArgs.addAll(
                listOf(
                    "-P",
                    "plugin:org.jetbrains.kotlin.parcelize:additionalAnnotation=com.byagowi.persiancalendar.parcelize.CommonParcelize",
                    "-Xexpect-actual-classes",
                ),
            )
        }
    }

    jvm("desktop")
    wasmJs {
        browser()
        // Compose browser tests need webpack to bundle the Skiko runtime.
        binaries.executable()
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "shared"
            isStatic = true
        }
    }

    applyDefaultHierarchyTemplate {
        common {
            group("nonAndroid") {
                withJvm()
                withWasmJs()
                group("ios") { withIos() }
            }
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generatedAppSrcDir)
            kotlin.srcDirs(
                "../libs/calculator/src/commonMain/kotlin",
                "../libs/calendar/src/commonMain/kotlin",
                "../libs/equinox/src/commonMain/kotlin",
                "../libs/praytimes/src/commonMain/kotlin",
                "../libs/qr/src/commonMain/kotlin",
            )

            dependencies {
                api(libs.compose.multiplatform.runtime)
                api(libs.compose.multiplatform.foundation)
                implementation(libs.compose.multiplatform.material3)
                implementation(libs.compose.multiplatform.tooling)
                api(libs.compose.components.resources)
                api(libs.jetbrains.navigation3.ui)
            }
        }
        androidMain {
            dependencies {
                implementation(libs.browser)
                implementation(libs.androidx.core.ktx)
            }
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        wasmJsMain {
            dependencies {
                implementation(libs.kotlinx.browser)
            }
        }
    }
}

// Applied to both the KMP Android target lint and the standalone lint plugin (JVM) extension.
fun Lint.applyProjectLintOptions() {
    warningsAsErrors = true
    abortOnError = true
    checkAllWarnings = true
    checkReleaseBuilds = true
    checkDependencies = true
    checkTestSources = true
    checkGeneratedSources = true
    disable +=
        listOf(
            "IconLocation",
            "DuplicateStrings",
            // Makes the CI fail in unrelated changes
            "GradleDependency",
            "AndroidGradlePluginVersion",
            // Useless complain we don't care about
            "SyntheticAccessor",
        )
}

lint { applyProjectLintOptions() }

// Browsers canonicalize Android's Indonesian and Northern Kurdish codes to id and ku.
val composeResources =
    tasks.register<Sync>("prepareSharedComposeResources") {
        into(layout.buildDirectory.dir("generated/sharedComposeResources"))
        from("src/androidMain/res")
        from("src/androidMain/res/values-in") { into("values-id") }
        from("src/androidMain/res/values-kmr") { into("values-ku") }
    }

val nonAndroidResources =
    tasks.register<Sync>("prepareNonAndroidResources") {
        into(layout.buildDirectory.dir("generated/nonAndroidResources"))
        from("src/nonAndroidMain/composeResources")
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
        // Compose vector resources require literal colors.
        val styles = layout.projectDirectory.file("../PersianCalendar/src/main/res/values/styles.xml")
        inputs.file(styles)
        val colors =
            Regex("""<color name="(splash_icon_color_\w+)">([^<]+)</color>""")
                .findAll(styles.asFile.readText())
                .associate { it.groupValues[1] to it.groupValues[2] }
        from("../PersianCalendar/src/main/res/drawable") {
            include("splash_icon.xml", "kaaba.xml")
            into("drawable")
            filter { line -> colors.entries.fold(line) { text, (name, value) -> text.replace("@color/$name", value) } }
        }
    }

compose.resources {
    customDirectory(
        sourceSetName = "nonAndroidMain",
        directoryProvider = nonAndroidResources.map { layout.buildDirectory.dir("generated/nonAndroidResources").get() },
    )
    publicResClass = true
    packageOfResClass = "com.byagowi.persiancalendar.shared.generated.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = composeResources.map { layout.buildDirectory.dir("generated/sharedComposeResources").get() },
    )
}

tasks.configureEach {
    if (name.startsWith("compile")) {
        dependsOn("codegenerators")
    }
}

dependencies {
    lintChecks(project(":lintChecks"))
}

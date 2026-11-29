plugins {
    alias(libs.plugins.com.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.plugin.parcelize)
    alias(libs.plugins.kotlin.plugin.serialization)
    id("io.github.persiancalendar.appbuildplugin")
}

val buildRevision = providers.gradleProperty("buildRevision")
    .orElse(providers.of(io.github.persiancalendar.gradle.GitInfoValueSource::class) {})
    .map { it.replace('/', '-') }

android {
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    namespace = "com.byagowi.persiancalendar"

    defaultConfig {
        applicationId = "com.byagowi.persiancalendar"
        minSdk { version = release(24) }
        targetSdk { version = release(37) }
        versionCode = 1020
        versionName = "10.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // It lowers the APK size and prevents crash in AboutScreen in API 21-23
        vectorDrawables.useSupportLibrary = true
        androidResources.localeFilters += listOf(
            "en",
            "fa",
            "ckb",
            "ar",
            "ur",
            "ps",
            "pa-rPK",
            "glk",
            "azb",
            "ja",
            "fr",
            "es",
            "tr",
            "kmr",
            "tg",
            "ne",
            "zh-rCN",
            "zh-rTW",
            "ru",
            "uk",
            "pt",
            "it",
            "ta",
            "de",
            "ota",
            "in",
        )
        base.archivesName.set("PersianCalendar-$versionName")
    }

    signingConfigs {
        create("nightly") {
            storeFile = rootProject.file("nightly.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        create("nightly") {
            signingConfig = signingConfigs.getByName("nightly")
            applicationIdSuffix = ".nightly"
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "DEVELOPMENT", "true")
        }

        debug {
            versionNameSuffix = "-debug"
            buildConfigField("boolean", "DEVELOPMENT", "true")
            applicationIdSuffix = ".debug"
        }

        release {
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            buildConfigField("boolean", "DEVELOPMENT", "false")
        }
    }
    flavorDimensions += listOf("api")

    packaging {
        resources.excludes += "DebugProbesKt.bin"
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Maybe we can drop the only native dependency? At least it works and doesn't lead to crash
        // jniLibs.excludes.add("lib/*/libandroidx.graphics.path.so")
    }

    bundle {
        // We have in app locale change and don't want Google Play's dependency so better to disable
        language.enableSplit = false
    }

    compileOptions {
        val javaVersion = JavaVersion.VERSION_21
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkAllWarnings = true
        checkReleaseBuilds = true
        checkDependencies = true
        checkTestSources = true
        checkGeneratedSources = true
        baseline = file("lint-baseline.xml") // To update: ./gradlew updateLintBaseline
        disable += listOf(
            "SelectableText",
            "IconLocation",
            "DuplicateStrings",
            // https://github.com/slackhq/compose-lints/issues/567
            "ComposeUnstableCollections",
            "ComposeUnstableReceiver",
            // Makes the CI fail in unrelated changes
            "GradleDependency",
            "AndroidGradlePluginVersion",
            // Useless complain we don't care about
            "SyntheticAccessor",
        )
    }
}

androidComponents {
    onVariants { variant ->
        val buildType = variant.buildType
        if (buildType == "nightly" || buildType == "release") {
            val version = android.defaultConfig.versionName
            variant.outputs.forEach { output ->
                output.outputFileName.set(buildRevision.map { "PersianCalendar-$version-$it-$buildType.apk" })
                if (buildType == "nightly") {
                    output.versionName.set(buildRevision.map { "$version-$it-nightly" })
                }
            }
        }
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(project(":shared"))

    // Google/JetBrains
    implementation(libs.androidx.core.ktx)
    implementation(libs.bundles.lifecycle)
    implementation(libs.browser)
    implementation(libs.work.manager.ktx)
    implementation(libs.kotlinx.coroutines.android)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    implementation(libs.kotlinx.html.jvm)
    implementation(libs.activity.ktx)

    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation(libs.compose.activity)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.compose.animation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.serialization.core)

    lintChecks(libs.slack.compose.lint.checks)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.espresso.core)
    debugImplementation(libs.compose.ui.test.manifest)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(kotlin("test-junit")) // Migrate to kotlin("test") while KMP adoption

    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.rules)
    androidTestImplementation(libs.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)

    lintChecks(project(":lintChecks"))
}

if (providers.gradleProperty("platformTypeCheck").isPresent) {
    dependencies {
        "kotlinCompilerPluginClasspath"(project(":compilerPlugin"))
    }
}

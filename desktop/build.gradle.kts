plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(21)

    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":web"))
    implementation(libs.compose.multiplatform.ui)
    implementation(libs.compose.multiplatform.foundation)
    implementation(libs.compose.multiplatform.material)
    implementation(libs.jna)
    implementation(libs.jna.platform)
}

compose.desktop {
    application {
        nativeDistributions {
            packageName = "Persian Calendar"
            modules("java.prefs")
        }
        mainClass = "com.byagowi.persiancalendar.desktop.MainKt"
    }
}

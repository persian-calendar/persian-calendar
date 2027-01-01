import com.diffplug.spotless.LineEnding
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnPlugin
import org.jetbrains.kotlin.gradle.targets.wasm.yarn.WasmYarnRootEnvSpec

plugins {
    // All the plugins used in subprojects and plugins should be listed here with "apply false"

    // PersianCalendar plugins
    alias(libs.plugins.com.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    id("io.github.persiancalendar.appbuildplugin") apply false

    // gradlePlugins plugins
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.plugin.parcelize) apply false
    alias(libs.plugins.kotlin.plugin.serialization) apply false
    alias(libs.plugins.spotless)
}

// The toolchain Ivy repositories are already declared in settings.gradle.kts.
plugins.withType<WasmNodeJsPlugin> {
    extensions.getByType<WasmNodeJsEnvSpec>().downloadBaseUrl.unset()
}
plugins.withType<WasmYarnPlugin> {
    extensions.getByType<WasmYarnRootEnvSpec>().downloadBaseUrl.unset()
}

spotless {
    lineEndings = LineEnding.PRESERVE

    val modules = childProjects.keys + "gradlePlugins"
    val editorConfigOverride =
        mapOf(
            "ktlint_standard_trailing-comma-on-call-site" to "disabled",
            "ktlint_standard_trailing-comma-on-declaration-site" to "disabled",
            "ktlint_standard_wrapping" to "disabled",
            "ktlint_standard_argument-list-wrapping" to "disabled",
            "ktlint_standard_parameter-list-wrapping" to "disabled",
            "ktlint_standard_comment-wrapping" to "disabled",
            "ktlint_standard_function-signature" to "disabled",
            "ktlint_standard_statement-wrapping" to "disabled",
            "ktlint_standard_value-parameter-comment" to "disabled",
            "ktlint_standard_max-line-length" to "disabled",
            "ktlint_standard_indent" to "disabled",
            "ktlint_standard_annotation" to "disabled",
            "ktlint_standard_function-naming" to "disabled",
            "ktlint_standard_property-naming" to "disabled",
            "ktlint_standard_function-expression-body" to "disabled",
            "ktlint_standard_multiline-if-else" to "disabled",
            "ktlint_standard_class-signature" to "disabled",
            "ktlint_standard_blank-line-between-when-conditions" to "disabled",
            "ktlint_standard_kdoc" to "disabled",
            "ktlint_standard_enum-wrapping" to "disabled",
        )

    kotlin {
        target(*modules.map { "$it/src/**/*.kt" }.toTypedArray())
        targetExclude(
            "shared/src/commonMain/kotlin/com/byagowi/persiancalendar/ui/icons/material/**",
            "shared/src/commonMain/kotlin/io/github/cosinekitty/astronomy/Astronomy.kt",
        )
        // Use a parser with bracket destructuring support until Spotless supports ktlint 2.
        ktlint()
            .customRuleSets(listOf("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.4.0"))
            // ktlint 1.8 treats destructuring as indexing and rewrites it to val[a, b].
            .editorConfigOverride(
                editorConfigOverride + ("ktlint_standard_square-brackets-spacing" to "disabled"),
            )
    }

    kotlinGradle {
        target("*.gradle.kts", *modules.map { "$it/*.gradle.kts" }.toTypedArray())
        ktlint().editorConfigOverride(editorConfigOverride)
    }

    format("misc") {
        val directories = modules + "ios" + "."
        val markdown = directories.map { fileTree(it) { include("*.md") } }
        val ignores = directories.map { file("$it/.gitignore") }.filter { it.isFile }
        target(files(markdown, ignores))
        trimTrailingWhitespace()
        endWithNewline()
    }
}

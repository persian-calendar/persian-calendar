@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin
import java.awt.Image
import java.awt.image.BufferedImage
import java.security.MessageDigest
import java.util.Base64
import javax.imageio.ImageIO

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

    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "persian-calendar.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.multiplatform.ui)
            implementation(libs.kotlinx.browser)
        }
    }
}

val launcherIcon = rootProject.file("fastlane/metadata/android/en-US/images/icon.png")
val webCommit =
    providers
        .environmentVariable("GITHUB_SHA")
        .orElse(
            providers
                .exec {
                    commandLine("git", "rev-parse", "HEAD")
                    isIgnoreExitValue = true
                }.standardOutput.asText,
        ).map { it.trim().take(12) }

tasks.named<Copy>("wasmJsProcessResources") {
    inputs.property("webCommit", webCommit)
    filesMatching("index.html") {
        filter { line -> line.replace("<!-- build-commit -->", """<meta name="build-commit" content="${webCommit.get()}">""") }
    }
    inputs.file(launcherIcon)
    doLast {
        val icon = ImageIO.read(launcherIcon)
        for (size in listOf(192, 512)) {
            val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
            val graphics = image.createGraphics()
            graphics.drawImage(icon.getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null)
            graphics.dispose()
            ImageIO.write(image, "png", destinationDir.resolve("icon-$size.png"))
        }
    }
}

val worker = file("src/wasmJsMain/sw.js")
val distribution = layout.buildDirectory.dir("dist/wasmJs/productionExecutable")
tasks.named("wasmJsBrowserDistribution") {
    inputs.file(worker)
    doLast {
        val dir = distribution.get().asFile
        val index = dir.resolve("index.html")
        // Keep development builds free of service workers.
        index.writeText(
            index.readText().replace("<!-- offline -->",
                """
                <script>
                  if ("serviceWorker" in navigator) navigator.serviceWorker.register("./sw.js").catch(console.error)
                </script>
                """.trimIndent()
            )
        )
        val digest = MessageDigest.getInstance("SHA-256")
        val assets =
            dir
                .walkTopDown()
                .filter { it.isFile && it.extension !in listOf("map", "txt") }
                .map { it.relativeTo(dir).invariantSeparatorsPath }
                .filter { it != "sw.js" }
                .sorted()
                .associateWith { path ->
                    Base64.getEncoder().encodeToString(digest.digest(dir.resolve(path).readBytes()))
                }
        val manifest = groovy.json.JsonOutput.toJson(assets)
        // Keep the active cache intact until the new worker and its assets are ready.
        digest.update(worker.readBytes())
        digest.update(manifest.toByteArray())
        dir.resolve("sw.js").writeText(
            "const revision = '${digest.digest().toHexString()}'\n" +
                "const assets = $manifest\n" + worker.readText(),
        )
    }
}

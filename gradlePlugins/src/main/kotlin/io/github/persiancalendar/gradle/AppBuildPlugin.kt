package io.github.persiancalendar.gradle

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test

class AppBuildPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.plugins.withId("com.android.application") {
            target.tasks.withType(Test::class.java).configureEach {
                it.dependsOn(":shared:testAndroidHostTest")
            }
        }

        // Codegen runs only in the module(s) that bundle the source data
        // (currently the shared KMP module).
        if (target.file("data/events/events.json").exists()) {
            val taskProvider =
                target.tasks.register("codegenerators", CodeGenerators::class.java) {
                    it.configure()
                }

            target.plugins.withId("com.android.application") {
                val androidComponents =
                    target.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
                androidComponents.onVariants { variant ->
                    variant.sources.kotlin?.addGeneratedSourceDirectory(
                        taskProvider,
                        CodeGenerators::getGeneratedAppSrcDir,
                    )
                }
            }
        }

        // ./gradlew :shared:downloadIcons
        if (target.name == "shared")
            target.tasks.register(
                "downloadIcons",
                MaterialSymbolsDownload::class.java,
            ) {
                it.iconsByVariant.set(
                    mapOf(
                        "filled" to
                            listOf(
                                "3d_rotation", "add", "android", "arrow_back", "backspace", "brightness_4",
                                "brightness_7", "calendar_month", "calendar_view_day", "calendar_view_week",
                                "cancel", "check", "close", "construction", "date_range", "delete", "done",
                                "edit", "email", "expand_more", "explore", "folder", "fullscreen",
                                "fullscreen_exit", "grid_3x3", "help", "image", "info",
                                "keyboard_arrow_down", "keyboard_arrow_left", "keyboard_arrow_right",
                                "keyboard_arrow_up", "location_on", "map", "menu", "mode_night",
                                "more_horiz", "more_vert", "motorcycle", "my_location", "nightlight_round",
                                "open_in_browser", "open_in_new", "palette",
                                "play_arrow", "print", "remove_circle_outline", "restore", "search",
                                "settings", "settings_backup_restore", "share", "social_distance",
                                "sports_esports", "stop", "swap_vertical_circle", "sync_alt", "translate",
                                "widgets", "yard",
                            ),
                        "outlined" to
                            listOf(
                                "light_mode", "location_on", "palette", "swipe_down", "swipe_up", "widgets",
                                "mobile_info",
                            ),
                        "rounded" to listOf("drag_handle"),
                    ),
                )
                it.outputRootDir.set(
                    target.layout.projectDirectory.dir("src/commonMain/kotlin/com/byagowi/persiancalendar/ui/icons/material"),
                )
                it.outputs.upToDateWhen { false }
            }

        target.tasks.register("updateDependenciesReport", DependenciesReport::class.java) {
            it.configurationName.set("releaseRuntimeClasspath")
            it.reportFile.set(target.layout.projectDirectory.file("runtime-dependencies-report.txt"))
        }

        // guard against duplicate task registration (wear, the main app)
        val root = target.rootProject
        val checkSubmodules =
            root.tasks.findByName("checkSubmodules") ?: run {
                root.tasks.register("checkSubmodules", SubmoduleCheck::class.java)
            }
        target.tasks
            .matching {
                it.name == "preReleaseBuild" || it.name == "preNightlyBuild"
            }.configureEach { it.dependsOn(checkSubmodules) }
    }
}

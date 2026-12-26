package com.byagowi.persiancalendar.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.NavDisplay
import androidx.window.layout.FoldingFeature
import com.byagowi.persiancalendar.ui.utils.FoldPanes

private enum class Pane { Categories, Options }

@Composable
internal fun SettingsPanes(
    fold: FoldingFeature?,
    pagerState: PagerState,
    selectTab: (Int) -> Unit,
    content: @Composable () -> Unit,
) {
    NavDisplay(
        backStack = Pane.entries,
        sceneStrategies = listOf(SettingsStrategy(fold)),
        // Both panes are one destination. The outer NavDisplay owns Back.
        onBack = {},
        entryProvider = { pane ->
            NavEntry(pane) {
                when (pane) {
                    Pane.Categories -> SettingsCategories(SettingsTab.categories, pagerState.currentPage, selectTab)
                    Pane.Options -> content()
                }
            }
        },
    )
}

private data class SettingsStrategy(val fold: FoldingFeature?) : SceneStrategy<Pane> {
    override fun SceneStrategyScope<Pane>.calculateScene(entries: List<NavEntry<Pane>>): Scene<Pane>? =
        if (entries.size == 2) SettingsScene(entries, fold) else null
}

private data class SettingsScene(
    override val entries: List<NavEntry<Pane>>,
    val fold: FoldingFeature?,
) : Scene<Pane> {
    override val key = Pane.Categories
    override val previousEntries = emptyList<NavEntry<Pane>>()
    override val content: @Composable () -> Unit = {
        if (fold != null) FoldPanes(
            fold = fold,
            first = { entries.first().Content() },
            second = { entries.last().Content() },
        ) else Row(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            Box(Modifier.width(288.dp)) { entries.first().Content() }
            Box(Modifier.weight(1f)) { entries.last().Content() }
        }
    }
}

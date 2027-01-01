package com.byagowi.persiancalendar.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.athan
import com.byagowi.persiancalendar.shared.generated.resources.athan_disabled_summary
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.prayer_times_settings_hint
import com.byagowi.persiancalendar.shared.generated.resources.pref_notification
import com.byagowi.persiancalendar.shared.generated.resources.pref_ui
import com.byagowi.persiancalendar.shared.generated.resources.pref_widget
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.theme.animateColor
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsPage(
    categories: List<SettingsCategory>,
    state: PagerState,
    landscape: Boolean,
    expanded: Boolean,
    panes: @Composable (select: (Int) -> Unit, options: @Composable () -> Unit) -> Unit,
    surface: @Composable (@Composable () -> Unit) -> Unit,
    hasLocation: Boolean,
    interfaceOptions: @Composable () -> Unit,
    calendarOptions: @Composable () -> Unit,
    locationOptions: @Composable () -> Unit,
    athanOptions: @Composable () -> Unit,
    bottomPadding: Dp = 0.dp,
    disableStickyHeader: Boolean = false,
    notificationOptions: @Composable () -> Unit = {},
    widgetOptions: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
) {
    val listStates = categories.map { rememberLazyListState() }
    SettingsPager(categories, state, landscape, expanded, panes, surface) { index ->
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            val listState = listStates[index]
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomPadding)) {
                val scrolled = listState.canScrollBackward
                when (categories[index]) {
                    SettingsCategory.InterfaceCalendar -> {
                        settingsSection(scrolled, disableStickyHeader, Res.string.pref_ui, content = interfaceOptions)
                        settingsSection(scrolled, disableStickyHeader, Res.string.calendar, content = calendarOptions)
                    }
                    SettingsCategory.WidgetNotification -> {
                        settingsSection(scrolled, disableStickyHeader, Res.string.pref_notification, content = notificationOptions)
                        settingsSection(scrolled, disableStickyHeader, Res.string.pref_widget, content = widgetOptions)
                    }
                    SettingsCategory.LocationAthan -> {
                        settingsSection(scrolled, disableStickyHeader, Res.string.location, {
                            if (!hasLocation) stringResource(Res.string.prayer_times_settings_hint) else null
                        }, locationOptions)
                        settingsSection(scrolled, disableStickyHeader, Res.string.athan, {
                            if (!hasLocation) stringResource(Res.string.athan_disabled_summary) else null
                        }, athanOptions)
                        item { footer() }
                    }
                }
            }
            ScrollShadow(listState)
        }
    }
}

private fun LazyListScope.settingsSection(
    canScrollBackward: Boolean,
    disableStickyHeader: Boolean,
    title: StringResource,
    subtitle: @Composable () -> String? = { null },
    content: @Composable () -> Unit,
) {
    if (disableStickyHeader)
        item {
            SettingsSectionLayout(title = title, subtitle = subtitle())
        }
    else
        stickyHeader {
            Box(
                if (canScrollBackward)
                    Modifier.background(
                        Brush.verticalGradient(
                            .75f to
                                animateColor(
                                    MaterialTheme.colorScheme.surface.copy(alpha = .9f),
                                ).value,
                            1f to Color.Transparent,
                        ),
                    )
                else
                    Modifier,
            ) { SettingsSectionLayout(title = title, subtitle = subtitle()) }
        }
    item { SettingsGroup(content) }
}

package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.athan
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.pref_interface
import com.byagowi.persiancalendar.shared.generated.resources.pref_notification
import com.byagowi.persiancalendar.shared.generated.resources.pref_widget
import com.byagowi.persiancalendar.shared.generated.resources.spaced_and
import com.byagowi.persiancalendar.ui.icons.material.filled.locationOnIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.paletteIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.widgetsIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.locationOnOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.paletteOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.widgetsOutlinedIcon
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

enum class SettingsCategory(
    private val outlinedIcon: ImageVector,
    private val filledIcon: ImageVector,
    private val firstTitle: StringResource,
    private val secondTitle: StringResource,
) {
    InterfaceCalendar(
        outlinedIcon = paletteOutlinedIcon,
        filledIcon = paletteIcon,
        firstTitle = Res.string.pref_interface,
        secondTitle = Res.string.calendar,
    ),
    WidgetNotification(
        outlinedIcon = widgetsOutlinedIcon,
        filledIcon = widgetsIcon,
        firstTitle = Res.string.pref_notification,
        secondTitle = Res.string.pref_widget,
    ),
    LocationAthan(
        outlinedIcon = locationOnOutlinedIcon,
        filledIcon = locationOnIcon,
        firstTitle = Res.string.location,
        secondTitle = Res.string.athan,
    );

    @Composable
    fun Title(modifier: Modifier = Modifier) {
        Text(
            stringResource(firstTitle) + stringResource(Res.string.spaced_and) +
                stringResource(
                    secondTitle,
                ),
            modifier = modifier,
        )
    }

    @Composable
    fun Icon(isSelected: Boolean, modifier: Modifier = Modifier) {
        Crossfade(
            targetState = isSelected,
            modifier = modifier,
        ) { Icon(if (it) filledIcon else outlinedIcon, contentDescription = null) }
    }
}

@Composable
fun SettingsCategories(
    categories: List<SettingsCategory>,
    selectedIndex: Int,
    selectTab: (Int) -> Unit,
) {
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    val indicator = bounds[selectedIndex]?.let { animateRectAsState(it) }
    val color = MaterialTheme.colorScheme.secondaryContainer
    Column(
        Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .drawBehind {
                val rect = indicator?.value ?: return@drawBehind
                drawRoundRect(color, rect.topLeft, rect.size, CornerRadius(rect.height / 2))
            },
    ) {
        val colors =
            NavigationDrawerItemDefaults.colors(
                selectedContainerColor = Color.Transparent,
                unselectedTextColor = LocalContentColor.current,
                unselectedIconColor = LocalContentColor.current,
            )
        categories.forEachIndexed { index, tab ->
            val selected = selectedIndex == index
            NavigationDrawerItem(
                label = { tab.Title() },
                icon = { tab.Icon(selected) },
                selected = selected,
                modifier =
                    Modifier.onPlaced {
                        bounds[index] = Rect(it.positionInParent(), it.size.toSize())
                    },
                colors = colors,
                onClick = { selectTab(index) },
            )
        }
    }
}

@Composable
fun SettingsTabs(
    categories: List<SettingsCategory>,
    selectedIndex: Int,
    landscape: Boolean,
    selectTab: (Int) -> Unit,
) {
    PrimaryTabRow(
        selectedTabIndex = selectedIndex,
        contentColor = LocalContentColor.current,
        containerColor = Color.Transparent,
        divider = {},
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                Modifier.tabIndicatorOffset(selectedIndex),
                width = if (landscape) 92.dp else 64.dp,
                color = LocalContentColor.current.copy(alpha = AppBlendAlpha),
            )
        },
    ) {
        categories.forEachIndexed { index, tab ->
            val tabModifier = Modifier.clip(MaterialTheme.shapes.large)
            val isSelected = selectedIndex == index

            fun onClick() {
                selectTab(index)
            }
            if (landscape)
                Tab(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            tab.Icon(isSelected)
                            Spacer(Modifier.width(8.dp))
                            tab.Title()
                        }
                    },
                    modifier = tabModifier,
                    selected = isSelected,
                    onClick = ::onClick,
                )
            else
                Tab(
                    icon = { tab.Icon(isSelected) },
                    text = { tab.Title() },
                    modifier = tabModifier,
                    selected = isSelected,
                    onClick = ::onClick,
                )
        }
    }
}

@Composable
fun useSettingsPanes() = LocalWindowInfo.current.containerDpSize.width >= 840.dp

@Composable
fun SettingsSplitLayout(
    categories: @Composable () -> Unit,
    options: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        Box(Modifier.width(288.dp)) { categories() }
        Box(Modifier.weight(1f)) { options() }
    }
}

@Composable
fun SettingsPager(
    categories: List<SettingsCategory>,
    state: PagerState,
    landscape: Boolean,
    expanded: Boolean,
    panes: @Composable (select: (Int) -> Unit, options: @Composable () -> Unit) -> Unit,
    surface: @Composable (@Composable () -> Unit) -> Unit,
    content: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    if (expanded) {
        val slideFraction = remember { Animatable(0f) }

        fun select(index: Int) {
            if (index == state.currentPage) return
            scope.launch {
                slideFraction.snapTo(if (index > state.currentPage) 1f else -1f)
                state.requestScrollToPage(index)
                slideFraction.animateTo(0f, tween(220))
            }
        }
        panes(::select) {
            surface {
                HorizontalPager(state) { page ->
                    Box(
                        Modifier.graphicsLayer {
                            val fraction = slideFraction.value
                            translationY = 16.dp.toPx() * fraction
                            alpha = 1f - .25f * abs(fraction)
                        }
                    ) { content(page) }
                }
            }
        }
    } else {
        Column {
            SettingsTabs(categories, state.currentPage, landscape) { index ->
                scope.launch { state.animateScrollToPage(index) }
            }
            surface { HorizontalPager(state) { content(it) } }
        }
    }
}

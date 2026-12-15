package com.byagowi.persiancalendar.ui.settings

import android.app.StatusBarManager
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.cutoutPath
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.content.edit
import androidx.core.content.getSystemService
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.LOG_TAG
import com.byagowi.persiancalendar.PREF_DYNAMIC_ICON_ENABLED
import com.byagowi.persiancalendar.PREF_THEME_CYBERPUNK
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.customImageName
import com.byagowi.persiancalendar.global.isCyberpunk
import com.byagowi.persiancalendar.global.isDynamicIconEnabled
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.service.PersianCalendarTileService
import com.byagowi.persiancalendar.service.PersianCalendarWallpaperService
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.add_quick_settings_tile
import com.byagowi.persiancalendar.shared.generated.resources.add_widget
import com.byagowi.persiancalendar.shared.generated.resources.athan
import com.byagowi.persiancalendar.shared.generated.resources.athan_disabled_summary
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.dynamic_icon
import com.byagowi.persiancalendar.shared.generated.resources.live_wallpaper_settings
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.prayer_times_settings_hint
import com.byagowi.persiancalendar.shared.generated.resources.pref_interface
import com.byagowi.persiancalendar.shared.generated.resources.pref_notification
import com.byagowi.persiancalendar.shared.generated.resources.pref_ui
import com.byagowi.persiancalendar.shared.generated.resources.pref_widget
import com.byagowi.persiancalendar.shared.generated.resources.screensaver_settings
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.shared.generated.resources.spaced_and
import com.byagowi.persiancalendar.ui.about.ColorSchemeDemoDialog
import com.byagowi.persiancalendar.ui.about.ConverterDialog
import com.byagowi.persiancalendar.ui.about.DynamicColorsDialog
import com.byagowi.persiancalendar.ui.about.FontWeightsDialog
import com.byagowi.persiancalendar.ui.about.IconsDemoDialog
import com.byagowi.persiancalendar.ui.about.ScheduleAlarm
import com.byagowi.persiancalendar.ui.about.ShapesDemoDialog
import com.byagowi.persiancalendar.ui.about.TypographyDemoDialog
import com.byagowi.persiancalendar.ui.calendar.DeviceCalendarEventsCache
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.DialogSurface
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.common.appTransformable
import com.byagowi.persiancalendar.ui.icons.material.filled.checkIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.locationOnIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.paletteIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.widgetsIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.locationOnOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.paletteOutlinedIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.widgetsOutlinedIcon
import com.byagowi.persiancalendar.ui.settings.interfacecalendar.CalendarSettings
import com.byagowi.persiancalendar.ui.settings.interfacecalendar.InterfaceSettings
import com.byagowi.persiancalendar.ui.settings.locationathan.AthanSettings
import com.byagowi.persiancalendar.ui.settings.locationathan.LocationSettings
import com.byagowi.persiancalendar.ui.settings.wallpaper.WallpaperConfigurationActivity
import com.byagowi.persiancalendar.ui.settings.widgetnotification.AddWidgetDialog
import com.byagowi.persiancalendar.ui.settings.widgetnotification.NotificationSettings
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetSettings
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.theme.appDialogProperties
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.ui.utils.rememberSeparatingFold
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import com.byagowi.persiancalendar.utils.supportsDynamicIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.SettingsScreen(
    openNavigationRail: () -> Unit,
    deviceEventsCache: DeviceCalendarEventsCache,
    navigateToMap: () -> Unit,
    initialTab: SettingsTab,
    destination: String?,
    destinationItem: String?,
    modifier: Modifier = Modifier,
) {
    val cutoutPath = WindowInsets.cutoutPath
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            Column(Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
                TopAppBar(
                    windowInsets = WindowInsets(),
                    title = {
                        AnimatedContent(
                            targetState = stringResource(Res.string.settings),
                            transitionSpec = appCrossfadeSpec,
                        ) { state -> Text(state) }
                    },
                    colors = appTopAppBarColors(),
                    navigationIcon = {
                        NavigationOpenNavigationRailIcon(openNavigationRail)
                    },
                    actions = {
                        var showAddWidgetDialog by rememberSaveable { mutableStateOf(false) }
                        Box(
                            Modifier
                                .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                                .clearAndSetSemantics {},
                        ) {
                            ThreeDotsDropdownMenu { closeMenu ->
                                MenuItems(
                                    openAddWidgetDialog = {
                                        closeMenu(); showAddWidgetDialog = true
                                    },
                                    closeMenu = closeMenu,
                                    cutoutPath = cutoutPath,
                                )
                            }
                        }
                        if (showAddWidgetDialog) AddWidgetDialog { showAddWidgetDialog = false }
                    },
                )
            }
        },
    ) { paddingValues ->
        Column(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            val pagerState = rememberPagerState(
                initialPage = initialTab.ordinal,
                pageCount = SettingsTab.entries::size,
            )
            val coroutineScope = rememberCoroutineScope()

            val listStates = SettingsTab.entries.map { rememberLazyListState() }
            val fold = rememberSeparatingFold()
            val expanded = fold != null || LocalWindowInfo.current.containerDpSize.width >= 840.dp
            val selectTab: (Int) -> Unit = { index ->
                coroutineScope.launch {
                    if (expanded) pagerState.scrollToPage(index)
                    else pagerState.animateScrollToPage(index)
                }
            }

            @Composable
            fun Options() {
                ScreenSurface {
                    val disableStickyHeader = isTalkBackEnabled || customImageName != null
                    HorizontalPager(state = pagerState) { index ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                                ),
                        ) {
                            val listState = listStates[index]
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding()),
                            ) {
                                SettingsTab.entries[index].content(
                                    this@LazyColumn,
                                    listState,
                                    disableStickyHeader,
                                    destination,
                                    destinationItem,
                                    navigateToMap,
                                    deviceEventsCache,
                                )
                            }
                            ScrollShadow(listState)
                        }
                    }
                }
            }

            if (expanded) {
                SettingsPanes(
                    fold = fold,
                    pagerState = pagerState,
                    selectTab = selectTab,
                    options = { Options() },
                )
            } else {
                PrimaryTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    contentColor = LocalContentColor.current,
                    containerColor = Color.Transparent,
                    divider = {},
                    indicator = {
                        TabRowDefaults.PrimaryIndicator(
                            Modifier.tabIndicatorOffset(pagerState.currentPage),
                            width = if (isLandscape()) 92.dp else 64.dp,
                            color = LocalContentColor.current.copy(alpha = AppBlendAlpha),
                        )
                    },
                ) {
                    SettingsTab.entries.forEachIndexed { index, tab ->
                        val tabModifier = Modifier.clip(MaterialTheme.shapes.large)
                        val isSelected = pagerState.currentPage == index
                        fun onClick() {
                            selectTab(index)
                        }
                        if (isLandscape()) Tab(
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
                        ) else Tab(
                            icon = { tab.Icon(isSelected) },
                            text = { tab.Title() },
                            modifier = tabModifier,
                            selected = isSelected,
                            onClick = ::onClick,
                        )
                    }
                }
                Options()
            }
        }
    }
}

enum class SettingsTab(
    private val outlinedIcon: ImageVector,
    private val filledIcon: ImageVector,
    private val firstTitle: StringResource,
    private val secondTitle: StringResource,
    val content: LazyListScope.(
        listState: LazyListState,
        disableStickyHeader: Boolean,
        destination: String?,
        destinationItem: String?,
        navigateToMap: () -> Unit,
        deviceEventsCache: DeviceCalendarEventsCache,
    ) -> Unit,
) {
    InterfaceCalendar(
        outlinedIcon = paletteOutlinedIcon,
        filledIcon = paletteIcon,
        firstTitle = Res.string.pref_interface,
        secondTitle = Res.string.calendar,
        content = { listState, disableStickyHeader, destination, destinationItem, _, deviceEventsCache ->
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.pref_ui,
            ) { InterfaceSettings(destination = destination) }
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.calendar,
            ) { CalendarSettings(destination, destinationItem, deviceEventsCache) }
        },
    ),
    WidgetNotification(
        outlinedIcon = widgetsOutlinedIcon,
        filledIcon = widgetsIcon,
        firstTitle = Res.string.pref_notification,
        secondTitle = Res.string.pref_widget,
        content = { listState, disableStickyHeader, _, _, _, _ ->
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.pref_notification,
            ) { NotificationSettings() }
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.pref_widget,
            ) { WidgetSettings() }
        },
    ),
    LocationAthan(
        outlinedIcon = locationOnOutlinedIcon,
        filledIcon = locationOnIcon,
        firstTitle = Res.string.location,
        secondTitle = Res.string.athan,
        content = { listState, disableStickyHeader, destination, _, navigateToMap, _ ->
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.location,
                subtitle = {
                    if (coordinates == null) stringResource(Res.string.prayer_times_settings_hint) else null
                },
            ) { LocationSettings(navigateToMap = navigateToMap) }
            settingsSection(
                canScrollBackward = listState.canScrollBackward,
                disableStickyHeader = disableStickyHeader,
                title = Res.string.athan,
                subtitle = {
                    if (coordinates == null) stringResource(Res.string.athan_disabled_summary) else null
                },
            ) { AthanSettings(destination) }
        },
    );

    @Composable
    fun Title(modifier: Modifier = Modifier) {
        Text(
            stringResource(firstTitle) + stringResource(Res.string.spaced_and) + stringResource(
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
private fun MenuItems(
    openAddWidgetDialog: () -> Unit,
    closeMenu: () -> Unit,
    cutoutPath: Path?,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    AppDropdownMenuItem(
        text = { Text(stringResource(Res.string.live_wallpaper_settings)) },
        trailingIcon = {
            val componentName = ComponentName(context, PersianCalendarWallpaperService::class.java)
            val isCurrent = runCatching {
                WallpaperManager.getInstance(context)?.wallpaperInfo?.component == componentName
            }.getOrNull() ?: false
            if (BuildConfig.DEVELOPMENT || isCurrent) Box(
                Modifier.clickable {
                    closeMenu()
                    runCatching {
                        val intent = if (isCurrent) Intent(
                            context,
                            WallpaperConfigurationActivity::class.java,
                        ) else Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            componentName,
                        )
                        context.startActivity(intent)
                    }.onFailure(logException).onFailure { showUnsupportedActionToast(context) }
                },
            ) {
                val icon = if (isCurrent) settingsIcon else checkIcon
                Icon(imageVector = icon, contentDescription = stringResource(Res.string.accept))
            }
        },
    ) {
        closeMenu()
        runCatching {
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }.onFailure(logException).onFailure { showUnsupportedActionToast(context) }
    }
    AppDropdownMenuItem({ Text(stringResource(Res.string.screensaver_settings)) }) {
        closeMenu()
        runCatching {
            context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
        }.onFailure(logException).onFailure { showUnsupportedActionToast(context) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AppDropdownMenuItem({ Text(stringResource(Res.string.add_quick_settings_tile)) }) {
            closeMenu()
            context.getSystemService<StatusBarManager>()?.requestAddTileService(
                ComponentName(
                    context.packageName, PersianCalendarTileService::class.qualifiedName.orEmpty(),
                ),
                resources.getString(com.byagowi.persiancalendar.shared.R.string.app_name),
                Icon.createWithResource(context, R.drawable.day19),
                {},
                {},
            )
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching {
            AppWidgetManager.getInstance(
                context,
            )?.isRequestPinAppWidgetSupported
        }.getOrNull() == true) {
        AppDropdownMenuItem(
            text = { Text(stringResource(Res.string.add_widget)) },
            onClick = openAddWidgetDialog,
        )
    }
    if (supportsDynamicIcon(mainCalendar, language)) AppDropdownMenuCheckableItem(
        text = { Text(stringResource(Res.string.dynamic_icon)) },
        isChecked = isDynamicIconEnabled,
    ) {
        context.preferences.edit { putBoolean(PREF_DYNAMIC_ICON_ENABLED, it) }
        closeMenu()
    }

    if (!BuildConfig.DEVELOPMENT) return // Rest are development only functionalities
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Static vs generated icons") }) { showDialog = true }
        if (showDialog) IconsDemoDialog { showDialog = false }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Dynamic Colors") }) { showDialog = true }
        if (showDialog) DynamicColorsDialog { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Color Scheme") }) { showDialog = true }
        if (showDialog) ColorSchemeDemoDialog { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Typography") }) { showDialog = true }
        if (showDialog) TypographyDemoDialog { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Shapes") }) { showDialog = true }
        if (showDialog) ShapesDemoDialog { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Font Weights") }) { showDialog = true }
        if (showDialog) FontWeightsDialog { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("WindowInsets.cutoutPath") }) { showDialog = true }
        if (showDialog) CutoutDialog(cutoutPath) { showDialog = false }
    }
    AppDropdownMenuCheckableItem(
        text = { Text("Cyberpunk") },
        isChecked = isCyberpunk,
        onValueChange = {
            context.preferences.edit { putBoolean(PREF_THEME_CYBERPUNK, it) }
            closeMenu()
        },
    )
    val activity = LocalActivity.current
    AppDropdownMenuItem({ Text("Clear preferences store and exit") }) {
        context.preferences.edit { clear() }
        activity?.finish()
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Schedule an alarm") }) { showDialog = true }
        if (showDialog) ScheduleAlarm { showDialog = false }
    }
    run {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AppDropdownMenuItem({ Text("Converter") }) { showDialog = true }
        if (showDialog) ConverterDialog { showDialog = false }
    }

    HorizontalDivider()

    var command by remember { mutableStateOf("") }
    if (command.isNotBlank()) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val result = remember(command) {
            Runtime.getRuntime()?.exec(command)?.inputStream?.bufferedReader()?.readText().orEmpty()
        }
        val shareFacilitator = ShareFacilitator.create(stringResource(Res.string.settings))
        AppDialog(
            onDismissRequest = { command = "" },
            neutralButton = {
                TextButton(
                    onClick = { shareFacilitator.shareTextFile(result, "log.txt", "text/plain") },
                ) { Text("Share") }
            },
        ) { Text(result) }
    }
    listOf(
        "Filtered Log Viewer" to "logcat -v raw -t 500 *:S $LOG_TAG:V AndroidRuntime:E",
        "Unfiltered Log Viewer" to "logcat -v raw -t 500",
    ).forEach { [title, cmd] -> AppDropdownMenuItem({ Text(title) }) { command = cmd } }

    HorizontalDivider()

    listOf(
        "Log 'Hello'" to { debugLog("Hello!") },
        "Handled Crash" to { logException(Exception("Logged Crash!")) },
        // "Log 'Hello'" to { error("Unhandled Crash!") }
    ).forEach { [text, action] -> AppDropdownMenuItem(text = { Text(text) }, onClick = action) }

    HorizontalDivider()

    AppDropdownMenuItem({ Text("Start Dream") }) {
        // https://stackoverflow.com/a/23112947
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_MAIN).setClassName(
                    "com.android.systemui", "com.android.systemui.Somnambulator",
                ),
            )
        }.onFailure(logException).getOrNull().debugAssertNotNull
    }
}

@Composable
private fun CutoutDialog(
    cutoutPath: Path?,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val containerSize = LocalWindowInfo.current.containerSize.toSize()
    BasicAlertDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        properties = appDialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogSurface {
            val scale = rememberSaveable { mutableFloatStateOf(.75f) }
            val offsetX = rememberSaveable { mutableFloatStateOf(0f) }
            val offsetY = rememberSaveable { mutableFloatStateOf(0f) }
            val colorScheme = MaterialTheme.colorScheme
            Canvas(
                Modifier
                    .fillMaxSize()
                    .appTransformable(
                        scale = scale,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        disableHorizontalLimit = true,
                        disableVerticalLimit = true,
                        scaleRange = .75f..2f,
                    )
                    .graphicsLayer {
                        this.scaleX = scale.floatValue
                        this.scaleY = scale.floatValue
                        this.translationX = offsetX.floatValue
                        this.translationY = offsetY.floatValue
                    },
            ) {
                drawRect(colorScheme.primary, size = containerSize)
                cutoutPath?.let { drawPath(it, colorScheme.surface) }
            }
        }
    }
}

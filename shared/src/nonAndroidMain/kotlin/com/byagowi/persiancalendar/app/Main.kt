package com.byagowi.persiancalendar.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CityItem
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.entities.orderedOtherCalendars
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_license_title
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.shared.generated.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.ui.AppScaffold
import com.byagowi.persiancalendar.ui.NavigationRailHeader
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.SkyAction
import com.byagowi.persiancalendar.ui.calendar.CalendarActions
import com.byagowi.persiancalendar.ui.calendar.CalendarSearchBar
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.common.AnimatedScreenSurface
import com.byagowi.persiancalendar.ui.common.LocalScreenTransitions
import com.byagowi.persiancalendar.ui.common.NavigationArrow
import com.byagowi.persiancalendar.ui.common.ShareActionButton
import com.byagowi.persiancalendar.ui.converter.ConverterActions
import com.byagowi.persiancalendar.ui.converter.ConverterModePicker
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.theme.styledTypography
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.rememberResourceEnvironment
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
fun CalendarApp(state: CalendarState, enableTransparency: Boolean = false) {
    val dark = isSystemInDarkTheme()
    SideEffect { state.systemDark = dark }
    val family =
        FontFamily(
            Font(Res.font.noto_naskh_arabic_ui),
            Font(Res.font.noto_naskh_arabic_ui_bold, FontWeight.Bold),
        )
    CalendarApp(state, family, enableTransparency)
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun CalendarApp(state: CalendarState, family: FontFamily, enableTransparency: Boolean = false) {
    val colors = if (state.dark) darkColors else lightColors
    val base = MaterialTheme.typography
    val typography =
        remember(base, family) {
            val rasterization =
                FontRasterizationSettings(
                    smoothing = FontSmoothing.AntiAlias,
                    hinting = FontHinting.Slight,
                    subpixelPositioning = false,
                    autoHintingForced = false,
                )
            val platform = PlatformTextStyle(null, PlatformParagraphStyle(rasterization))
            styledTypography(base, family, bold = false) {
                // Skia trims the leading Android reserves for Arabic fallback glyphs.
                copy(
                    platformStyle = platform,
                    lineHeight =
                        when (fontSize) {
                            12.sp -> 22.sp
                            45.sp -> 84.sp
                            else -> fontSize * 1.73f
                        },
                    lineHeightStyle =
                        LineHeightStyle(
                            alignment = if (fontSize >= 32.sp) LineHeightStyle.Alignment.Center else LineHeightStyle.Alignment(.4f),
                            trim = LineHeightStyle.Trim.None,
                        ),
                )
            }
        }
    CompositionLocalProvider(
        LocalLayoutDirection provides if (state.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialExpressiveTheme(colorScheme = colors, typography = typography) {
            key(state.language) {
                var ready by remember { mutableStateOf(false) }
                val environment = rememberResourceEnvironment()
                LaunchedEffect(Unit) {
                    loadDateNames(environment, state.language)
                    ready = true
                }
                if (ready)
                    Surface(
                        modifier =
                            Modifier.fillMaxSize().background(
                                headerGradient(state.dark), alpha = if (enableTransparency) .75f else 1f,
                            ),
                        color = Color.Transparent,
                        contentColor = colors.onBackground,
                    ) { App(state) }
            }
        }
    }
}

private val destinations = RailDestination.entries - RailDestination.Exit

private fun screenFor(path: String) =
    destinations.find { it.name.lowercase() == path.substringBefore("/") } ?: RailDestination.Calendar

private fun calendarPageFor(path: String) =
    if (path.startsWith("calendar/")) {
        CalendarView.entries.find { it.page == path.substringAfter('/') }
    } else {
        null
    }

private fun <T : Enum<T>> List<T>.saved(key: String, default: T): T {
    val name = getItem(key)
    return find { it.name == name } ?: default
}

internal val languages =
    mapOf(
        "fa" to "فارسی", "en" to "English", "ps" to "پښتو", "ar" to "العربية",
        "azb" to "تۆرکجه", "ckb" to "کوردی", "de" to "Deutsch", "es" to "Español",
        "fr" to "Français", "glk" to "گيلکي", "id" to "Bahasa Indonesia", "it" to "Italiano",
        "ja" to "日本語", "ku" to "Kurdî", "ne" to "नेपाली", "ota" to "عثمانى",
        "pa-PK" to "پنجابی", "pt" to "Português", "ru" to "Русский", "ta" to "தமிழ்",
        "tg" to "Тоҷикӣ", "tr" to "Türkçe", "uk" to "Українська", "ur" to "اردو",
        "zh-CN" to "中文", "zh-TW" to "繁體中文",
    )

internal fun CityItem.localizedName(language: String) =
    when (language) {
        "fa" -> fa
        "ar" -> ar
        "ckb" -> ckb
        else -> en
    }.ifBlank { en }

class CalendarState(internal val buildCommit: String? = null) {
    var language by mutableStateOf(getItem("language")?.takeIf { it in languages } ?: "fa")
        private set
    val rtl get() = language in setOf("fa", "ps", "ar", "azb", "ckb", "glk", "ota", "pa-PK", "ur")

    fun selectLanguage(code: String) {
        language = code
        setItem("language", code)
        applyLanguage(code, rtl)
    }

    internal var path by mutableStateOf(currentPath())
        private set
    val screen get() = screenFor(path)
    val calendarOptions = CalendarOptions()
    val calendarPage get() = calendarPageFor(path)
    val searching get() = path == "calendar/search"
    var now by mutableLongStateOf(Clock.System.now().toEpochMilliseconds())
    var current by mutableStateOf(today())
    var selected by mutableStateOf(current)
    var theme by mutableStateOf(getItem("theme") ?: if (isBrowser) "dark" else "system")
    var systemDark by mutableStateOf(false)
    val dark get() = if (theme == "system") systemDark else theme == "dark"
    var eventGroups by mutableStateOf(
        getItem("eventGroups")?.split(",")?.let { names ->
            EventGroup.entries.filter { it.name in names }.toSet()
        } ?: when (getItem("events")) {
            "true" -> iranEvents
            "false" -> emptySet()
            else -> if (inIran) setOf(EventGroup.Holidays) else emptySet()
        },
    )
    internal var calendarAccess by mutableStateOf<((Boolean) -> Unit)?>(null)
    internal var showDeviceEvents by mutableStateOf(false)
    internal var createDeviceEvent: ((Jdn, Int?) -> Unit)? = null

    internal fun addEvent(day: Jdn = selected, hour: Int? = null) {
        selected = day
        val create = createDeviceEvent
        if (showDeviceEvents && create != null)
            create(day, hour)
        else
            noteHour = hour ?: 9
    }

    internal var visibleEventsDay by mutableStateOf<Jdn?>(null)
    internal var eventsLoading by mutableStateOf(false)
    internal var deviceEvents by mutableStateOf<Map<Jdn, List<DeviceEvent>>>(emptyMap())
    var showNotes by mutableStateOf(getItem("showNotes") != "false")
    var expanded by mutableStateOf(false)
    var detailTab by mutableStateOf<DetailsTab?>(DetailsTab.Calendar)
    var resetConverter by mutableStateOf<(() -> Unit)?>(null)
    var shareConverter by mutableStateOf<((ShareFacilitator) -> Unit)?>(null)
    var mode by mutableStateOf(ConverterScreenMode.CONVERTER)
    var calendarOrder by mutableStateOf(
        getItem("calendarOrder")
            ?.split(",")
            ?.mapNotNull { name ->
                calendars.find { it.name == name }
            }?.takeIf { it.isNotEmpty() && it.distinct().size == it.size } ?: calendars,
    )
    val mainCalendar get() = calendarOrder.first()
    val secondaryCalendar get() = calendarOrder.getOrNull(1).takeIf { calendarOptions.secondary }
    var calendar by mutableStateOf(mainCalendar)
    var weekStart by mutableStateOf(WeekDay.entries.saved("weekStart", WeekDay.SATURDAY))
    var weekends by mutableStateOf(
        getItem("weekends")?.split(",")?.let { names ->
            WeekDay.entries.filter { it.name in names }.toSet()
        } ?: setOf(WeekDay.FRIDAY),
    )
    var weekNumbers by mutableStateOf(getItem("weeks") == "true")
    var zodiac by mutableStateOf(getItem("zodiac") == "true")
    var scorpio by mutableStateOf(getItem("scorpio") == "true")
    var hijriOffset by mutableIntStateOf(getItem("hijri")?.toIntOrNull()?.coerceIn(-2, 2) ?: 0)
    var method by mutableStateOf(CalculationMethod.entries.saved("method", CalculationMethod.Tehran))
    var highLatitudes by mutableStateOf(HighLatitudesMethod.entries.saved("high", HighLatitudesMethod.NightMiddle))
    var hanafi by mutableStateOf(getItem("hanafi") == "true")
    var midnightOverride by mutableStateOf(getItem("midnight")?.let { key -> MidnightMethod.entries.find { it.name == key } })
    val midnight get() = midnightOverride ?: method.defaultMidnight

    init {
        IslamicDate.islamicOffset = hijriOffset
        updateIslamicCalendar()
    }

    fun updateIslamicCalendar() {
        IslamicDate.useUmmAlQura = eventGroups.none { it in iranEvents } && EventGroup.AfghanHolidays in eventGroups
    }

    var otherDay by mutableStateOf(current)
    var picking by mutableStateOf(false)
    var keyboardSearch by mutableStateOf(false)
    var noteHour by mutableStateOf<Int?>(null)
    private val savedNotes = mutableStateMapOf<Jdn, List<String>>().apply { putAll(readNotes()) }
    val notes get() = if (showNotes) savedNotes.toMap() else emptyMap()

    fun saveNote(day: Jdn, hour: Int, text: String) {
        val hours = savedNotes[day]?.toMutableList() ?: MutableList(24) { "" }
        hours[hour] = text
        val key = noteKey(day, hour)
        if (text.isEmpty()) removeItem(key) else setItem(key, text)
        if (hours.all { it.isEmpty() }) savedNotes.remove(day) else savedNotes[day] = hours
    }

    val converterConfirms = mutableStateListOf<() -> Unit>()
    var astronomyMode by mutableStateOf(AstronomyMode.EARTH)
    var astronomyAction by mutableStateOf<SkyAction?>(null)
    var tropical by mutableStateOf(false)
    var locationSettings by mutableStateOf(false)
    var savedLocation by mutableStateOf(readLocation())
    val location get() = savedLocation ?: defaultLocation
    val savedCity by derivedStateOf {
        savedLocation?.let { values ->
            citiesStore.values.firstOrNull {
                it.key != "CUSTOM" && it.coordinates.latitude == values[0] && it.coordinates.longitude == values[1]
            }
        }
    }
    val cityName get() = savedCity?.localizedName(language)

    fun toggleTheme() {
        setAppearance(if (dark) "light" else "dark")
    }

    fun setAppearance(value: String) {
        theme = value
        setItem("theme", value)
    }

    internal fun updateRoute(target: String) {
        path = target
        calendarOptions.dialog = null
    }

    fun selectSecondaryCalendar(calendar: Calendar?) {
        calendarOptions.secondary = calendar != null
        setItem("secondary", calendarOptions.secondary.toString())
        if (calendar == null) return
        calendarOrder = listOf(mainCalendar) + calendarOrder.orderedOtherCalendars(calendar)
        setItem("calendarOrder", calendarOrder.joinToString(",") { it.name })
    }

    fun openCalendarView(view: CalendarView) {
        if (view.page != null) openPage(view.page) else calendarOptions.dialog = view
    }

    fun openSearch(keyboard: Boolean) {
        keyboardSearch = keyboard
        if (!searching) openPage("search")
    }

    fun openPage(page: String) {
        val target = "${screen.name.lowercase()}/$page"
        if (target == path) return
        pushPage(target)
    }

    fun closePage() = back(screen.name.lowercase())

    fun navigate(destination: RailDestination) = navigateTo(destination.name.lowercase())

    internal var railCollapsed = true

    fun shortcut(key: String, command: Boolean, modified: Boolean): Boolean {
        if (picking || noteHour != null || calendarOptions.dialog != null || !railCollapsed) return false
        if (key == "Escape" && '/' in path) {
            closePage()
            return true
        }
        if (screen != RailDestination.Calendar || calendarPage != null) return false
        if (command && key.equals("f", ignoreCase = true)) {
            openSearch(keyboard = true)
            return true
        }
        if (searching || command || modified) return false
        when (key) {
            "n" -> addEvent()
            "w" -> openCalendarView(CalendarView.WeekView)
            "m" -> openCalendarView(CalendarView.MonthView)
            "y" -> openCalendarView(CalendarView.YearView)
            "a" -> openCalendarView(CalendarView.Schedule)
            "ArrowLeft" -> selected += if (rtl) 1 else -1
            "ArrowRight" -> selected -= if (rtl) 1 else -1
            "PageUp" -> shiftMonth(-1)
            "PageDown" -> shiftMonth(1)
            else -> return false
        }
        return true
    }

    fun shiftMonth(offset: Int) {
        selected = mainCalendar.shiftMonth(selected, offset)
    }
}

@Composable
private fun App(state: CalendarState) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        while (true) {
            delay(60000)
            state.now = Clock.System.now().toEpochMilliseconds()
            val date = today()
            // Astronomy advances its own clock, which may cross midnight at a different time.
            if (state.screen != RailDestination.Astronomy && state.selected == state.current) state.selected = date
            state.current = date
        }
    }
    AppScaffold(
        modifier = Modifier.fillMaxSize(),
        destinations = destinations,
        selected = { it == state.screen }, onSelect = state::navigate,
        header = {
            val season =
                remember(state.current) {
                    Season.fromTimeInMillis(Clock.System.now().toEpochMilliseconds(), null)
                }
            NavigationRailHeader(season, false, state.dark) { state.toggleTheme() }
        },
    ) { rail ->
        SideEffect { state.railCollapsed = rail.targetValue == WideNavigationRailValue.Collapsed }
        val astronomyTime = remember(state.screen) { lazy { AstronomyTime(state) } }
        SharedTransitionLayout(Modifier.weight(1f).fillMaxHeight()) {
            // Search replaces just the toolbar so the calendar keeps its scroll position.
            val route = if (state.searching) "calendar" else state.path
            AnimatedContent(route, transitionSpec = appCrossfadeSpec) { path ->
                CompositionLocalProvider(
                    LocalScreenTransitions provides this@SharedTransitionLayout,
                    LocalNavAnimatedContentScope provides this@AnimatedContent,
                ) {
                    Destination(state, path, astronomyTime) {
                        NavigationArrow(0f) { scope.launch { rail.expand() } }
                    }
                }
            }
        }
    }
    if (state.picking) DateDialog(state)
    state.noteHour?.let { NoteDialog(state, it) }
}

@Composable
private fun Destination(
    state: CalendarState,
    path: String,
    astronomyTime: Lazy<AstronomyTime>,
    navigationIcon: @Composable () -> Unit,
) {
    val screen = screenFor(path)
    val calendarPage = calendarPageFor(path)
    val licenses = path == "about/licenses"
    val mapOpen = path == "astronomy/map" || path == "compass/map"
    Column(Modifier.fillMaxSize()) {
        if (screen != RailDestination.Compass && screen != RailDestination.Astronomy && !mapOpen && calendarPage == null) {
            CalendarSearchBar(screen == RailDestination.Calendar && state.searching) { searching ->
                if (searching)
                    EventSearch(state, requestFocus = state.keyboardSearch)
                else
                    AppTopBar(
                        navigationIcon = {
                            if (licenses) {
                                NavigationArrow(1f, action = state::closePage)
                            } else {
                                navigationIcon()
                            }
                        },
                        title = {
                            when {
                                licenses -> Text(stringResource(Res.string.about_license_title))
                                screen == RailDestination.Calendar -> CalendarTitle(state)
                                screen == RailDestination.Converter -> ConverterModePicker(state.mode, { state.mode = it })
                                else -> Text(stringResource(screen.title))
                            }
                        },
                        actions = { if (!licenses) HeaderActions(state, screen) },
                    )
            }
        }
        when (screen) {
            RailDestination.Calendar -> {
                if (calendarPage == null) CalendarScreen(state) else CalendarViews(state, calendarPage)
            }
            RailDestination.Converter -> {
                Converter(state)
            }
            RailDestination.Compass -> {
                when {
                    path == "compass/level" -> {
                        Level(state::closePage)
                    }
                    mapOpen -> {
                        WorldMap(
                            state,
                            remember { Clock.System.now().toEpochMilliseconds() },
                            (state.location[2] * 3_600_000).toLong(),
                        )
                    }
                    else -> {
                        Compass(state, navigationIcon)
                    }
                }
            }
            RailDestination.Astronomy -> {
                Astronomy(state, remember { astronomyTime.value }, mapOpen, navigationIcon)
            }
            RailDestination.Settings -> {
                Settings(state)
            }
            RailDestination.About -> {
                About(licenses, state.buildCommit) { state.openPage("licenses") }
            }
            RailDestination.Exit -> {}
        }
    }
}

@Composable
private fun RowScope.HeaderActions(state: CalendarState, screen: RailDestination) {
    if (screen == RailDestination.Calendar) {
        CalendarActions(
            showToday = state.selected != state.current,
            today = { state.selected = state.current },
            search = { state.openSearch(keyboard = false) },
        ) { CalendarMenu(state) }
    } else if (screen == RailDestination.Converter) {
        val share = ShareFacilitator.create(stringResource(state.mode.titleRes))
        val reset = state.resetConverter
        val action = state.shareConverter
        ConverterActions(
            mode = state.mode,
            resetVisible = reset != null,
            onReset = { reset?.invoke() },
            pendingConfirms = state.converterConfirms,
            canShare = action != null,
        ) {
            ShareActionButton { action?.invoke(share) }
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    AnimatedScreenSurface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier,
        drawBehindSurface = false,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

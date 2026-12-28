package com.byagowi.persiancalendar.web

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeViewport
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.CityItem
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_license_title
import com.byagowi.persiancalendar.shared.generated.resources.navigate_up
import com.byagowi.persiancalendar.shared.generated.resources.open_navigation_rail
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.shared.generated.resources.share
import com.byagowi.persiancalendar.ui.AppNavigationRail
import com.byagowi.persiancalendar.ui.NavigationRailHeader
import com.byagowi.persiancalendar.ui.RailDestination
import com.byagowi.persiancalendar.ui.astronomy.AstronomyMode
import com.byagowi.persiancalendar.ui.astronomy.SkyAction
import com.byagowi.persiancalendar.ui.calendar.DetailsTab
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import com.byagowi.persiancalendar.ui.common.DrawerArrowDrawable
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.converter.ConverterScreenMode
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.backspaceIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.searchIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.shareIcon
import com.byagowi.persiancalendar.ui.theme.styledTypography
import com.byagowi.persiancalendar.ui.utils.usePersistentRail
import com.byagowi.persiancalendar.web.resources.clear
import com.byagowi.persiancalendar.web.resources.noto_naskh_arabic_ui
import com.byagowi.persiancalendar.web.resources.noto_naskh_arabic_ui_bold
import com.byagowi.persiancalendar.web.resources.notosanssymbolsregularzodiacsubset
import com.byagowi.persiancalendar.web.resources.planet_symbols
import com.byagowi.persiancalendar.web.resources.roboto_latin
import io.github.persiancalendar.calendar.IslamicDate
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.preloadFont
import org.jetbrains.compose.resources.rememberResourceEnvironment
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import com.byagowi.persiancalendar.web.resources.Res as WebRes

@OptIn(ExperimentalComposeUiApi::class, ExperimentalTextApi::class)
fun main() {
    val state = CalendarState()
    applyLanguage(state.language, state.rtl)
    window.addEventListener("languagechange", { event ->
        if (event.isTrusted) applyLanguage(state.language, state.rtl)
    })
    ComposeViewport {
        val colors = if (state.dark) darkColors else lightColors
        val regular by preloadFont(WebRes.font.noto_naskh_arabic_ui)
        val bold by preloadFont(WebRes.font.noto_naskh_arabic_ui_bold, FontWeight.Bold)
        val latin by preloadFont(WebRes.font.roboto_latin)
        val planets by preloadFont(WebRes.font.planet_symbols)
        val zodiac by preloadFont(WebRes.font.notosanssymbolsregularzodiacsubset)
        // Register fallback glyphs with Skia before the first text layout.
        val resolver = LocalFontFamilyResolver.current
        for (font in listOf(latin, planets, zodiac)) {
            resolver.resolve(FontFamily(font ?: return@ComposeViewport))
        }
        val family = FontFamily(regular ?: return@ComposeViewport, bold ?: return@ComposeViewport)
        val base = MaterialTheme.typography
        val typography = remember(base, family) {
            val rasterization = FontRasterizationSettings(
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
                    lineHeight = when (fontSize) {
                        12.sp -> 22.sp
                        45.sp -> 84.sp
                        else -> fontSize * 1.73f
                    },
                    lineHeightStyle = LineHeightStyle(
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
                    if (ready) Surface(Modifier.fillMaxSize(), contentColor = colors.onBackground) { App(state) }
                }
            }
        }
    }
}

private val webDestinations = RailDestination.entries - RailDestination.Exit

private fun <T : Enum<T>> List<T>.saved(key: String, default: T): T {
    val name = localStorage.getItem(key)
    return find { it.name == name } ?: default
}

internal val languages = mapOf(
    "fa" to "فارسی", "en" to "English", "ps" to "پښتو", "ar" to "العربية",
    "azb" to "تۆرکجه", "ckb" to "کوردی", "de" to "Deutsch", "es" to "Español",
    "fr" to "Français", "glk" to "گيلکي", "id" to "Bahasa Indonesia", "it" to "Italiano",
    "ja" to "日本語", "ku" to "Kurdî", "ne" to "नेपाली", "ota" to "عثمانى",
    "pa-PK" to "پنجابی", "pt" to "Português", "ru" to "Русский", "ta" to "தமிழ்",
    "tg" to "Тоҷикӣ", "tr" to "Türkçe", "uk" to "Українська", "ur" to "اردو",
    "zh-CN" to "中文", "zh-TW" to "繁體中文",
)

private fun applyLanguage(code: String, rtl: Boolean) {
    document.documentElement?.setAttribute("lang", code)
    document.documentElement?.setAttribute("dir", if (rtl) "rtl" else "ltr")
    // Reading Locale.current first installs Compose's synchronous languagechange listener.
    if (Locale.current.toLanguageTag() != code) refreshLocale(code)
}

// shortcut: scope the override to dispatch until Compose exposes a web resource locale setter.
@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun refreshLocale(code: String): Unit = js("""
    {
        const previous = Object.getOwnPropertyDescriptor(navigator, 'languages');
        Object.defineProperty(navigator, 'languages', { configurable: true, value: [code] });
        try {
            window.dispatchEvent(new Event('languagechange'));
        } finally {
            if (previous) Object.defineProperty(navigator, 'languages', previous);
            else delete navigator.languages;
        }
    }
""")

internal fun CityItem.localizedName(language: String) = when (language) {
    "fa" -> fa
    "ar" -> ar
    "ckb" -> ckb
    else -> en
}.ifBlank { en }

class CalendarState {
    var language by mutableStateOf(localStorage.getItem("language")?.takeIf { it in languages } ?: "fa")
        private set
    val rtl get() = language in setOf("fa", "ps", "ar", "azb", "ckb", "glk", "ota", "pa-PK", "ur")

    fun selectLanguage(code: String) {
        language = code
        localStorage.setItem("language", code)
        applyLanguage(code, rtl)
    }

    private var path by mutableStateOf(window.location.hash.drop(1))
    val screen get() = webDestinations.find { it.name.lowercase() == path.substringBefore("/") } ?: RailDestination.Calendar
    val licenses get() = path == "about/licenses"
    val mapOpen get() = path == "astronomy/map" || path == "compass/map"
    val levelOpen get() = path == "compass/level"
    val calendarOptions = CalendarOptions()
    val calendarPage get() = if (path.startsWith("calendar/")) {
        CalendarView.entries.find { it.page == path.substringAfter('/') }
    } else null
    val searching get() = path == "calendar/search"
    var now by mutableLongStateOf(Clock.System.now().toEpochMilliseconds())
    var current by mutableStateOf(today())
    var selected by mutableStateOf(current)
    var theme by mutableStateOf(localStorage.getItem("theme") ?: "dark")
    val dark get() = if (theme == "system") window.matchMedia("(prefers-color-scheme: dark)").matches else theme == "dark"
    var eventGroups by mutableStateOf(
        localStorage.getItem("eventGroups")?.split(",")?.let { names ->
            EventGroup.entries.filter { it.name in names }.toSet()
        } ?: when (localStorage.getItem("events")) {
            "true" -> iranEvents
            "false" -> emptySet()
            else -> if (inIran) setOf(EventGroup.Holidays) else emptySet()
        },
    )
    var showNotes by mutableStateOf(localStorage.getItem("showNotes") != "false")
    var expanded by mutableStateOf(false)
    var detailTab by mutableStateOf<DetailsTab?>(DetailsTab.Calendar)
    var resetConverter by mutableStateOf<(() -> Unit)?>(null)
    var shareConverter by mutableStateOf<((ShareFacilitator) -> Unit)?>(null)
    var mode by mutableStateOf(ConverterScreenMode.CONVERTER)
    var calendarOrder by mutableStateOf(
        localStorage.getItem("calendarOrder")?.split(",")?.mapNotNull { name ->
            calendars.find { it.name == name }
        }?.takeIf { it.size == calendars.size && it.containsAll(calendars) } ?: calendars,
    )
    val mainCalendar get() = calendarOrder.first()
    var calendar by mutableStateOf(mainCalendar)
    var weekStart by mutableStateOf(WeekDay.entries.saved("weekStart", WeekDay.SATURDAY))
    var weekends by mutableStateOf(
        localStorage.getItem("weekends")?.split(",")?.let { names ->
            WeekDay.entries.filter { it.name in names }.toSet()
        } ?: setOf(WeekDay.FRIDAY),
    )
    var weekNumbers by mutableStateOf(localStorage.getItem("weeks") == "true")
    var zodiac by mutableStateOf(localStorage.getItem("zodiac") == "true")
    var scorpio by mutableStateOf(localStorage.getItem("scorpio") == "true")
    var hijriOffset by mutableIntStateOf(localStorage.getItem("hijri")?.toIntOrNull()?.coerceIn(-2, 2) ?: 0)
    var method by mutableStateOf(CalculationMethod.entries.saved("method", CalculationMethod.Tehran))
    var highLatitudes by mutableStateOf(HighLatitudesMethod.entries.saved("high", HighLatitudesMethod.NightMiddle))
    var hanafi by mutableStateOf(localStorage.getItem("hanafi") == "true")
    var midnight by mutableStateOf(MidnightMethod.entries.saved("midnight", method.defaultMidnight))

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
        if (text.isEmpty()) localStorage.removeItem(key) else localStorage.setItem(key, text)
        if (hours.all { it.isEmpty() }) savedNotes.remove(day) else savedNotes[day] = hours
    }

    var zonesText by mutableStateOf("")
    var astronomyMode by mutableStateOf(AstronomyMode.EARTH)
    var astronomyAction by mutableStateOf<SkyAction?>(null)
    var tropical by mutableStateOf(false)
    var locationSettings by mutableStateOf(false)
    var savedLocation by mutableStateOf(readLocation())
    val location get() = savedLocation ?: defaultLocation
    val cityName by derivedStateOf {
        savedLocation?.let { values ->
            citiesStore.values.firstOrNull {
                it.key != "CUSTOM" && it.coordinates.latitude == values[0] && it.coordinates.longitude == values[1]
            }?.localizedName(language)
        }
    }

    fun toggleTheme() {
        setAppearance(if (dark) "light" else "dark")
    }

    fun setAppearance(value: String) {
        theme = value
        localStorage.setItem("theme", value)
    }

    fun updateRoute() {
        path = window.location.hash.drop(1)
        calendarOptions.dialog = null
    }

    fun openCalendarView(view: CalendarView) {
        if (view.page != null) openPage(view.page) else calendarOptions.dialog = view
    }

    fun openSearch(keyboard: Boolean) {
        keyboardSearch = keyboard
        if (!searching) openPage("search")
    }

    @OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
    fun openPage(page: String) {
        val target = "${screen.name.lowercase()}/$page"
        if (target == path) return
        window.history.pushState(target.toJsString(), "", "#$target")
        updateRoute()
    }

    @OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
    fun closePage() {
        // A direct link may have a different site behind it in browser history.
        if (window.history.state?.toString() == path) window.history.back()
        else window.location.replace("#" + screen.name.lowercase())
    }

    fun navigate(destination: RailDestination) {
        window.location.hash = destination.name.lowercase()
        updateRoute()
    }

    fun shiftMonth(offset: Int) {
        val start = mainCalendar.getMonthStartFromMonthsDistance(selected, offset)
        val length = mainCalendar.getMonthLength(start.year, start.month)
        selected = Jdn(start) + minOf(length, (selected on mainCalendar).dayOfMonth) - 1
    }
}

@Composable
private fun App(state: CalendarState) {
    val rail = rememberWideNavigationRailState()
    val scope = rememberCoroutineScope()
    val size = LocalWindowInfo.current.containerDpSize
    LaunchedEffect(Unit) {
        window.onhashchange = { state.updateRoute() }
        window.onkeydown = { event ->
            if (state.screen == RailDestination.Calendar && !state.picking && state.noteHour == null &&
                state.calendarOptions.dialog == null && rail.targetValue == WideNavigationRailValue.Collapsed
            ) {
                if (state.calendarPage != null) {
                    // Before the canvas gains focus, Escape reaches only the browser.
                    if (event.key == "Escape" && !event.defaultPrevented) state.closePage()
                } else if ((event.ctrlKey || event.metaKey) && event.key.equals("f", ignoreCase = true)) {
                    event.preventDefault()
                    state.openSearch(keyboard = true)
                } else if (state.searching) {
                    if (event.key == "Escape") state.closePage()
                } else if (!event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) when (event.key) {
                    "w" -> state.openCalendarView(CalendarView.WeekView)
                    "m" -> state.openCalendarView(CalendarView.MonthView)
                    "y" -> state.openCalendarView(CalendarView.YearView)
                    "a" -> state.openCalendarView(CalendarView.Schedule)
                    "ArrowLeft" -> state.selected += if (state.rtl) 1 else -1
                    "ArrowRight" -> state.selected -= if (state.rtl) 1 else -1
                    "PageUp" -> state.shiftMonth(-1)
                    "PageDown" -> state.shiftMonth(1)
                }
            }
        }
        while (true) {
            delay(60000)
            state.now = Clock.System.now().toEpochMilliseconds()
            val date = today()
            if (state.selected == state.current) state.selected = date
            state.current = date
        }
    }
    val menu = stringResource(Res.string.open_navigation_rail)
    Row(Modifier.fillMaxSize().background(headerGradient(state.dark))) {
        AppNavigationRail(
            destinations = webDestinations,
            railState = rail, selected = { it == state.screen }, onSelect = state::navigate,
            header = {
                val season = remember(state.current) {
                    Season.fromTimeInMillis(Clock.System.now().toEpochMilliseconds(), null)
                }
                NavigationRailHeader(season, false, state.dark) { state.toggleTheme() }
            },
        )
        Column(Modifier.weight(1f).fillMaxHeight()) {
            val navigationIcon: @Composable () -> Unit = {
                if (!size.usePersistentRail) IconButton(
                    onClick = { scope.launch { rail.expand() } },
                    modifier = Modifier.semantics { contentDescription = menu },
                ) { DrawerArrowDrawable(0f) }
            }
            if (state.screen == RailDestination.Calendar && state.searching) {
                EventSearch(state, requestFocus = state.keyboardSearch)
            } else if (state.screen != RailDestination.Compass && !state.mapOpen && state.calendarPage == null) Row(
                Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.licenses) {
                    AppIconButton(arrowBackIcon, stringResource(Res.string.navigate_up)) { state.closePage() }
                } else navigationIcon()
                if (state.licenses) Text(stringResource(Res.string.about_license_title), style = MaterialTheme.typography.titleLarge)
                else Header(state)
            }
            when (state.screen) {
                RailDestination.Calendar -> CalendarScreen(state)
                RailDestination.Converter -> Converter(state)
                RailDestination.Compass -> Compass(state, navigationIcon)
                RailDestination.Astronomy -> Astronomy(state)
                RailDestination.Settings -> Settings(state)
                RailDestination.About -> About(state.licenses) { state.openPage("licenses") }
                RailDestination.Exit -> Unit
            }
        }
    }
    if (state.picking) DateDialog(state)
    state.noteHour?.let { NoteDialog(state, it) }
}

@Composable
private fun RowScope.Header(state: CalendarState) {
    when (state.screen) {
        RailDestination.Calendar -> CalendarTitle(state)
        RailDestination.Converter -> AppModesDropDown(
            value = state.mode,
            onValueChange = { state.mode = it },
            items = ConverterScreenMode.entries.associateWith { stringResource(it.titleRes) },
        )
        else -> Text(stringResource(state.screen.title), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.titleLarge)
    }
    Spacer(Modifier.weight(1f))
    TodayActionButton(state.selected != state.current && state.screen in listOf(
        RailDestination.Calendar, RailDestination.Converter, RailDestination.Astronomy,
    )) { state.selected = state.current }
    if (state.screen == RailDestination.Astronomy) {
        AstronomyActions(state)
    }
    if (state.screen == RailDestination.Calendar) {
        AppIconButton(searchIcon, stringResource(Res.string.search_in_events), shortcut = "Ctrl+F") {
            state.openSearch(keyboard = false)
        }
        CalendarMenu(state)
    } else if (state.screen == RailDestination.Converter && state.mode.backspaceReset) {
        state.resetConverter?.let { AppIconButton(backspaceIcon, stringResource(WebRes.string.clear), onClick = it) }
        val share = ShareFacilitator.create(stringResource(state.mode.titleRes))
        state.shareConverter?.let { action -> AppIconButton(shareIcon, stringResource(Res.string.share)) { action(share) } }
    } else if (state.screen == RailDestination.Converter) {
        val share = ShareFacilitator.create(stringResource(state.mode.titleRes))
        val distance = if (state.mode == ConverterScreenMode.DISTANCE) state.distanceLabel() else ""
        AppIconButton(shareIcon, stringResource(Res.string.share)) {
            val text = when (state.mode) {
                ConverterScreenMode.TIME_ZONES -> state.zonesText
                ConverterScreenMode.DISTANCE -> distance
                else -> state.calendarOrder.joinToString("\n") { (state.selected on it).numeric() }
            }
            share.shareText(text)
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

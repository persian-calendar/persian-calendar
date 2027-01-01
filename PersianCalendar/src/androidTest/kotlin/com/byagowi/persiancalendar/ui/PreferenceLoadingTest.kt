package com.byagowi.persiancalendar.ui

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import com.byagowi.persiancalendar.DEFAULT_SELECTED_WIDGET_TEXT_COLOR
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_ASTRONOMICAL_FEATURES
import com.byagowi.persiancalendar.PREF_DREAM_NOISE
import com.byagowi.persiancalendar.PREF_DYNAMIC_ICON_ENABLED
import com.byagowi.persiancalendar.PREF_GEOCODED_CITYNAME
import com.byagowi.persiancalendar.PREF_HIGH_LATITUDES_METHOD
import com.byagowi.persiancalendar.PREF_LATITUDE
import com.byagowi.persiancalendar.PREF_LONGITUDE
import com.byagowi.persiancalendar.PREF_MAIN_CALENDAR_KEY
import com.byagowi.persiancalendar.PREF_MIDNIGHT_METHOD
import com.byagowi.persiancalendar.PREF_OTHER_CALENDARS_KEY
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.PREF_SECONDARY_CALENDAR_IN_TABLE
import com.byagowi.persiancalendar.PREF_SELECTED_LOCATION
import com.byagowi.persiancalendar.PREF_SELECTED_WIDGET_TEXT_COLOR
import com.byagowi.persiancalendar.PREF_SHOW_MOON_IN_SCORPIO
import com.byagowi.persiancalendar.PREF_SHOW_WEEK_OF_YEAR_NUMBER
import com.byagowi.persiancalendar.PREF_SWIPE_DOWN_ACTION
import com.byagowi.persiancalendar.PREF_SWIPE_UP_ACTION
import com.byagowi.persiancalendar.PREF_SYSTEM_DARK_THEME
import com.byagowi.persiancalendar.PREF_SYSTEM_LIGHT_THEME
import com.byagowi.persiancalendar.PREF_THEME
import com.byagowi.persiancalendar.PREF_WALLPAPER_ALTERNATIVE
import com.byagowi.persiancalendar.PREF_WALLPAPER_AUTOMATIC
import com.byagowi.persiancalendar.PREF_WALLPAPER_DARK
import com.byagowi.persiancalendar.PREF_WEEK_ENDS
import com.byagowi.persiancalendar.PREF_WEEK_START
import com.byagowi.persiancalendar.PREF_WHAT_TO_SHOW_WIDGETS
import com.byagowi.persiancalendar.PREF_WIDGETS_PREFER_SYSTEM_COLORS
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.ui.calendar.SwipeDownAction
import com.byagowi.persiancalendar.ui.calendar.SwipeUpAction
import com.byagowi.persiancalendar.ui.calendar.readSwipePreferences
import com.byagowi.persiancalendar.ui.theme.Theme
import com.byagowi.persiancalendar.utils.calendarText
import com.byagowi.persiancalendar.utils.dreamNoise
import com.byagowi.persiancalendar.utils.dynamicIconEnabled
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.readAppearance
import com.byagowi.persiancalendar.utils.readAstronomyPreferences
import com.byagowi.persiancalendar.utils.readCalendars
import com.byagowi.persiancalendar.utils.readLocation
import com.byagowi.persiancalendar.utils.readPrayerSettings
import com.byagowi.persiancalendar.utils.readWallpaperPreferences
import com.byagowi.persiancalendar.utils.readWeekPreferences
import com.byagowi.persiancalendar.utils.readWidgetPreferences
import com.byagowi.persiancalendar.utils.supportsDynamicIcon
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PreferenceLoadingTest {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val context = object : ContextWrapper(app) {
        override fun getSharedPreferences(name: String, mode: Int) =
            app.getSharedPreferences("preferenceLoadingTest", mode)
    }

    @Before
    fun prepare() {
        context.preferences.edit {
            clear()
            putString(PREF_APP_LANGUAGE, app.calendarText.language.code)
        }
    }

    @After
    fun restore() = app.appSettings.reloadPreferences(app)

    @Test
    fun screensaverSoundIsOptIn() {
        assertEquals(false, context.preferences.dreamNoise)
        context.preferences.edit { putBoolean(PREF_DREAM_NOISE, true) }
        assertEquals(true, context.preferences.dreamNoise)
    }

    @Test
    fun automaticWallpaperFollowsNightModeWithoutLosingTheManualChoice() {
        val preferences = context.preferences
        assertEquals(true, preferences.readWallpaperPreferences().useDarkColors(false))
        preferences.edit {
            putBoolean(PREF_WALLPAPER_AUTOMATIC, true)
            putBoolean(PREF_WALLPAPER_DARK, false)
            putBoolean(PREF_WALLPAPER_ALTERNATIVE, true)
        }
        val automatic = preferences.readWallpaperPreferences()
        assertEquals(true, automatic.useDarkColors(true))
        assertEquals(false, automatic.useDarkColors(false))
        assertEquals(true, automatic.alternative)
        preferences.edit { putBoolean(PREF_WALLPAPER_AUTOMATIC, false) }
        assertEquals(false, preferences.readWallpaperPreferences().useDarkColors(true))
    }

    @Test
    fun swipeChoicesPreserveNoneAndFallBackIndependently() {
        val preferences = context.preferences
        assertEquals(SwipeUpAction.WeekView, preferences.readSwipePreferences().up)
        preferences.edit {
            putString(PREF_SWIPE_UP_ACTION, SwipeUpAction.None.name)
            putString(PREF_SWIPE_DOWN_ACTION, "unknown")
        }
        val actions = preferences.readSwipePreferences()
        assertEquals(SwipeUpAction.None, actions.up)
        assertEquals(SwipeDownAction.YearView, actions.down)
    }

    @Test
    fun weekPreferencesDistinguishMissingAndEmptyWeekendsAndIgnoreInvalidDays() {
        val preferences = context.preferences
        assertEquals(Language.EN_US.defaultWeekEnds, preferences.readWeekPreferences(Language.EN_US).weekends)
        preferences.edit {
            putString(PREF_WEEK_START, "7")
            putStringSet(PREF_WEEK_ENDS, setOf("-1", "bad", WeekDay.FRIDAY.ordinal.toString()))
            putBoolean(PREF_SHOW_WEEK_OF_YEAR_NUMBER, true)
        }
        val week = preferences.readWeekPreferences(Language.FA)
        assertEquals(WeekDay.SATURDAY, week.start)
        assertEquals(setOf(WeekDay.FRIDAY), week.weekends)
        assertEquals(true, week.showWeekNumbers)
        preferences.edit { putStringSet(PREF_WEEK_ENDS, emptySet()) }
        assertEquals(emptySet<WeekDay>(), preferences.readWeekPreferences(Language.FA).weekends)
    }

    @Test
    fun missingCityFallsBackToCustomLocationAndClearsEmptyCoordinates() {
        val preferences = context.preferences
        preferences.edit {
            putString(PREF_SELECTED_LOCATION, "missing-city")
            putString(PREF_GEOCODED_CITYNAME, "Home")
            putString(PREF_LONGITUDE, "51.4")
        }
        val location = preferences.readLocation(Language.EN_US)
        assertEquals("Home", location.cityName)
        assertEquals(51.4, location.coordinates?.longitude)
        preferences.edit { putString(PREF_LONGITUDE, "0") }
        assertEquals(null, preferences.readLocation(Language.EN_US).coordinates)
    }

    @Test
    fun moonIndicatorHonorsLegacyDefaultAndRequiresExtras() {
        val preferences = context.preferences
        preferences.edit { putBoolean(PREF_ASTRONOMICAL_FEATURES, true) }
        assertEquals(true, preferences.readAstronomyPreferences().showMoonInScorpio)
        preferences.edit { putBoolean(PREF_SHOW_MOON_IN_SCORPIO, false) }
        assertEquals(false, preferences.readAstronomyPreferences().showMoonInScorpio)
        preferences.edit {
            putBoolean(PREF_ASTRONOMICAL_FEATURES, false)
            putBoolean(PREF_SHOW_MOON_IN_SCORPIO, true)
        }
        assertEquals(false, preferences.readAstronomyPreferences().showMoonInScorpio)
    }

    @Test
    fun calendarOrderIsDistinctAndSecondaryVisibilityPreservesPriority() {
        val preferences = context.preferences
        preferences.edit {
            putString(PREF_MAIN_CALENDAR_KEY, Calendar.GREGORIAN.name)
            putString(PREF_OTHER_CALENDARS_KEY, "SHAMSI,GREGORIAN,SHAMSI,ISLAMIC")
            putBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, true)
        }
        val calendars = preferences.readCalendars(Language.FA, Numeral.PERSIAN)
        assertEquals(listOf(Calendar.GREGORIAN, Calendar.SHAMSI, Calendar.ISLAMIC), calendars.enabledCalendars)
        assertEquals(Calendar.SHAMSI, calendars.secondaryCalendar)
        preferences.edit { putBoolean(PREF_SECONDARY_CALENDAR_IN_TABLE, false) }
        val hidden = preferences.readCalendars(Language.FA, Numeral.PERSIAN)
        assertEquals(calendars.enabledCalendars, hidden.enabledCalendars)
        assertEquals(null, hidden.secondaryCalendar)
        assertEquals(Numeral.PERSIAN, hidden.mainCalendarNumeral)
    }

    @Test
    fun widgetsKeepEmptySelectionsAndRecoverFromInvalidColors() {
        context.preferences.edit {
            putBoolean(PREF_WIDGETS_PREFER_SYSTEM_COLORS, false)
            putStringSet(PREF_WHAT_TO_SHOW_WIDGETS, emptySet())
            putString(PREF_SELECTED_WIDGET_TEXT_COLOR, "not a color")
        }
        val widgets = context.preferences.readWidgetPreferences(Theme.LIGHT)
        assertEquals(emptySet<String>(), widgets.contents)
        assertEquals(DEFAULT_SELECTED_WIDGET_TEXT_COLOR, widgets.textColor)
        assertEquals(false, widgets.dynamicColors)
    }

    @Test
    fun invalidThemesAndRecursiveSystemChoicesFallBackIndependently() {
        context.preferences.edit {
            putString(PREF_THEME, "missing")
            putString(PREF_SYSTEM_DARK_THEME, Theme.SYSTEM_DEFAULT.key)
            putString(PREF_SYSTEM_LIGHT_THEME, Theme.BLACK.key)
        }
        val appearance = context.preferences.readAppearance()
        assertEquals(Theme.SYSTEM_DEFAULT, appearance.theme)
        assertEquals(Theme.DARK, appearance.systemDarkTheme)
        assertEquals(Theme.BLACK, appearance.systemLightTheme)
    }

    @Test
    fun unknownPrayerMethodsUseTheLanguageDefaults() {
        val preferences = context.preferences
        val defaults = preferences.readPrayerSettings(Language.EN_US, null)
        preferences.edit {
            putString(PREF_PRAY_TIME_METHOD, "unknown")
            putString(PREF_MIDNIGHT_METHOD, "unknown")
        }
        assertEquals(defaults, preferences.readPrayerSettings(Language.EN_US, null))
    }

    @Test
    fun highLatitudeMethodUsesTheNewLocationImmediately() {
        context.preferences.edit {
            putString(PREF_HIGH_LATITUDES_METHOD, HighLatitudesMethod.AngleBased.name)
            putString(PREF_LATITUDE, "60")
        }
        context.appSettings.reloadPreferences(context)
        assertEquals(HighLatitudesMethod.AngleBased, context.appSettings.prayerSettings.highLatitudes)
        context.preferences.edit { putString(PREF_LATITUDE, "35") }
        context.appSettings.reloadPreferences(context)
        assertEquals(HighLatitudesMethod.NightMiddle, context.appSettings.prayerSettings.highLatitudes)
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O)
    fun iconEligibilityUsesTheNewCalendarImmediately() {
        assertEquals(null, context.preferences.dynamicIconEnabled(Calendar.SHAMSI, context.calendarText.language))
        context.preferences.edit { putBoolean(PREF_DYNAMIC_ICON_ENABLED, false) }
        assertEquals(false, context.preferences.dynamicIconEnabled(Calendar.SHAMSI, context.calendarText.language))
        context.preferences.edit { putBoolean(PREF_DYNAMIC_ICON_ENABLED, true) }
        for (calendar in listOf(Calendar.NEPALI, Calendar.SHAMSI)) {
            context.preferences.edit { putString(PREF_MAIN_CALENDAR_KEY, calendar.name) }
            context.appSettings.reloadPreferences(context)
            assertEquals(
                calendar == Calendar.SHAMSI,
                context.preferences.dynamicIconEnabled(context.appSettings.calendars.mainCalendar, context.calendarText.language),
            )
        }
        assertEquals(false, supportsDynamicIcon(Calendar.GREGORIAN, Language.EN_US))
    }
}

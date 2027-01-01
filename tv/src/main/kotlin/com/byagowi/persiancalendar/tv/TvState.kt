package com.byagowi.persiancalendar.tv

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.icu.text.DateFormatSymbols
import android.icu.util.ULocale
import android.provider.CalendarContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.WeekDay
import com.byagowi.persiancalendar.generated.citiesStore
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.Coordinates
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

internal val Context.tvPrefs get() = getSharedPreferences("tv", Context.MODE_PRIVATE)

internal val Context.tvNumeral
    get() = if (resources.configuration.locales[0].language == "fa") Numeral.PERSIAN else Numeral.ARABIC

internal fun localizedContext(context: Context): Context {
    val language =
        context.tvPrefs.getString("language", null) ?: context.resources.configuration.locales[0]
            .language
    val locale = if (language == "fa") Locale.forLanguageTag("fa-IR") else Locale.ENGLISH
    return context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) })
}

private inline fun <reified E : Enum<E>> SharedPreferences.choice(key: String, default: E): E {
    val name = getString(key, null)
    return enumValues<E>().find { it.name == name } ?: default
}

internal fun validCoordinates(lat: Double?, lon: Double?): Coordinates? =
    if (lat != null && lat in -90.0..90.0 && lon != null && lon in -180.0..180.0) Coordinates(lat, lon, 0.0) else null

internal fun dayInZone(now: Long, zone: TimeZone): Jdn =
    Jdn.fromUtcMillis(now + zone.getOffset(now))

internal val supportedDates = CivilDate(1, 1, 1).toJdn()..CivilDate(3999, 12, 31).toJdn()

internal fun SharedPreferences.location(cityKey: String? = getString("city", null)) =
    cityKey?.let { citiesStore[it]?.coordinates } ?: validCoordinates(
        getString("lat", null)?.toDoubleOrNull(), getString("lon", null)?.toDoubleOrNull(),
    )

internal class PrayerSettings(prefs: SharedPreferences) {
    val zone: TimeZone = prefs.getString("zone", null)?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
    val method = prefs.choice("method", CalculationMethod.Tehran)
    val hanafi = prefs.getBoolean("hanafi", false)
    val highLatitudes = prefs.choice("highLatitudes", HighLatitudesMethod.NightMiddle)
    val midnight = prefs.choice("midnight", method.defaultMidnight)
}

internal class TvState(context: Context, savedPath: Array<String>? = null) {
    private val app = context.applicationContext
    val prefs: SharedPreferences = context.tvPrefs
    val numeral = context.tvNumeral
    val persian = numeral == Numeral.PERSIAN
    val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC)
    var path by mutableStateOf(
        savedPath
            .orEmpty()
            .mapNotNull { name -> Destination.entries.find { it.name == name } }
            .ifEmpty { listOf(Destination.Calendar) },
    )
        private set
    val destination get() = path.last()
    val enteringLocationSettings get() = path.size > 1 && coordinates == null

    fun goTo(destination: Destination) {
        path += destination
    }

    fun select(destination: Destination) {
        path = listOf(destination)
    }

    fun returnToSource(): Boolean {
        if (path.size == 1) return false
        path = path.dropLast(1)
        return true
    }

    var dark by mutableStateOf(prefs.getBoolean("dark", true))
        private set
    var calendar by mutableStateOf(prefs.choice("calendar", Calendar.SHAMSI).takeIf { it in calendars } ?: Calendar.SHAMSI)
        private set
    var weekStart by mutableStateOf(prefs.choice("weekStart", WeekDay.SATURDAY))
        private set
    var showEvents by mutableStateOf(prefs.getBoolean("events", true))
        private set
    var showHolidays by mutableStateOf(prefs.getBoolean("holidays", true))
        private set
    val hasProvider get() = app.packageManager.resolveContentProvider(CalendarContract.AUTHORITY, 0) != null
    var deviceEvents by mutableStateOf(canReadCalendar())
        private set
    private var cityKey by mutableStateOf(prefs.getString("city", null))
    var coordinates by mutableStateOf(prefs.location(cityKey))
        private set
    val city: String get() =
        citiesStore[cityKey]?.let { if (persian) it.fa else it.en }
            ?: coordinates?.let { format("${it.latitude}, ${it.longitude}") }.orEmpty()
    var prayers by mutableStateOf(PrayerSettings(prefs))
        private set
    val zone get() = prayers.zone

    var now by mutableLongStateOf(System.currentTimeMillis())
        private set
    val today get() = dayInZone(now, zone)
    private var selection by mutableStateOf(today)
    var selected: Jdn
        get() = selection
        set(day) { selection = Jdn(day.value.coerceIn(supportedDates)) }

    fun refresh() {
        val followingToday = selected == today
        now = System.currentTimeMillis()
        if (!prefs.contains("zone") && zone != TimeZone.getDefault()) prayers = PrayerSettings(prefs)
        if (followingToday) selected = today
        deviceEvents = canReadCalendar()
    }

    private fun canReadCalendar() =
        prefs.getBoolean("deviceEvents", false) && hasProvider &&
            app.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun enableDeviceEvents(enabled: Boolean) {
        prefs.edit { putBoolean("deviceEvents", enabled) }
        deviceEvents = canReadCalendar()
    }

    fun setAppearance(isDark: Boolean) {
        dark = isDark
        prefs.edit { putBoolean("dark", dark) }
    }

    fun setCalendars(
        main: Calendar = calendar,
        start: WeekDay = weekStart,
        holidays: Boolean = showHolidays,
        events: Boolean = showEvents,
    ) {
        calendar = main
        weekStart = start
        showHolidays = holidays
        showEvents = events
        prefs.edit {
            putString("calendar", calendar.name)
            putString("weekStart", weekStart.name)
            putBoolean("events", showEvents)
            putBoolean("holidays", showHolidays)
        }
    }

    var locating by mutableStateOf(false)

    fun setLocation(point: Coordinates?, key: String?, timeZone: TimeZone? = zone.takeIf { prefs.contains("zone") }) {
        locating = false
        val followingToday = selected == today
        coordinates = point
        cityKey = key
        prefs.edit {
            putString("lat", point?.latitude?.toString())
            putString("lon", point?.longitude?.toString())
            putString("zone", timeZone?.id)
            putString("city", key)
        }
        prayers = PrayerSettings(prefs)
        if (followingToday) selected = today
        schedulePrayerAlerts(app)
    }

    fun setPrayers(
        calculation: CalculationMethod = prayers.method,
        schoolHanafi: Boolean = prayers.hanafi,
        high: HighLatitudesMethod = prayers.highLatitudes,
        night: MidnightMethod = if (prayers.method == calculation) prayers.midnight else calculation.defaultMidnight,
    ) {
        prefs.edit {
            putString("method", calculation.name)
            putBoolean("hanafi", schoolHanafi)
            putString("highLatitudes", high.name)
            putString("midnight", night.name)
        }
        prayers = PrayerSettings(prefs)
        schedulePrayerAlerts(app)
    }

    private val locale = if (persian) "fa_IR" else "en"
    private val weekdays = DateFormatSymbols.getInstance(ULocale(locale))
    private val months by lazy {
        listOf("persian", "gregorian", "islamic").map {
            DateFormatSymbols.getInstance(ULocale("$locale@calendar=$it")).months
        }
    }

    fun format(value: Any) = numeral.format(value.toString())

    fun monthName(calendar: Calendar, month: Int) = months[calendars.indexOf(calendar)][month - 1]

    fun date(day: Jdn, calendar: Calendar = this.calendar): String {
        val date = day on calendar
        return "${format(date.dayOfMonth)} ${monthName(calendar, date.month)} ${format(date.year)}"
    }

    fun weekday(day: Jdn, short: Boolean = false): String {
        val names = if (short) weekdays.shortWeekdays else weekdays.weekdays
        return names[(day.weekDay.ordinal + 6) % 7 + 1]
    }

    fun time(millis: Long) = prayers.time(millis, numeral)

    fun millis(day: Jdn) = prayers.millis(day)
}

internal fun PrayerSettings.time(millis: Long, numeral: Numeral): String {
    val minutes = Math.floorMod(millis + zone.getOffset(millis), Jdn.dayMillis) / 60_000
    return numeral.format("${minutes / 60}:" + (minutes % 60).toString().padStart(2, '0'))
}

internal fun PrayerSettings.millis(day: Jdn): Long {
    val civil = day.toCivilDate()
    return GregorianCalendar(zone, Locale.US)
        .apply {
            clear()
            set(civil.year, civil.month - 1, civil.dayOfMonth, 12, 0)
        }.timeInMillis
}

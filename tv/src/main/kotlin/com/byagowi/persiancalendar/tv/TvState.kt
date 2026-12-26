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

private val Context.tvPrefs get() = getSharedPreferences("tv", Context.MODE_PRIVATE)

internal fun localizedContext(context: Context): Context {
    val language = context.tvPrefs.getString("language", null) ?: context.resources.configuration.locales[0].language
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
    Jdn(Math.floorDiv(now + zone.getOffset(now), 86_400_000L) + 2_440_588L)

internal val supportedDates = CivilDate(1, 1, 1).toJdn()..CivilDate(3999, 12, 31).toJdn()

internal class TvState(context: Context, savedPath: Array<String>? = null) {
    private val app = context.applicationContext
    val prefs: SharedPreferences = context.tvPrefs
    val persian = context.resources.configuration.locales[0].language == "fa"
    val numeral = if (persian) Numeral.PERSIAN else Numeral.ARABIC
    val calendars = listOf(Calendar.SHAMSI, Calendar.GREGORIAN, Calendar.ISLAMIC)
    var path by mutableStateOf(
        savedPath.orEmpty().mapNotNull { name -> Destination.entries.find { it.name == name } }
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
    var coordinates by mutableStateOf(
        citiesStore[cityKey]?.coordinates ?: validCoordinates(
            prefs.getString("lat", null)?.toDoubleOrNull(), prefs.getString("lon", null)?.toDoubleOrNull(),
        ),
    )
        private set
    val city: String get() = citiesStore[cityKey]?.let { if (persian) it.fa else it.en }
        ?: coordinates?.let { format("${it.latitude}, ${it.longitude}") }.orEmpty()
    var zone: TimeZone by mutableStateOf(prefs.getString("zone", null)?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault())
        private set
    var method by mutableStateOf(prefs.choice("method", CalculationMethod.Tehran))
        private set
    var hanafi by mutableStateOf(prefs.getBoolean("hanafi", false))
        private set
    var highLatitudes by mutableStateOf(prefs.choice("highLatitudes", HighLatitudesMethod.NightMiddle))
        private set
    var midnight by mutableStateOf(prefs.choice("midnight", method.defaultMidnight))
        private set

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
        if (!prefs.contains("zone")) zone = TimeZone.getDefault()
        if (followingToday) selected = today
        deviceEvents = canReadCalendar()
    }

    private fun canReadCalendar() = prefs.getBoolean("deviceEvents", false) && hasProvider &&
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
        zone = timeZone ?: TimeZone.getDefault()
        if (followingToday) selected = today
        prefs.edit {
            putString("lat", point?.latitude?.toString())
            putString("lon", point?.longitude?.toString())
            putString("zone", timeZone?.id)
            putString("city", key)
        }
        schedulePrayerAlerts(app)
    }

    fun setPrayers(
        calculation: CalculationMethod = method,
        schoolHanafi: Boolean = hanafi,
        high: HighLatitudesMethod = highLatitudes,
        night: MidnightMethod = if (method == calculation) midnight else calculation.defaultMidnight,
    ) {
        method = calculation
        hanafi = schoolHanafi
        highLatitudes = high
        midnight = night
        prefs.edit {
            putString("method", method.name)
            putBoolean("hanafi", hanafi)
            putString("highLatitudes", highLatitudes.name)
            putString("midnight", midnight.name)
        }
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

    fun time(millis: Long): String {
        val minutes = Math.floorMod(millis + zone.getOffset(millis), 86_400_000L) / 60_000
        return format("${minutes / 60}:" + (minutes % 60).toString().padStart(2, '0'))
    }

    fun millis(day: Jdn, hour: Int = 12): Long {
        val civil = day.toCivilDate()
        return GregorianCalendar(zone, Locale.US).apply {
            clear()
            set(civil.year, civil.month - 1, civil.dayOfMonth, hour, 0)
        }.timeInMillis
    }
}

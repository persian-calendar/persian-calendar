package com.byagowi.persiancalendar.entities

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.byagowi.persiancalendar.calendarApp
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.readHijriOffset
import io.github.persiancalendar.calendar.IslamicDate

internal class EventCache {
    private data class Settings(
        val language: Language,
        val numeral: Numeral,
        val enabledTypes: Set<String>,
        val islamicCalendarEnabled: Boolean,
        val islamicOffset: Int,
        val locales: String,
    )

    private var loaded: Settings? = null
    var repository by mutableStateOf(EventsRepository.empty())
        private set

    @Synchronized
    fun refresh(context: Context, language: Language, numeral: Numeral, calendars: List<Calendar>) {
        val preferences = context.preferences
        val settings = Settings(
            language,
            numeral,
            EventsRepository.getEnabledTypes(preferences, language),
            Calendar.ISLAMIC in calendars,
            preferences.readHijriOffset(Jdn.today(context.calendarTimeZone)),
            context.resources.configuration.locales.toLanguageTags(),
        )
        if (settings == loaded) return
        IslamicDate.islamicOffset = settings.islamicOffset
        repository = EventsRepository(
            settings.enabledTypes, language, context.resources, numeral, settings.islamicCalendarEnabled,
        )
        loaded = settings
    }
}

internal val Context.eventsRepository get() = calendarApp.eventCache.repository

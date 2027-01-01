package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_EASTERN_GREGORIAN_ARABIC_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH
import com.byagowi.persiancalendar.PREF_ISO8601_DATE_FORMAT
import com.byagowi.persiancalendar.PREF_LOCAL_NUMERAL
import com.byagowi.persiancalendar.PREF_THEME
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.global.alternativePersianMonthsInAzeri
import com.byagowi.persiancalendar.global.easternGregorianArabicMonths
import com.byagowi.persiancalendar.global.englishGregorianPersianMonths
import com.byagowi.persiancalendar.global.englishWeekDaysInIranEnglish
import com.byagowi.persiancalendar.global.iso8601DateFormat
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.ui.settings.InterfacePreferences
import com.byagowi.persiancalendar.ui.settings.SettingsSwitch
import com.byagowi.persiancalendar.ui.theme.Theme
import com.byagowi.persiancalendar.ui.theme.appSwitchColors
import com.byagowi.persiancalendar.ui.utils.performLongPress
import com.byagowi.persiancalendar.utils.localNumeralPreference
import com.byagowi.persiancalendar.utils.preferences
import org.jetbrains.compose.resources.stringResource

@Composable
fun InterfaceSettings(
    modifier: Modifier = Modifier,
    destination: String? = null,
) {
    val preferences = LocalContext.current.preferences
    val feedback = LocalHapticFeedback.current
    val themeKey = preferences.getString(PREF_THEME, null)
    val theme = Theme.entries.firstOrNull { it.key == themeKey } ?: Theme.SYSTEM_DEFAULT

    fun change(key: String, value: Boolean) {
        feedback.performLongPress()
        preferences.edit { putBoolean(key, value) }
    }
    InterfacePreferences(
        themeName = stringResource(theme.title),
        languageName = language.nativeName,
        persian = language.isPersian,
        englishMonths = englishGregorianPersianMonths,
        nativeDigits = preferencesUpdateToken.let { preferences.localNumeralPreference },
        themeDialog = { ThemeDialog(onDismissRequest = it) },
        languageDialog = { LanguageDialog(onDismissRequest = it) },
        changeMonths = { change(PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS, it) },
        changeDigits = { change(PREF_LOCAL_NUMERAL, it) },
        modifier = modifier,
        showDigits = language.canHaveLocalNumeral,
        openTheme = destination == PREF_THEME,
        themeModifier =
            Modifier
                .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                .clearAndSetSemantics {},
        colors = appSwitchColors(),
    ) {
        AnimatedVisibility(language.isArabic) {
            SettingsSwitch(
                key = PREF_EASTERN_GREGORIAN_ARABIC_MONTHS,
                value = easternGregorianArabicMonths,
                title = "السنة الميلادية بالاسماء الشرقية",
                summary = "كانون الثاني، شباط، آذار، …",
            )
        }
        AnimatedVisibility(language == Language.AZB) {
            SettingsSwitch(
                key = PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS,
                value = alternativePersianMonthsInAzeri,
                title = "آذربایجان دیلینده ایل آیلار",
                summary = "آغلارگۆلر، گۆلن، قیزاران، …",
            )
        }
        AnimatedVisibility(language == Language.EN_IR) {
            SettingsSwitch(
                key = PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH,
                value = englishWeekDaysInIranEnglish,
                title = "English weekday names",
                summary = "Sunday, Monday, Tuesday, …",
            )
        }
        AnimatedVisibility(language == Language.EN_US) {
            SettingsSwitch(
                key = PREF_ISO8601_DATE_FORMAT,
                value = iso8601DateFormat,
                title = "ISO 8601 date format",
                summary = "Use a date format like 2026-01-01",
            )
        }
    }
}

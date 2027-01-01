package com.byagowi.persiancalendar.ui

import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.annotation.CallSuper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import com.byagowi.persiancalendar.EXPANDED_TIME_STATE_KEY
import com.byagowi.persiancalendar.LAST_CHOSEN_TAB_KEY
import com.byagowi.persiancalendar.LAST_PLAYED_ATHAN_JDN
import com.byagowi.persiancalendar.LAST_PLAYED_ATHAN_KEY
import com.byagowi.persiancalendar.PREF_APP_LANGUAGE
import com.byagowi.persiancalendar.PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_CALCULATOR_INPUT
import com.byagowi.persiancalendar.PREF_EASTERN_GREGORIAN_ARABIC_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS
import com.byagowi.persiancalendar.PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET
import com.byagowi.persiancalendar.PREF_HIJRI_OFFSET_SET_DATE
import com.byagowi.persiancalendar.PREF_HOLIDAY_TYPES
import com.byagowi.persiancalendar.PREF_LAST_APP_VISIT_VERSION
import com.byagowi.persiancalendar.PREF_MIDNIGHT_METHOD
import com.byagowi.persiancalendar.PREF_PRAY_TIME_METHOD
import com.byagowi.persiancalendar.PREF_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.global.configureCalendarsAndLoadEvents
import com.byagowi.persiancalendar.global.loadLanguageResources
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.utils.applyAppLanguage
import com.byagowi.persiancalendar.utils.applyLanguageToConfiguration
import com.byagowi.persiancalendar.utils.calendarText
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.putJdn
import com.byagowi.persiancalendar.utils.update
import com.byagowi.persiancalendar.utils.updateAfterWidgetScaleChange

abstract class BaseActivity : ComponentActivity(),
    SharedPreferences.OnSharedPreferenceChangeListener {
    internal var touchExploration by mutableStateOf(false)
        private set
    internal var highTextContrast by mutableStateOf(false)
        private set

    private fun refreshAccessibility() {
        touchExploration = touchExplorationEnabled
        highTextContrast = highTextContrastEnabled
    }

    @CallSuper
    override fun onCreate(savedInstanceState: Bundle?) {
        applyAppLanguage(this)
        super.onCreate(savedInstanceState)
        refreshAccessibility()
        preferences.registerOnSharedPreferenceChangeListener(this)
    }

    final override fun onDestroy() {
        super.onDestroy()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    final override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(applyLanguageToConfiguration(newConfig, calendarText.language))
        applyAppLanguage(this)
    }

    final override fun onSharedPreferenceChanged(preferences: SharedPreferences?, key: String?) {
        if (this !is MainActivity && !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        ++preferencesUpdateToken_.intValue
        if (key?.startsWith(PREF_WIDGET_TEXT_SCALE) == true) {
            updateAfterWidgetScaleChange(this)
            return
        }
        when (key) {
            LAST_CHOSEN_TAB_KEY -> {
                return // don't run the expensive update and etc on tab changes
            }
            PREF_CALCULATOR_INPUT -> {
                return // nothing needs to be updated
            }
            PREF_LAST_APP_VISIT_VERSION -> {
                return // nothing needs to be updated
            }
            EXPANDED_TIME_STATE_KEY -> {
                return // nothing needs to be updated
            }
            LAST_PLAYED_ATHAN_JDN, LAST_PLAYED_ATHAN_KEY -> {
                return // nothing needs to be updated
            }
            PREF_PRAY_TIME_METHOD -> {
                this.preferences.edit { remove(PREF_MIDNIGHT_METHOD) }
            }
            PREF_HIJRI_OFFSET -> {
                this.preferences.edit {
                    putJdn(PREF_HIJRI_OFFSET_SET_DATE, Jdn.today(calendarTimeZone))
                }
            }
        }

        updateStoredPreference(this)
        if (key == PREF_APP_LANGUAGE) applyAppLanguage(this)
        configureCalendarsAndLoadEvents(this)

        if (when (key) {
                PREF_APP_LANGUAGE -> true
                PREF_EASTERN_GREGORIAN_ARABIC_MONTHS -> true
                PREF_ENGLISH_GREGORIAN_PERSIAN_MONTHS -> true
                PREF_AZERI_ALTERNATIVE_PERSIAN_MONTHS -> true
                PREF_ENGLISH_WEEKDAYS_IN_IRAN_ENGLISH -> true
                PREF_HOLIDAY_TYPES -> true
                else -> false
            }
        )
            loadLanguageResources(this)

        update(this, true)
    }

    @CallSuper
    override fun onResume() {
        super.onResume()
        refreshAccessibility()
        applyAppLanguage(this)
        val accessibilityService = getSystemService<AccessibilityManager>()
        accessibilityService?.addTouchExplorationStateChangeListener(
            touchExplorationStateChangeListener,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && accessibilityService != null) {
            // Some runtimes report API 36 but lack the high contrast listener methods.
            runCatching {
                val listener =
                    AccessibilityManager.HighContrastTextStateChangeListener {
                        refreshAccessibility()
                    }
                accessibilityService.addHighContrastTextStateChangeListener(mainExecutor, listener)
                removeHighContrastListener = {
                    accessibilityService.removeHighContrastTextStateChangeListener(listener)
                }
            }.onFailure(logException).getOrElse {
                refreshAccessibility()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        val accessibilityService = getSystemService<AccessibilityManager>()
        accessibilityService?.removeTouchExplorationStateChangeListener(
            touchExplorationStateChangeListener,
        )
        val removeListener = removeHighContrastListener
        removeHighContrastListener = null
        runCatching { removeListener?.invoke() }.onFailure(logException)
    }

    private val touchExplorationStateChangeListener =
        AccessibilityManager.TouchExplorationStateChangeListener {
            refreshAccessibility()
            update(this, true)
        }
    private var removeHighContrastListener: (() -> Unit)? = null
}

private val preferencesUpdateToken_ = mutableIntStateOf(0)
val preferencesUpdateToken by preferencesUpdateToken_

@Composable
internal fun booleanPreference(key: String, default: Boolean): Boolean {
    val context = LocalContext.current
    return remember(context, preferencesUpdateToken, key, default) {
        context.preferences.getBoolean(key, default)
    }
}

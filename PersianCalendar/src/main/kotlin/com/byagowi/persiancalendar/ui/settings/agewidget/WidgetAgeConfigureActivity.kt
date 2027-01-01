package com.byagowi.persiancalendar.ui.settings.agewidget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.byagowi.persiancalendar.PREF_SELECTED_DATE_AGE_WIDGET
import com.byagowi.persiancalendar.PREF_SELECTED_DATE_AGE_WIDGET_START
import com.byagowi.persiancalendar.PREF_SELECTED_WIDGET_BACKGROUND_COLOR
import com.byagowi.persiancalendar.PREF_SELECTED_WIDGET_TEXT_COLOR
import com.byagowi.persiancalendar.PREF_TITLE_AGE_WIDGET
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.calendarTimeZone
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.today
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.age_widget_title
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.select_widgets_background_color
import com.byagowi.persiancalendar.shared.generated.resources.select_widgets_text_color
import com.byagowi.persiancalendar.shared.generated.resources.starting_date
import com.byagowi.persiancalendar.shared.generated.resources.widget_background_color
import com.byagowi.persiancalendar.shared.generated.resources.widget_text_color
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.settings.SettingsClickable
import com.byagowi.persiancalendar.ui.settings.SettingsColor
import com.byagowi.persiancalendar.ui.settings.widgetnotification.BaseWidgetConfigurationActivity
import com.byagowi.persiancalendar.ui.settings.widgetnotification.WidgetDynamicColorsGlobalSettings
import com.byagowi.persiancalendar.utils.createAgeRemoteViews
import com.byagowi.persiancalendar.utils.getJdnOrNull
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.putJdn
import org.jetbrains.compose.resources.stringResource

class WidgetAgeConfigureActivity : BaseWidgetConfigurationActivity() {
    private var draftTitle by mutableStateOf("")
    override val previewKey get() = draftTitle

    override fun onAcceptClick() {
        preferences.edit { putString(PREF_TITLE_AGE_WIDGET + appWidgetId, draftTitle) }
        super.onAcceptClick()
    }

    override fun onAfterCreate() {
        // Set the result to "CANCELED".  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val preferences = preferences
        val titleKey = PREF_TITLE_AGE_WIDGET + appWidgetId
        draftTitle = savedStateRegistry.consumeRestoredStateForKey(titleKey)?.getString(titleKey)
            ?: preferences.getString(titleKey, null).orEmpty()
        savedStateRegistry.registerSavedStateProvider(titleKey) {
            Bundle().apply { putString(titleKey, draftTitle) }
        }

        // Put today's jdn if it wasn't set by the dialog, maybe a day counter is meant
        if (preferences.getJdnOrNull(PREF_SELECTED_DATE_AGE_WIDGET + appWidgetId) == null) {
            preferences.edit {
                putJdn(PREF_SELECTED_DATE_AGE_WIDGET + appWidgetId, Jdn.today(calendarTimeZone))
            }
        }
    }

    override fun preview(size: DpSize): RemoteViews =
        createAgeRemoteViews(this, size, appWidgetId, Jdn.today(calendarTimeZone), preferences, draftTitle)

    @Composable
    override fun ColumnScope.Settings() {
        @Suppress("UseBackHandlerInsteadOfPredictiveBackHandler")
        BackHandler(onBack = ::finish)
        val context = LocalContext.current
        OutlinedTextField(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 16.dp),
            value = draftTitle,
            onValueChange = { draftTitle = it },
            label = { Text(stringResource(Res.string.age_widget_title)) },
        )

        val primaryKey = PREF_SELECTED_DATE_AGE_WIDGET + appWidgetId
        // Ideally this should be updated with time but doesn't worth to for now
        val today = remember { Jdn.today(calendarTimeZone) }
        var primaryJdn by remember {
            mutableStateOf(context.preferences.getJdnOrNull(primaryKey) ?: today)
        }
        SettingsClickable(stringResource(Res.string.select_date)) { onDismissRequest ->
            DatePickerDialog(
                initialJdn = primaryJdn,
                onDismissRequest = onDismissRequest,
                today = today,
            ) {
                primaryJdn = it
                context.preferences.edit { putJdn(primaryKey, it) }
            }
        }

        AnimatedVisibility(primaryJdn > today) {
            val secondaryKey = PREF_SELECTED_DATE_AGE_WIDGET_START + appWidgetId
            var jdn by remember {
                mutableStateOf(context.preferences.getJdnOrNull(secondaryKey) ?: today)
            }
            SettingsClickable(stringResource(Res.string.starting_date)) { onDismissRequest ->
                DatePickerDialog(
                    initialJdn = jdn,
                    onDismissRequest = onDismissRequest,
                    today = today,
                ) {
                    jdn = it
                    context.preferences.edit { putJdn(secondaryKey, it) }
                }
            }
        }

        TextScaleSettings()

        WidgetDynamicColorsGlobalSettings(appSettings.widgets.dynamicColors)
        AnimatedVisibility(!appSettings.widgets.dynamicColors) {
            SettingsColor(
                title = stringResource(Res.string.widget_text_color),
                summary = stringResource(Res.string.select_widgets_text_color),
                isBackgroundPick = false,
                key = PREF_SELECTED_WIDGET_TEXT_COLOR + appWidgetId,
            )
        }
        AnimatedVisibility(!appSettings.widgets.dynamicColors) {
            SettingsColor(
                title = stringResource(Res.string.widget_background_color),
                summary = stringResource(Res.string.select_widgets_background_color),
                isBackgroundPick = true,
                key = PREF_SELECTED_WIDGET_BACKGROUND_COLOR + appWidgetId,
            )
        }
    }
}

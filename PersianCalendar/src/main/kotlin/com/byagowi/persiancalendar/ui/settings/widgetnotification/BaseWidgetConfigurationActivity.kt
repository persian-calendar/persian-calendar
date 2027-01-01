package com.byagowi.persiancalendar.ui.settings.widgetnotification

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import com.byagowi.persiancalendar.DEFAULT_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.PREF_WIDGET_TEXT_SCALE
import com.byagowi.persiancalendar.global.updateStoredPreference
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.widget_text_size
import com.byagowi.persiancalendar.ui.preferencesUpdateToken
import com.byagowi.persiancalendar.ui.settings.SettingsSlider
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.getWidgetSize
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.update
import com.byagowi.persiancalendar.utils.updateDispatcher
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

abstract class BaseWidgetConfigurationActivity : BaseConfigurationActivity(
    contentNeedsMaxHeight = true,
) {
    protected open val previewKey: Any? get() = null

    override fun onAcceptClick() {
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        updateStoredPreference(this)
        update(this, false)
        finish()
    }

    @Suppress("KotlinConstantConditions")
    protected val appWidgetId by lazy(LazyThreadSafetyMode.NONE) {
        val defaultValue = AppWidgetManager.INVALID_APPWIDGET_ID
        val intent = intent ?: return@lazy defaultValue

        run {
            // first try to get it from intent's extras, usually it is here
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, defaultValue)
            if (id != defaultValue) return@lazy id
        }

        run {
            // on age widget plain clicks, id is set as the action so next try that
            val id =
                intent.action
                    ?.takeIf { it.startsWith(AppWidgetManager.EXTRA_APPWIDGET_ID) }
                    ?.replace(AppWidgetManager.EXTRA_APPWIDGET_ID, "")
                    ?.toIntOrNull()
            if (id != null) return@lazy id
        }

        // Shouldn't happen but if everything fails, return invalid id
        defaultValue
    }

    @Composable
    final override fun Header() {
        val size =
            AppWidgetManager.getInstance(this)?.getWidgetSize(
                LocalResources.current, appWidgetId,
            ) ?: DpSize(100.dp, 100.dp)
        Box(
            if (isLandscape()) {
                Modifier
                    .padding(end = 16.dp)
                    .fillMaxHeight()
            } else {
                Modifier
                    .padding(bottom = 16.dp)
                    .fillMaxWidth()
            },
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                Modifier.size(
                    width = size.width.coerceAtMost(320.dp),
                    height = size.height.coerceAtMost(240.dp),
                ),
            ) {
                val previewSize = DpSize(maxWidth, maxHeight)
                val rendered by produceState<RemoteViews?>(
                    null, previewSize, preferencesUpdateToken, previewKey,
                ) {
                    if (previewSize.width > 0.dp && previewSize.height > 0.dp) {
                        value = withContext(updateDispatcher) { preview(previewSize) }
                    }
                }
                AndroidView(
                    factory = ::WidgetPreview,
                    update = { parent -> rendered?.let(parent::render) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Composable
    protected fun TextScaleSettings() {
        val key = PREF_WIDGET_TEXT_SCALE + appWidgetId
        val preferences = LocalContext.current.preferences
        SettingsSlider(
            title = stringResource(Res.string.widget_text_size),
            value =
                preferencesUpdateToken.let {
                    preferences.getFloat(key, DEFAULT_WIDGET_TEXT_SCALE)
                },
            valueRange = .65f..3f,
            visibleScale = 14f,
            defaultValue = 1f,
            onValueChange = { preferences.edit { putFloat(key, it) } },
        )
    }

    abstract fun preview(size: DpSize): RemoteViews
}

internal class WidgetPreview(context: Context) : FrameLayout(context) {
    private var appliedLayout: Int? = null

    fun render(views: RemoteViews) {
        val child = getChildAt(0)
        if (child != null && appliedLayout == views.layoutId) {
            views.reapply(context.applicationContext, child)
        } else {
            removeAllViews()
            addView(views.apply(context.applicationContext, this))
            appliedLayout = views.layoutId
        }
    }
}

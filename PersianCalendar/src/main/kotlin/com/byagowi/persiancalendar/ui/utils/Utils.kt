package com.byagowi.persiancalendar.ui.utils

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.annotation.RememberInComposition
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.net.toUri
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.global.enabledCalendars
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.logException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.sample
import kotlin.time.Duration.Companion.milliseconds

inline val Resources.isRtl get() = configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL || language.isLessKnownRtl
inline val Resources.isLandscape get() = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
inline val Resources.dp: Float get() = displayMetrics.density

fun Context.bringMarketPage(packageName: String = this.packageName) {
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri()))
    }.onFailure(logException).onFailure {
        runCatching {
            val uri = "https://play.google.com/store/apps/details?id=$packageName".toUri()
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onFailure(logException)
    }
}

fun getFileName(context: Context, uri: Uri): String? {
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) context.contentResolver.query(
        uri, null, null, null, null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index != -1) return cursor.getString(index)
        }
    }

    return uri.path?.let {
        val cut = it.lastIndexOf('/')
        if (cut != -1) it.substring(cut + 1) else it
    }
}

/**
 * Similar to [androidx.compose.foundation.isSystemInDarkTheme] implementation but
 * for non-composable contexts, in composable context, use the aforementioned Compose one.
 */
@RememberInComposition
fun isSystemInDarkTheme(configuration: Configuration): Boolean =
    configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

// Android 14 has a grayscale dynamic colors mode and this is somehow a hack to check for that
// I guess there will be better ways to check for that in the future I guess but this does the trick
// Android 13, at least in Extension 5 emulator image, also provides such theme.
// https://stackoverflow.com/a/76272434
val Resources.isDynamicGrayscale: Boolean
    get() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val hsv = FloatArray(3)
        return listOf(
            android.R.color.system_accent1_500,
            android.R.color.system_accent2_500,
            android.R.color.system_accent3_500,
        ).all { Color.colorToHSV(getColor(it, null), hsv); hsv[1] < .25 }
    }

@Suppress("DirectHapticFeedbackUsage")
fun View.safePerformHapticFeedback(feedbackConstant: Int) {
    debugLog("safePerformHapticFeedback called")
    runCatching {
        performHapticFeedback(feedbackConstant)
    }.onFailure(logException).getOrNull().debugAssertNotNull
}

fun View.performHapticFeedbackVirtualKey() {
    debugLog("Preformed a haptic feedback virtual key")
    safePerformHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
}

@Suppress("DirectHapticFeedbackUsage")
fun HapticFeedback.performLongPress() {
    debugLog("Preformed a haptic feedback long press")
    runCatching {
        performHapticFeedback(HapticFeedbackType.LongPress)
    }.onFailure(logException).getOrNull().debugAssertNotNull
}

@OptIn(FlowPreview::class)
@Composable
fun <T> ChangesHapticFeedback(sampleMillis: Long? = null, block: () -> T) {
    val hapticFeedback = LocalHapticFeedback.current
    LaunchedEffect(key1 = Unit) {
        snapshotFlow(block).drop(1)
            .let { if (sampleMillis == null) it else it.sample(sampleMillis.milliseconds) }
            .collect { hapticFeedback.performLongPress() }
    }
}

// If the user has disabled all the other available calendars, this tries to return the default
// where it makes more sense
val enabledCalendarsWithDefault: List<Calendar>
    get() = enabledCalendars.takeIf { it.size > 1 } ?: language.defaultCalendars

@Composable
@ReadOnlyComposable
fun isLandscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/**
 * Resolves a drawable resource, asserting in debug builds when the resource is missing and
 * falling back to a transparent drawable instead of crashing in production.
 */
fun Resources.getDrawableOrFallback(
    @DrawableRes id: Int,
    theme: Resources.Theme? = null,
): Drawable {
    return getDrawable(id, theme) ?: null.debugAssertNotNull ?: ColorDrawable()
}

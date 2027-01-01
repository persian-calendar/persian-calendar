package com.byagowi.persiancalendar.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.PowerManager
import android.view.View
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.isCrossWindowBlurEnabled
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.text.layoutDirection
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.STORED_FONT_NAME
import com.byagowi.persiancalendar.STORED_IMAGE_NAME
import com.byagowi.persiancalendar.ui.LocalAppearance
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.calendar.calendarpager.MonthColors
import com.byagowi.persiancalendar.ui.calendar.times.SunViewColors
import com.byagowi.persiancalendar.ui.common.LocalDialogProperties
import com.byagowi.persiancalendar.ui.common.LocalDialogSurfaceColor
import com.byagowi.persiancalendar.ui.common.LocalNumberEditEffects
import com.byagowi.persiancalendar.ui.common.LocalScrollShadowColor
import com.byagowi.persiancalendar.ui.common.NumberEditEffects
import com.byagowi.persiancalendar.ui.highTextContrastEnabled
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.ui.utils.getResourcesColor
import com.byagowi.persiancalendar.ui.utils.isDynamicGrayscale
import com.byagowi.persiancalendar.ui.utils.isLight
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import java.io.File

@Suppress("ComposeModifierMissing")
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val language = LocalCalendarText.current.language
    MaterialExpressiveTheme(
        colorScheme = appColorScheme(),
        typography = resolveTypography(),
        shapes = appShapes(),
        motionScheme = MotionScheme.expressive(),
    ) {
        val contentColor by animateColor(MaterialTheme.colorScheme.onBackground)

        val isRtl =
            language.isLessKnownRtl || language.asSystemLocale().layoutDirection == View.LAYOUT_DIRECTION_RTL
        val context = LocalContext.current
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalDialogProperties provides { appDialogProperties(it) },
            LocalDialogSurfaceColor provides { appDialogSurfaceColor() },
            LocalScrollShadowColor provides { scrollShadowColor() },
            LocalNumberEditEffects provides { error, clear -> NumberEditEffects(error, clear) },
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalUriHandler provides
                remember {
                    object : UriHandler {
                        override fun openUri(uri: String) =
                            runCatching {
                                CustomTabsIntent.Builder().build().launchUrl(context, uri.toUri())
                            }.getOrNull().debugAssertNotNull ?: Unit
                    }
                },
        ) {
            Box(
                Modifier
                    // Don't draw behind sides insets in landscape, we don't have any plan to use it
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                    .clipToBounds()
                    // Don't move this upper to top of the chain so .clipToBounds can be applied to it
                    .background(appBackground()),
            ) {
                val customImageName = LocalAppearance.current.customImageName
                if (customImageName != null) {
                    val bitmap =
                        remember(customImageName) {
                            val file =
                                File(context.filesDir, STORED_IMAGE_NAME).takeIf { it.exists() }
                                    ?: return@remember null
                            (BitmapFactory.decodeFile(file.absolutePath)
                                ?: null.debugAssertNotNull)?.asImageBitmap()
                        }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            alpha = .5f,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .blur(6.dp),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = .3f)),
                        )
                    }
                }
                content()
            }
        }
    }
}

fun resolveCustomFontPath(context: Context): File? =
    File(context.filesDir, STORED_FONT_NAME).takeIf { it.exists() }

@Composable
fun resolveFontFile(): File? {
    val customFontName = LocalAppearance.current.customFontName
    if (customFontName == null) return null
    val context = LocalContext.current
    return remember(context, customFontName) { resolveCustomFontPath(context) }
}

@Composable
fun resolveAndroidCustomTypeface(): Typeface? {
    val appearance = LocalAppearance.current
    val fontFile = resolveFontFile()
    return remember(fontFile, appearance.customFontName, appearance.isBoldFont) {
        fontFile?.let(Typeface::createFromFile).let {
            if (appearance.isBoldFont) Typeface.create(it, Typeface.BOLD) else it
        }
    }
}

@Composable
fun resolveTypography(): Typography {
    val appearance = LocalAppearance.current
    val typography = MaterialTheme.typography
    val fontFile = resolveFontFile()
    val font = remember(fontFile, appearance.customFontName) { fontFile?.let { FontFamily(Font(it)) } }
    val bold = appearance.isBoldFont
    return remember(typography, font, bold) { styledTypography(typography, font, bold) }
}

// The app's theme after custom dark/light theme is applied
@Composable
@ReadOnlyComposable
private fun effectiveTheme(): Theme {
    val appearance = LocalAppearance.current
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val context = LocalContext.current
    if (appearance.theme != Theme.SYSTEM_DEFAULT) return appearance.theme
    return if (isSystemInDarkTheme) {
        if (isPowerSaveMode(context)) Theme.BLACK else appearance.systemDarkTheme
    } else {
        appearance.systemLightTheme
    }
}

@Composable
@ReadOnlyComposable
fun appDialogSurfaceColor(): Color {
    val isCrossWindowBlur = LocalWindowInfo.current.isCrossWindowBlurEnabled
    val effectiveTheme = effectiveTheme()
    return if (isCrossWindowBlur)
        when (effectiveTheme) {
            Theme.DARK -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = .7f)
            Theme.BLACK -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = .6f)
            Theme.MODERN -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = .65f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = .8f)
        }
    else
        MaterialTheme.colorScheme.surfaceContainerHigh
}

@Composable
@ReadOnlyComposable
fun appDialogProperties(usePlatformDefaultWidth: Boolean = true): DialogProperties {
    return if (LocalWindowInfo.current.isCrossWindowBlurEnabled)
        DialogProperties(
            blurBehindRadius = 16.dp,
            scrimAlpha = .25f,
            usePlatformDefaultWidth = usePlatformDefaultWidth,
        )
    else
        DialogProperties(usePlatformDefaultWidth = usePlatformDefaultWidth)
}

private fun isPowerSaveMode(context: Context): Boolean =
    context.getSystemService<PowerManager>()?.isPowerSaveMode == true

@Composable
@ReadOnlyComposable
private fun appColorScheme(): ColorScheme {
    val theme = effectiveTheme()
    val isDark = theme.isDark == true
    val context = LocalContext.current
    val colorScheme =
        if (theme.isDynamicColors) {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (isDark) {
            DefaultDarkColorScheme
        } else {
            DefaultLightColorScheme
        }
    val backgroundColor =
        if (theme.isDynamicColors)
            when (theme) {
                Theme.LIGHT -> getResourcesColor(android.R.color.system_accent1_600)
                Theme.DARK -> getResourcesColor(android.R.color.system_neutral1_800)
                Theme.BLACK -> getResourcesColor(android.R.color.system_neutral1_1000)
                Theme.MODERN -> colorScheme.surface
                else -> null.debugAssertNotNull ?: Color.Transparent
            }
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFF00695c)
                Theme.DARK -> Color(0xFF2F3133)
                Theme.BLACK -> Color.Black
                Theme.AQUA -> Color(0xFF1A237E)
                Theme.MODERN -> Color(0xFFFAFAFA)
                else -> null.debugAssertNotNull ?: Color.Transparent
            }
    return colorScheme.copy(
        background = backgroundColor,
        onBackground =
            if (backgroundColor.isLight)
                DefaultLightColorScheme.onBackground
            else
                DefaultDarkColorScheme.onBackground,
    )
}

@Composable
@ReadOnlyComposable
private fun appShapes(): Shapes {
    return if (BuildConfig.DEVELOPMENT && LocalAppearance.current.isCyberpunk)
        Shapes(
            extraSmall = CutCornerShape(MaterialTheme.shapes.extraSmall.topStart),
            small = CutCornerShape(MaterialTheme.shapes.small.topStart),
            medium = CutCornerShape(MaterialTheme.shapes.medium.topStart),
            large = CutCornerShape(MaterialTheme.shapes.large.topStart),
            extraLarge = CutCornerShape(MaterialTheme.shapes.extraLarge.topStart),
        )
    else
        MaterialTheme.shapes
}

@Composable
@ReadOnlyComposable
fun needsScreenSurfaceDragHandle(): Boolean =
    when (effectiveTheme()) {
        Theme.BLACK -> true
        Theme.MODERN -> !LocalAppearance.current.isGradient
        else -> false
    }

@Composable
@ReadOnlyComposable
fun isDynamicGrayscale(): Boolean =
    effectiveTheme().isDynamicColors && LocalResources.current.isDynamicGrayscale

@Composable
private fun appBackground(): Brush {
    val isGradient = LocalAppearance.current.isGradient
    val theme = effectiveTheme()
    val backgroundGradientStart by animateColor(
        if (!isGradient)
            MaterialTheme.colorScheme.background
        else if (theme.isDynamicColors)
            getResourcesColor(
                when (theme) {
                    Theme.LIGHT -> android.R.color.system_accent1_500
                    Theme.DARK -> android.R.color.system_neutral1_700
                    Theme.BLACK -> android.R.color.system_neutral1_1000
                    Theme.MODERN -> android.R.color.system_accent1_0
                    else -> null.debugAssertNotNull ?: android.R.color.transparent
                },
            )
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFF00796B)
                Theme.DARK -> Color(0xFF3E4042)
                Theme.BLACK -> Color.Black
                Theme.AQUA -> Color(0xFF00838F)
                Theme.MODERN -> Color.White
                else -> null.debugAssertNotNull ?: Color.Transparent
            },
    )
    val backgroundGradientEnd by animateColor(
        if (!isGradient)
            MaterialTheme.colorScheme.background
        else if (theme.isDynamicColors)
            getResourcesColor(
                when (theme) {
                    Theme.LIGHT -> android.R.color.system_accent1_900
                    Theme.DARK -> android.R.color.system_neutral1_900
                    Theme.BLACK -> android.R.color.system_neutral1_1000
                    Theme.MODERN -> android.R.color.system_accent1_100
                    else -> null.debugAssertNotNull ?: android.R.color.transparent
                },
            )
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFF004D40)
                Theme.DARK -> Color(0xFF191C1E)
                Theme.BLACK -> Color.Black
                Theme.AQUA -> Color(0xFF1A237E)
                Theme.MODERN -> Color(0xFFE1E3E5)
                else -> null.debugAssertNotNull ?: Color.Transparent
            },
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return Brush.linearGradient(
        0f to backgroundGradientStart,
        1f to backgroundGradientEnd,
        start = Offset(if (isRtl) Float.POSITIVE_INFINITY else 0f, 0f),
        end = Offset(if (isRtl) 0f else Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )
}

@Composable
fun appSliderColor(): SliderColors {
    val defaultColors = SliderDefaults.colors()
    return defaultColors.copy(
        thumbColor = animateColor(defaultColors.thumbColor).value,
        activeTrackColor = animateColor(defaultColors.activeTrackColor).value,
        activeTickColor = animateColor(defaultColors.activeTickColor).value,
        inactiveTrackColor = animateColor(defaultColors.inactiveTrackColor).value,
        inactiveTickColor = animateColor(defaultColors.inactiveTickColor).value,
    )
}

@Composable
@ReadOnlyComposable
fun appMonthColors(): MonthColors {
    val isRedHolidays = LocalAppearance.current.isRedHolidays
    val isHighTextContrastEnabled = highTextContrastEnabled()
    val theme = effectiveTheme()
    val colorAppointments =
        if (theme.isDynamicColors)
            getResourcesColor(
                when (theme) {
                    Theme.LIGHT -> android.R.color.system_accent1_200
                    Theme.DARK, Theme.BLACK -> android.R.color.system_accent1_200
                    Theme.MODERN -> android.R.color.system_accent1_400
                    else -> null.debugAssertNotNull ?: android.R.color.transparent
                },
            )
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFF74BBEF)
                Theme.DARK, Theme.BLACK -> Color(0xFF74BBEF)
                Theme.AQUA -> Color(0xFF74BBEF)
                Theme.MODERN -> Color(0xFF376E9F)
                else -> null.debugAssertNotNull ?: Color.Transparent
            }
    val colorHolidays =
        if (theme.isDynamicColors && !isRedHolidays)
            getResourcesColor(
                when (theme) {
                    Theme.LIGHT -> android.R.color.system_accent1_200
                    Theme.DARK, Theme.BLACK -> android.R.color.system_accent1_200
                    Theme.MODERN -> android.R.color.system_accent1_400
                    else -> null.debugAssertNotNull ?: android.R.color.transparent
                },
            )
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFFFF8A65)
                Theme.DARK, Theme.BLACK -> Color(0xFFE65100)
                Theme.AQUA -> Color(0xFFFF8A65)
                Theme.MODERN -> Color(0xFFE51C23)
                else -> null.debugAssertNotNull ?: Color.Transparent
            }
    val holidayCircleAlpha =
        if (theme.isDynamicColors && !isRedHolidays)
            when (theme) {
                Theme.LIGHT -> .125f
                Theme.DARK -> .1f
                Theme.BLACK -> .2f
                Theme.MODERN -> .1f
                else -> null.debugAssertNotNull ?: 0f
            }
        else
            when (theme) {
                Theme.LIGHT -> .10f
                Theme.DARK -> .10f
                Theme.BLACK -> .2f
                Theme.AQUA -> .15f
                Theme.MODERN -> .075f
                else -> null.debugAssertNotNull ?: 0f
            }
    val holidaysFillColor =
        colorHolidays.copy(
            alpha = if (isHighTextContrastEnabled) .2f else holidayCircleAlpha,
        )
    val todayOutlineColor =
        if (theme.isDynamicColors)
            getResourcesColor(
                when (theme) {
                    Theme.LIGHT -> android.R.color.system_accent1_400
                    Theme.DARK, Theme.BLACK -> android.R.color.system_accent1_200
                    Theme.MODERN -> android.R.color.system_accent1_600
                    else -> null.debugAssertNotNull ?: android.R.color.transparent
                },
            )
        else
            when (theme) {
                Theme.LIGHT -> Color(0xFFFF7043)
                Theme.DARK, Theme.BLACK -> Color(0xFF82B1FF)
                Theme.AQUA -> Color(0xFFFF7043)
                Theme.MODERN -> Color(0xFF42AFBF)
                else -> null.debugAssertNotNull ?: Color.Transparent
            }
    val indicatorFillColor =
        LocalContentColor.current.copy(alpha = if (theme.isDark == true) AppBlendAlpha else 1f)
    return MonthColors(
        contentColor = LocalContentColor.current,
        appointments = colorAppointments,
        holidays = colorHolidays,
        holidaysFill = holidaysFillColor,
        todayOutline = todayOutlineColor,
        indicatorFill = indicatorFillColor,
    )
}

@Composable
@ReadOnlyComposable
fun nextTimeColor(): Color {
    val theme = effectiveTheme()
    return if (theme.isDynamicColors)
        when (theme) {
            Theme.LIGHT, Theme.MODERN -> getResourcesColor(android.R.color.system_accent1_500)
            else -> MaterialTheme.colorScheme.primary
        }
    else
        MaterialTheme.colorScheme.primary
}

@Composable
fun scrollShadowColor(): Color =
    animateColor(Color(if (effectiveTheme().isDark == true) 0x38FFFFFF else 0x38000000)).value

@Composable
@ReadOnlyComposable
fun appSunViewColors(): SunViewColors {
    val theme = effectiveTheme()
    val nightColor =
        if (theme.isDynamicColors)
            when (theme) {
                Theme.DARK -> android.R.color.system_accent1_800
                Theme.BLACK -> android.R.color.system_accent1_900
                else -> android.R.color.system_accent1_700
            }
        else
            R.color.sun_view_night_color
    val dayColor =
        if (theme.isDynamicColors)
            when (theme) {
                Theme.DARK -> android.R.color.system_accent1_600
                Theme.BLACK -> android.R.color.system_accent1_800
                else -> android.R.color.system_accent1_300
            }
        else
            R.color.sun_view_day_color
    val midDayColor =
        if (theme.isDynamicColors)
            when (theme) {
                Theme.DARK -> android.R.color.system_accent1_400
                Theme.BLACK -> android.R.color.system_accent1_600
                else -> android.R.color.system_accent1_100
            }
        else
            R.color.sun_view_midday_color
    return SunViewColors(
        nightColor = getResourcesColor(nightColor),
        dayColor = getResourcesColor(dayColor),
        middayColor = getResourcesColor(midDayColor),
        sunriseTextColor = Color(0xFFFF9800),
        middayTextColor = Color(0xFFFFC107),
        sunsetTextColor = Color(0xFFF22424),
        textColorSecondary = LocalContentColor.current.copy(alpha = AppBlendAlpha),
        linesColor = MaterialTheme.colorScheme.outlineVariant,
    )
}

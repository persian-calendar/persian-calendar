package com.byagowi.persiancalendar.app

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Android 15 dynamic colors sampled on WSA-Next. Browsers cannot read the Android wallpaper palette.
// The app overrides the background and its content color for the header gradient.
internal val darkColors =
    darkColorScheme(
        primary = Color(0xffb0c6ff),
        onPrimary = Color(0xff152e60),
        primaryContainer = Color(0xff2f4578),
        onPrimaryContainer = Color(0xffd9e2ff),
        secondary = Color(0xffc0c6dc),
        onSecondary = Color(0xff2a3042),
        secondaryContainer = Color(0xff404659),
        onSecondaryContainer = Color(0xffdce2f9),
        tertiary = Color(0xffe0bbdd),
        onTertiary = Color(0xff412742),
        tertiaryContainer = Color(0xff593d59),
        onTertiaryContainer = Color(0xfffdd7fa),
        background = Color(0xff2f3036),
        onBackground = Color(0xffe1e3e5),
        surface = Color(0xff121318),
        onSurface = Color(0xffe2e2e9),
        surfaceVariant = Color(0xff44464f),
        onSurfaceVariant = Color(0xffc5c6d0),
        inverseSurface = Color(0xffe2e2e9),
        inverseOnSurface = Color(0xff2f3036),
        inversePrimary = Color(0xff475d92),
        error = Color(0xffffb4ab),
        onError = Color(0xff690005),
        errorContainer = Color(0xff93000a),
        onErrorContainer = Color(0xffffdad6),
        outline = Color(0xff8f9099),
        outlineVariant = Color(0xff44464f),
        scrim = Color(0xff000000),
        surfaceBright = Color(0xff38393f),
        surfaceDim = Color(0xff121318),
        surfaceContainer = Color(0xff1e1f25),
        surfaceContainerHigh = Color(0xff282a2f),
        surfaceContainerHighest = Color(0xff33343a),
        surfaceContainerLow = Color(0xff1a1b20),
        surfaceContainerLowest = Color(0xff0c0e13),
    )

internal val lightColors =
    lightColorScheme(
        primary = Color(0xff475d92),
        onPrimary = Color(0xffffffff),
        primaryContainer = Color(0xffd9e2ff),
        onPrimaryContainer = Color(0xff2f4578),
        secondary = Color(0xff575e71),
        onSecondary = Color(0xffffffff),
        secondaryContainer = Color(0xffdce2f9),
        onSecondaryContainer = Color(0xff404659),
        tertiary = Color(0xff725572),
        onTertiary = Color(0xffffffff),
        tertiaryContainer = Color(0xfffdd7fa),
        onTertiaryContainer = Color(0xff593d59),
        background = Color(0xff475d92),
        onBackground = Color(0xffe1e3e5),
        surface = Color(0xfffaf8ff),
        onSurface = Color(0xff1a1b20),
        surfaceVariant = Color(0xffe1e2ec),
        onSurfaceVariant = Color(0xff44464f),
        inverseSurface = Color(0xff2f3036),
        inverseOnSurface = Color(0xfff1f0f7),
        inversePrimary = Color(0xffb0c6ff),
        error = Color(0xffba1a1a),
        onError = Color(0xffffffff),
        errorContainer = Color(0xffffdad6),
        onErrorContainer = Color(0xff93000a),
        outline = Color(0xff757780),
        outlineVariant = Color(0xffc5c6d0),
        scrim = Color(0xff000000),
        surfaceBright = Color(0xfffaf8ff),
        surfaceDim = Color(0xffdad9e0),
        surfaceContainer = Color(0xffeeedf4),
        surfaceContainerHigh = Color(0xffe8e7ef),
        surfaceContainerHighest = Color(0xffe2e2e9),
        surfaceContainerLow = Color(0xfff4f3fa),
        surfaceContainerLowest = Color(0xffffffff),
    )

internal fun headerGradient(dark: Boolean) =
    Brush.linearGradient(
        colors =
            if (dark)
                listOf(Color(0xff45464c), Color(0xff1a1b20))
            else
                listOf(Color(0xff6076ac), Color(0xff001945)),
        start = Offset(Float.POSITIVE_INFINITY, 0f),
        end = Offset(0f, Float.POSITIVE_INFINITY),
    )

package com.byagowi.persiancalendar.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.switch_to_dark_theme
import com.byagowi.persiancalendar.shared.generated.resources.switch_to_light_theme
import com.byagowi.persiancalendar.ui.icons.material.filled.modeNightIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.lightModeOutlinedIcon
import com.byagowi.persiancalendar.ui.theme.animateColor
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun NavigationRailSeasonsPager(actualSeason: Int, isDynamicGrayscale: Boolean) {
    val pageSize = 200
    val pagerState = rememberPagerState(pageSize / 2 + actualSeason, pageCount = { pageSize })
    LaunchedEffect(actualSeason) { pagerState.animateScrollToPage(pageSize / 2 + actualSeason) }

    val imageFilter =
        remember(isDynamicGrayscale) {
            // Match Android 14 grayscale themes. See https://stackoverflow.com/a/75698731
            if (!isDynamicGrayscale)
                null
            else
                ColorFilter.colorMatrix(ColorMatrix().also { it.setToSaturation(0f) })
        }

    HorizontalPager(
        state = pagerState,
        modifier =
            Modifier
                .clearAndSetSemantics { hideFromAccessibility() }
                .padding(top = 10.dp, bottom = 10.dp, start = 20.dp)
                .clip(MaterialTheme.shapes.extraLarge),
        pageSpacing = 8.dp,
    ) {
        val season = Season.entries[it % 4]
        Image(
            bitmap = imageResource(season.imageRes),
            contentScale = ContentScale.FillWidth,
            contentDescription = null,
            colorFilter = imageFilter,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge),
        )
    }
}

@Composable
fun NavigationRailHeader(
    season: Season,
    isDynamicGrayscale: Boolean,
    isDark: Boolean?,
    onToggle: (Boolean) -> Unit,
) = Box {
    NavigationRailSeasonsPager(season.ordinal, isDynamicGrayscale)
    if (isDark == null) return@Box
    val action =
        stringResource(
            if (isDark) Res.string.switch_to_light_theme else Res.string.switch_to_dark_theme,
        )
    Crossfade(
        targetState = if (isDark) lightModeOutlinedIcon else modeNightIcon,
        modifier =
            Modifier
                .padding(bottom = 20.dp, end = 8.dp)
                .align(Alignment.BottomEnd)
                .semantics { contentDescription = action }
                .clickable(
                    role = Role.Button,
                    indication = ripple(bounded = false),
                    interactionSource = null,
                    onClick = { onToggle(isDark) },
                ).background(
                    animateColor(MaterialTheme.colorScheme.surface.copy(alpha = .5f)).value,
                    MaterialTheme.shapes.extraLarge,
                ).padding(8.dp),
    ) {
        val tint by animateColor(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) .9f else .6f))
        Icon(it, contentDescription = null, tint = tint)
    }
}

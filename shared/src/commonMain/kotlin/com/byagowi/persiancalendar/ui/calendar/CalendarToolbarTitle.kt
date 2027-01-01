package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.day_view
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.shared.generated.resources.year_view
import com.byagowi.persiancalendar.ui.common.AppModesDropDown
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarToolbarTitle(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    mainCalendar: Calendar? = null,
    secondaryCalendar: Calendar? = null,
    yearViewCalendar: Calendar? = null,
    enabledCalendarsWithDefault: List<Calendar> = emptyList(),
    onYearViewCalendarChange: (Calendar?) -> Unit = {},
    isYearView: Boolean = false,
    yearViewIsInYearSelection: Boolean = false,
    canToggleCalendarPager: Boolean = false,
    isTalkBackEnabled: Boolean = false,
    hasToolbarHeight: Boolean = false,
    useFullNames: Boolean = true,
    backFraction: () -> Float = { 1f },
    onHapticFeedback: () -> Unit = {},
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clickable(
                indication = null,
                interactionSource = null,
                onClickLabel =
                    stringResource(
                        when {
                            canToggleCalendarPager -> Res.string.day_view
                            isYearView && !yearViewIsInYearSelection -> Res.string.select_year
                            else -> Res.string.year_view
                        },
                    ),
                onClick = onClick,
            ).then(
                // Toolbar height might not exist if screen rotated while being in year view
                if (isYearView && hasToolbarHeight) Modifier.fillMaxSize() else Modifier,
            ),
        verticalArrangement = Arrangement.Center,
    ) {
        val density = LocalDensity.current
        if (isYearView && mainCalendar != null)
            AppModesDropDown(
                value = yearViewCalendar ?: mainCalendar,
                onValueChange = onYearViewCalendarChange,
                onHapticFeedback = onHapticFeedback,
                items =
                    enabledCalendarsWithDefault.associateWith {
                        stringResource(
                            if (useFullNames && density.fontScale == 1f) {
                                it.title
                            } else {
                                it.shortTitle
                            },
                        )
                    },
                small = subtitle.isNotEmpty(),
                modifier =
                    Modifier.graphicsLayer {
                        alpha = backFraction().coerceIn(0f, 1f)
                    },
            )
        CalendarHeading(if (isYearView) null else title, subtitle) { subtitle ->
            val fraction by animateFloatAsState(if (isYearView) 1f else 0f)
            val subtitleStyle =
                lerp(
                    start = MaterialTheme.typography.titleMedium,
                    stop = MaterialTheme.typography.titleLarge,
                    fraction = fraction,
                )
            Text(
                if (isTalkBackEnabled && isYearView)
                    "$subtitle ${
                        stringResource(Res.string.year_view)
                    }"
                else
                    subtitle,
                style = subtitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize =
                    if (isYearView)
                        null
                    else
                        TextAutoSize.StepBased(
                            minFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            maxFontSize = subtitleStyle.fontSize,
                        ),
                modifier =
                    if (isYearView)
                        Modifier
                    else
                        when (yearViewCalendar) {
                            null, mainCalendar, secondaryCalendar -> {
                                Modifier
                            }
                            else -> {
                                Modifier
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .background(LocalContentColor.current.copy(alpha = .175f))
                                    .clickable(
                                        onClickLabel =
                                            buildString {
                                                append(stringResource(Res.string.cancel))
                                                append(" ")
                                                append(stringResource(Res.string.year_view))
                                            },
                                    ) { onYearViewCalendarChange(null) }
                                    .padding(horizontal = 8.dp)
                            }
                        },
            )
        }
    }
}

package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.horoscope
import com.byagowi.persiancalendar.shared.generated.resources.march_equinox_in_city
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.persian_year_equinox
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.shared.generated.resources.year_name
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NumberEdit
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.equinox.Equinox
import io.github.persiancalendar.praytimes.Coordinates
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun HoroscopeContent(
    time: Time,
    numeral: Numeral,
    arabicScript: Boolean,
    coordinates: Coordinates?,
    dateLabel: String,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
    ) {
        Spacer(Modifier.height(SettingsHorizontalPaddingItem.dp))
        PlanetDistances(time, numeral, arabicScript)
        coordinates?.takeIf { abs(it.latitude) <= 66 /* not useful for higher latitudes */ }?.let {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Text(
                text = dateLabel,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                maxLines = 1,
                autoSize =
                    TextAutoSize.StepBased(
                        maxFontSize = LocalTextStyle.current.fontSize,
                        minFontSize = 9.sp,
                    ),
            )
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            AscendantZodiac(numeral = numeral, time = time, coordinates = it, abjad = false)
        } ?: Spacer(Modifier.height(SettingsHorizontalPaddingItem.dp))
    }
}

// See the following for more information:
// * https://github.com/user-attachments/assets/5f42c377-3f39-4000-b79c-08cbbf76fc07
// * https://github.com/user-attachments/assets/21eadf3f-c780-470d-91b0-a0e504689198
// See for example: https://w.wiki/E9uz
// See also: https://agnastrology.ir/بهینه-سازی-فروش/
data class HoroscopeLocation(
    val coordinates: Coordinates,
    val cityName: String,
    val formatDate: (Long) -> String,
    val otherDates: (Long) -> String?,
)

@Composable
fun YearHoroscopeContent(
    initialPersianYear: Int,
    location: HoroscopeLocation,
    numeral: Numeral,
    arabicScript: Boolean,
    persian: Boolean,
    showPersianYear: Boolean,
    spacedComma: String,
    isTalkBackEnabled: Boolean,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        val state = rememberPagerState(yearPages / 2) { yearPages }
        val animationProgress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            delay(700.milliseconds)
            animationProgress.animateTo(1f)
        }
        var abjad by remember { mutableStateOf(false) }
        val pendingConfirms = remember { mutableStateListOf<() -> Unit>() }
        if (remember { derivedStateOf { state.currentPageOffsetFraction != 0f } }.value) {
            pendingConfirms.forEach { it() }
        }
        val coroutineScope = rememberCoroutineScope()
        HorizontalPager(
            state = state,
            pageSpacing = 8.dp,
            modifier = Modifier.animateContentSize(),
        ) { page ->
            YearHoroscopeDialogContent(
                location, numeral, persian, showPersianYear, spacedComma, isTalkBackEnabled,
                persianYear = page - yearPages / 2 + initialPersianYear,
                validRange = initialPersianYear - yearPages / 2..<initialPersianYear + yearPages / 2,
                animationProgress = animationProgress,
                pendingConfirms = pendingConfirms,
                abjad = abjad,
                onPagerValueChange = {
                    coroutineScope.launch {
                        val targetPage = it + yearPages / 2 - initialPersianYear
                        if (abs(targetPage - state.currentPage) > 5) {
                            state.requestScrollToPage(targetPage)
                        } else {
                            state.animateScrollToPage(targetPage)
                        }
                    }
                },
            )
        }
        val action =
            when {
                pendingConfirms.isNotEmpty() -> FooterAction.Confirm
                state.currentPage != yearPages / 2 -> FooterAction.Reset
                arabicScript -> FooterAction.Abjad
                else -> FooterAction.None
            }
        Crossfade(
            targetState = action,
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .animateContentSize(),
        ) {
            when (it) {
                FooterAction.Confirm -> {
                    AppIconButton(
                        icon = doneIcon,
                        title = stringResource(Res.string.accept),
                        onClick = { pendingConfirms.forEach { it() } },
                    )
                }

                FooterAction.Abjad -> {
                    Column(Modifier.align(Alignment.CenterHorizontally)) {
                        AnimatedVisibility(animationProgress.value != 0f) {
                            FilledTonalIconToggleButton(abjad, { abjad = it }) {
                                Text("ابجد")
                            }
                        }
                    }
                }

                FooterAction.Reset -> {
                    TodayActionButton {
                        coroutineScope.launch { state.animateScrollToPage(yearPages / 2) }
                    }
                }

                FooterAction.None -> {}
            }
        }
    }
}

private enum class FooterAction { Reset, Confirm, Abjad, None }

private const val yearPages = 5000

@Composable
private fun YearHoroscopeDialogContent(
    location: HoroscopeLocation,
    numeral: Numeral,
    persian: Boolean,
    showPersianYear: Boolean,
    spacedComma: String,
    isTalkBackEnabled: Boolean,
    persianYear: Int,
    animationProgress: Animatable<Float, AnimationVector1D>,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    abjad: Boolean,
    onPagerValueChange: (Int) -> Unit,
    validRange: IntRange,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        val coroutineScope = rememberCoroutineScope()
        val clickableModifier =
            Modifier.clickable(
                indication = null,
                interactionSource = null,
            ) {
                coroutineScope.launch {
                    animationProgress.animateTo(if (animationProgress.value > .5f) 0f else 1f)
                }
            }
        val horoscopeString = stringResource(Res.string.horoscope)
        val yearNameString = stringResource(Res.string.year_name)
        val yearNameModifier =
            if (isTalkBackEnabled)
                Modifier.semantics {
                    this.contentDescription = yearNameString
                    this.isTraversalGroup = true
                }
            else
                clickableModifier
        val planetaryModifier =
            if (isTalkBackEnabled)
                Modifier.semantics {
                    this.contentDescription = horoscopeString
                    this.isTraversalGroup = true
                }
            else
                clickableModifier
        EasternHoroscopePattern(yearNameModifier) { i ->
            val date = PersianDate(persianYear + i, 1, 1)
            val chineseZodiac = ChineseZodiac.fromPersianCalendar(date)
            Text(
                chineseZodiac.resolveEmoji(persian),
                fontSize = 40.sp,
                modifier =
                    Modifier
                        .semantics { this.hideFromAccessibility() }
                        .alpha(1 - animationProgress.value * .8f),
            )
            Text(
                chineseZodiac.formatForHoroscope(persian),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(animationProgress.value * 1f),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        val gregorianYear = CivilDate(PersianDate(persianYear, 1, 1)).year
        val coordinates = location.coordinates
        val cityName = location.cityName
        val timeInMillis =
            when {
                coordinates.latitude < 0 -> Equinox.SouthwardEquinox
                else -> Equinox.NorthwardEquinox
            } of gregorianYear
        val time = Time.fromMillisecondsSince1970(timeInMillis)
        var showTextEdit by remember { mutableStateOf(false) }
        Crossfade(targetState = showTextEdit) { state ->
            Box(contentAlignment = Alignment.Center) {
                if (state)
                    NumberEdit(
                        numeral = numeral,
                        dismissNumberEdit = { showTextEdit = false },
                        pendingConfirms = pendingConfirms,
                        modifier = Modifier.fillMaxWidth(),
                        isValid = { it in validRange },
                        initialValue = persianYear,
                        onValueChange = onPagerValueChange,
                    )
                val lines =
                    listOfNotNull(
                        if (showPersianYear) {
                            val zodiac =
                                ChineseZodiac
                                    .fromPersianCalendar(
                                        PersianDate(persianYear, 1, 1),
                                    ).format(withEmoji = true, isPersian = true)
                            stringResource(
                                Res.string.persian_year_equinox,
                                numeral.format(persianYear),
                                zodiac,
                                cityName,
                            )
                        } else {
                            stringResource(
                                Res.string.march_equinox_in_city,
                                cityName,
                                numeral.format(gregorianYear),
                            )
                        },
                        location.formatDate(timeInMillis) +
                            run {
                                if (eclipticGeoMoon(time).lon in Zodiac.scorpioRange)
                                    spacedComma + stringResource(Res.string.moon_in_scorpio)
                                else
                                    ""
                            },
                        location.otherDates(timeInMillis),
                    )
                Text(
                    lines.joinToString("\n"),
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = stringResource(Res.string.select_year)) {
                                showTextEdit = true
                            }.then(if (state) Modifier.alpha(.0f) else Modifier),
                    maxLines = lines.size,
                    autoSize =
                        TextAutoSize.StepBased(
                            maxFontSize = LocalTextStyle.current.fontSize,
                            minFontSize = 9.sp,
                        ),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        AscendantZodiac(
            numeral = numeral,
            time = time,
            coordinates = coordinates,
            modifier = planetaryModifier,
            progress = animationProgress.value,
            abjad = abjad,
        )
    }
}

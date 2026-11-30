package com.byagowi.persiancalendar.ui.astronomy

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.AFGHANISTAN_TIMEZONE_ID
import com.byagowi.persiancalendar.AU_IN_KM
import com.byagowi.persiancalendar.IRAN_TIMEZONE_ID
import com.byagowi.persiancalendar.LRM
import com.byagowi.persiancalendar.NBSP
import com.byagowi.persiancalendar.RLM
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.cityName
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.kabulCoordinates
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_alula_borealis
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_ascendant
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_descendant
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_hatysa
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_ketu
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_rahu
import com.byagowi.persiancalendar.shared.generated.resources.black_moon
import com.byagowi.persiancalendar.shared.generated.resources.horoscope
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.shared.generated.resources.march_equinox_in_city
import com.byagowi.persiancalendar.shared.generated.resources.moon_in_scorpio
import com.byagowi.persiancalendar.shared.generated.resources.persian_year_equinox
import com.byagowi.persiancalendar.shared.generated.resources.select_year
import com.byagowi.persiancalendar.shared.generated.resources.year_name
import com.byagowi.persiancalendar.tehranCoordinates
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NumberEdit
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.doneIcon
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.utils.dateStringOfOtherCalendars
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.isMoonInScorpio
import com.byagowi.persiancalendar.utils.isSouthernHemisphere
import com.byagowi.persiancalendar.utils.titleStringRes
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.NodeEventKind
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.equatorialToEcliptic
import io.github.cosinekitty.astronomy.helioVector
import io.github.cosinekitty.astronomy.moonNodesAfter
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.equinox.Equinox
import io.github.persiancalendar.praytimes.Coordinates
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@VisibleForTesting
fun formatAngle(value: Double, isAbjad: Boolean = false): String {
    val rounded = (value * 60).roundToInt()
    val degrees = rounded / 60
    val minutes = rounded - degrees * 60
    if (isAbjad) return toAbjad(degrees) + " " + toAbjad(minutes)
    return numeral.format("$LRM%02d°:%02d’$LRM".format(degrees, minutes))
}

@Composable
fun HoroscopeDialog(
    modifier: Modifier = Modifier,
    timeInMillis: Long = System.currentTimeMillis(),
    onDismissRequest: () -> Unit,
) {
    val time = Time.fromMillisecondsSince1970(timeInMillis)
    AppDialog(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
    ) {
        Spacer(Modifier.height(SettingsHorizontalPaddingItem.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            var mode by rememberSaveable { mutableStateOf(AstronomyMode.EARTH) }

            @Composable
            fun format(body: Body, longitude: Double, distance: Double): String {
                return stringResource(body.titleStringRes) + ": %s %s %s%s".format(
                    formatAngle(longitude % 30), // Remaining angle
                    Zodiac.fromTropical(longitude).symbol,
                    if (language.isArabicScript) RLM else "",
                    numeral.formatLongNumber((distance * AU_IN_KM).roundToLong()) + " " + run {
                        stringResource(Res.string.kilometer)
                    },
                )
            }

            val text = @Suppress("SimplifiableCallChain") when (mode) {
                AstronomyMode.EARTH -> geocentricDistanceBodies.map { body ->
                    val (longitude, distance) = geocentricLongitudeAndDistanceOfBody(body, time)
                    format(body, longitude, distance)
                }.joinToString("\n")

                AstronomyMode.SUN -> heliocentricDistanceBodies.map { body ->
                    val (longitude, distance) = helioVector(body, time).let {
                        // See also eclipticLongitude of the astronomy library
                        equatorialToEcliptic(it).elon to it.length()
                    }
                    format(body, longitude, distance)
                }.joinToString("\n")

                else -> ""
            }
            Text(
                text,
                maxLines = text.lines().size,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = LocalTextStyle.current.fontSize,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = SettingsHorizontalPaddingItem.dp),
            )
            Column {
                listOf(AstronomyMode.EARTH, AstronomyMode.SUN).forEach {
                    NavigationRailItem(
                        modifier = Modifier.size(56.dp),
                        selected = mode == it,
                        onClick = { mode = it },
                        icon = {
                            Icon(
                                imageVector = vectorResource(it.icon),
                                modifier = Modifier.size(24.dp),
                                contentDescription = stringResource(it.title),
                                tint = Color.Unspecified,
                            )
                        },
                    )
                }
            }
        }
        coordinates?.takeIf { abs(it.latitude) <= 66 /* not useful for higher latitudes */ }?.let {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Text(
                text = buildString {
                    val date = Date(timeInMillis).toGregorianCalendar(forceLocalTime = true)
                    append(date.formatDateAndTime())
                    cityName?.let { name -> append(spacedComma); append(name) }
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = LocalTextStyle.current.fontSize,
                    minFontSize = 9.sp,
                ),
            )
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            AscendantZodiac(time = time, coordinates = it, abjad = false)
        } ?: Spacer(Modifier.height(SettingsHorizontalPaddingItem.dp))
    }
}

private val easternHoroscopePositions = listOf(
    /* 1*/1f / 2 - 1f / 6 to 1f / 2 - 1f / 3,
    /* 2*/1f / 2 - 1f / 6 - 1f / 6 to 1f / 2 - 1f / 3 - 1f / 6,
    /* 3*/1f / 2 - 1f / 3 - 1f / 6 to 1f / 2 - 1f / 3,
    /* 4*/1f / 2 - 1f / 3 to 1f / 2 - 1f / 6,
    /* 5*/1f / 2 - 1f / 3 - 1f / 6 to 1f / 2,
    /* 6*/1f / 2 - 1f / 3 to 1f / 2 + 1f / 6,
    /* 7*/1f / 2 - 1f / 6 to 1f / 2,
    /* 8*/1f / 2 to 1f / 2 + 1f / 6,
    /* 9*/1f / 2 - 1f / 6 + 1f / 3 to 1f / 2,
    /*10*/1f / 2 to 1f / 2 - 1f / 3 + 1f / 6,
    /*11*/1f / 2 - 1f / 6 + 1f / 3 to 1f / 2 - 1f / 3,
    /*12*/1f / 2 to 1f / 2 - 1f / 3 - 1f / 6,
)

@Composable
private fun EasternHoroscopePattern(
    modifier: Modifier = Modifier,
    cell: @Composable BoxScope.(Int) -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outline
    val textDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            easternHoroscopePositions.forEachIndexed { i, (x, y) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .absoluteOffset(this.maxWidth * x, this.maxHeight * y)
                        .semantics {
                            this.traversalIndex = i + 1f
                            this.isTraversalGroup = true
                        }
                        .size(this.maxWidth / 3),
                ) { CompositionLocalProvider(LocalLayoutDirection provides textDirection) { cell(i) } }
            }
            Canvas(Modifier.fillMaxSize()) {
                val oneDp = 1.dp.toPx()
                val sizePx = size.width
                val c0 = Offset(0f, sizePx / 2)
                val c1 = Offset(sizePx / 6, sizePx / 2)
                val c2 = Offset(sizePx / 2, sizePx / 6)
                val c3 = Offset(sizePx / 6 + 3 * oneDp, sizePx / 2)
                val c4 = Offset(sizePx / 2, sizePx / 6 + 3 * oneDp)
                val c5 = Offset(sizePx / 2, sizePx / 2)
                repeat(4) {
                    rotate(it * 90f) {
                        drawLine(outline, Offset.Zero, c5, oneDp)
                        drawLine(outline, c0, c1, oneDp)
                        drawLine(outline, c1, c2, oneDp)
                        drawLine(outline, c3, c4, oneDp)
                    }
                }
            }
        }
    }
}

// See the following for more information:
// * https://github.com/user-attachments/assets/5f42c377-3f39-4000-b79c-08cbbf76fc07
// * https://github.com/user-attachments/assets/21eadf3f-c780-470d-91b0-a0e504689198
// See for example: https://w.wiki/E9uz
// See also: https://agnastrology.ir/بهینه-سازی-فروش/
@Composable
fun YearHoroscopeDialog(
    initialPersianYear: Int,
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
                persianYear = page - yearPages / 2 + initialPersianYear,
                validRange = initialPersianYear - yearPages / 2..initialPersianYear + yearPages / 2,
                animationProgress = animationProgress,
                pendingConfirms = pendingConfirms,
                abjad = abjad,
                onPagerValueChange = {
                    coroutineScope.launch {
                        val targetPage = it + yearPages / 2 - initialPersianYear
                        if (abs(targetPage - state.currentPage) > 5) {
                            state.requestScrollToPage(targetPage)
                        } else state.animateScrollToPage(targetPage)
                    }
                },
            )
        }
        val action = when {
            pendingConfirms.isNotEmpty() -> FooterAction.Confirm
            state.currentPage != yearPages / 2 -> FooterAction.Reset
            language.isArabicScript -> FooterAction.Abjad
            else -> FooterAction.None
        }
        Crossfade(
            targetState = action,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .animateContentSize(),
        ) {
            when (it) {
                FooterAction.Confirm -> AppIconButton(
                    icon = doneIcon,
                    title = stringResource(Res.string.accept),
                    onClick = { pendingConfirms.forEach { it() } },
                )

                FooterAction.Abjad -> Column(Modifier.align(Alignment.CenterHorizontally)) {
                    AnimatedVisibility(animationProgress.value != 0f) {
                        FilledTonalIconToggleButton(abjad, { abjad = it }) {
                            Text("ابجد")
                        }
                    }
                }

                FooterAction.Reset -> TodayActionButton {
                    coroutineScope.launch { state.animateScrollToPage(yearPages / 2) }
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
        val clickableModifier = Modifier.clickable(
            indication = null,
            interactionSource = null,
        ) {
            coroutineScope.launch {
                animationProgress.animateTo(if (animationProgress.value > .5f) 0f else 1f)
            }
        }
        val resources = LocalResources.current
        val horoscopeString = stringResource(Res.string.horoscope)
        val yearNameString = stringResource(Res.string.year_name)
        val yearNameModifier = if (isTalkBackEnabled) Modifier.semantics {
            this.contentDescription = yearNameString
            this.isTraversalGroup = true
        } else clickableModifier
        val planetaryModifier = if (isTalkBackEnabled) Modifier.semantics {
            this.contentDescription = horoscopeString
            this.isTraversalGroup = true
        } else clickableModifier
        EasternHoroscopePattern(yearNameModifier) { i ->
            val date = PersianDate(persianYear + i, 1, 1)
            val chineseZodiac = ChineseZodiac.fromPersianCalendar(date)
            Text(
                chineseZodiac.resolveEmoji(language.isPersianOrDari),
                fontSize = 40.sp,
                modifier = Modifier
                    .semantics { this.hideFromAccessibility() }
                    .alpha(1 - animationProgress.value * .8f),
            )
            Text(
                chineseZodiac.formatForHoroscope(resources, language.isPersianOrDari),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(animationProgress.value * 1f),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        val gregorianYear = CivilDate(PersianDate(persianYear, 1, 1)).year
        val isUserLocatedInIranOrAfghanistan = when (TimeZone.getDefault()?.id) {
            IRAN_TIMEZONE_ID, AFGHANISTAN_TIMEZONE_ID -> true
            else -> false
        }
        val settingsCoordinates = coordinates
        val settingsCityName = cityName
        val (coordinates, cityName) = when {
            !isUserLocatedInIranOrAfghanistan && settingsCoordinates != null && settingsCityName != null && !language.isIranExclusive -> {
                settingsCoordinates to settingsCityName
            }

            language.isAfghanistanExclusive -> kabulCoordinates to if (language.isArabicScript) "کابل" else "Kabul"
            // So the user would be able to verify it with the calendar book published
            else -> tehranCoordinates to if (language.isArabicScript) "تهران" else "Tehran"
        }

        val timeInMillis = when {
            coordinates.isSouthernHemisphere -> Equinox.SouthwardEquinox
            else -> Equinox.NorthwardEquinox
        } of gregorianYear
        val time = Time.fromMillisecondsSince1970(timeInMillis)
        var showTextEdit by remember { mutableStateOf(false) }
        Crossfade(targetState = showTextEdit) { state ->
            val gregorianCalendar = Date(timeInMillis).toGregorianCalendar()
            Box(contentAlignment = Alignment.Center) {
                if (state) NumberEdit(
                    dismissNumberEdit = { showTextEdit = false },
                    pendingConfirms = pendingConfirms,
                    modifier = Modifier.fillMaxWidth(),
                    isValid = { it in validRange },
                    initialValue = persianYear,
                    onValueChange = onPagerValueChange,
                )
                val resources = LocalResources.current
                val lines = listOfNotNull(
                    if (mainCalendar == Calendar.SHAMSI || language.isUserAbleToReadPersian) {
                        val zodiac = ChineseZodiac.fromPersianCalendar(
                            PersianDate(persianYear, 1, 1),
                        ).format(
                            resources,
                            withEmoji = true,
                            isPersian = true,
                        )
                        stringResource(
                            Res.string.persian_year_equinox,
                            numeral.format(persianYear),
                            zodiac,
                            cityName,
                        )
                    } else stringResource(
                        Res.string.march_equinox_in_city,
                        cityName,
                        numeral.format(gregorianYear),
                    ),
                    gregorianCalendar.formatDateAndTime(withWeekDay = true) + run {
                        if (isMoonInScorpio(time)) spacedComma + stringResource(Res.string.moon_in_scorpio)
                        else ""
                    },
                    dateStringOfOtherCalendars(Jdn(gregorianCalendar.toCivilDate()), spacedComma),
                )
                Text(
                    lines.joinToString("\n"),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = stringResource(Res.string.select_year)) {
                            showTextEdit = true
                        }
                        .then(if (state) Modifier.alpha(.0f) else Modifier),
                    maxLines = lines.size,
                    autoSize = TextAutoSize.StepBased(
                        maxFontSize = LocalTextStyle.current.fontSize,
                        minFontSize = 9.sp,
                    ),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        AscendantZodiac(
            time = time,
            coordinates = coordinates,
            modifier = planetaryModifier,
            progress = animationProgress.value,
            abjad = abjad,
        )
    }
}

private val geocentricDistanceBodies = listOf(
    Body.Sun, Body.Moon, Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter,
    Body.Saturn, Body.Uranus, Body.Neptune, Body.Pluto,
)

private val heliocentricDistanceBodies = listOf(
    Body.Mercury, Body.Venus, Body.Earth, Body.Moon, Body.Mars, Body.Jupiter,
    Body.Saturn, Body.Uranus, Body.Neptune, Body.Pluto,
)

private val ascendantBodies = listOf(
    Body.Sun, Body.Moon, Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter, Body.Saturn,
)

@Composable
private fun AscendantZodiac(
    time: Time,
    coordinates: Coordinates,
    abjad: Boolean,
    modifier: Modifier = Modifier,
    progress: Float = 1f,
) {
    val bodiesZodiac = ascendantBodies.map { body ->
        body to ((geocentricLongitudeAndDistanceOfBody(body, time).first * 60).roundToInt() / 60.0)
    }.sortedBy { (_, longitude) -> longitude }.groupBy { (_, longitude) ->
        Zodiac.fromTropical(longitude)
    }
    val houses = houses(coordinates.latitude, coordinates.longitude, time)
    val ascendantZodiac = Zodiac.fromTropical(houses[0])
    val ascendingNode = meanAscendingNode(time)
    val extras = (listOf(
        meanApogee(time) to /*"⚸" + */stringResource(Res.string.black_moon),
        // North Node / Dragon's Head (ascending node, Rāhu) — Moon crosses going north
        ascendingNode to stringResource(Res.string.astronomy_rahu),
        // South Node / Dragon's Tail (descending node, Ketu) — Moon crosses going south
        (ascendingNode + 180).mod(360f) to stringResource(Res.string.astronomy_ketu),
        // Hatysa (ι Orionis Aa) = نير السيف "Bright one of the Sword"
        nairAlSaif(time) to stringResource(Res.string.astronomy_hatysa),
        // Alula Borealis (ν UMa) = الأولى الشمالية "The First Northern [Spring]"
        alulaBorealis(time) to stringResource(Res.string.astronomy_alula_borealis),
    ) /*+ run {
        Lot.entries.map { lot -> lot.calculate(houses[0], isDiurnal(houses, time), time) to lot.title() }
    }*/).map { (longitude, title) -> Triple(Zodiac.fromTropical(longitude), longitude, title) }

    val numFontStyle = SpanStyle() // to be used later, hopefully
    fun AnnotatedString.Builder.appendAngle(title: String, value: Double) {
        append(title + NBSP)
        withStyle(numFontStyle) { append(formatAngle(value % 30, abjad)) }
    }
    EasternHoroscopePattern(modifier) { i ->
        val zodiac = Zodiac.entries[(i + ascendantZodiac.ordinal) % 12]
        Text(
            zodiac.symbol,
            Modifier
                .semantics { this.hideFromAccessibility() }
                .alpha(1 - progress * .9f),
            fontSize = 40.sp,
        )
        @Suppress("SimplifiableCallChain") val house = setOf(
            zodiac, Zodiac.fromTropical(houses[i]),
        ).map { it.shortTitle }.joinToString("/")
        val text = buildAnnotatedString {
            appendAngle(
                title = when (i) {
                    0 -> stringResource(Res.string.astronomy_ascendant) + "\n"
                    6 -> stringResource(Res.string.astronomy_descendant) + "\n"
                    else -> ""
                } + house,
                value = houses[i],
            )
            val bodies = bodiesZodiac[zodiac] ?: emptyList()
            bodies.forEach { (body, longitude) ->
                appendLine()
                appendAngle(stringResource(body.titleStringRes), longitude)
            }
            extras.filter { (sign) -> zodiac == sign }.forEach { (_, value, title) ->
                appendLine()
                appendAngle(title, value)
            }
        }
        Text(
            text,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(progress * 1f),
            style = LocalTextStyle.current.copy(
                lineHeight = with(LocalDensity.current) {
                    LocalTextStyle.current.lineHeight.toDp().coerceAtMost(20.dp).toSp()
                },
            ),
            softWrap = false,
            maxLines = text.split("\n").size,
//            autoSize = TextAutoSize.StepBased(
//                maxFontSize = LocalTextStyle.current.fontSize,
//                minFontSize = 9.sp,
//            ),
        )
    }
}

// Determine day/night sect: Sun is above horizon when between DSC (houses[6]) and ASC (houses[0]
@VisibleForTesting
fun isDiurnal(houses: List<Double>, time: Time): Boolean {
    val sunLon = geocentricLongitudeAndDistanceOfBody(Body.Sun, time).first
    val ascendant = houses[0]
    val descendant = houses[6]
    return (sunLon - descendant).mod(360.0) < (ascendant - descendant).mod(360.0)
}

@VisibleForTesting
fun nairAlSaif(time: Time): Double {
    // https://en.wikipedia.org/wiki/Iota_Orionis
    // Hatysa (ι Orionis Aa) = نير السيف "Bright one of the Sword", J2000 ICRS: HIP 26241
    // RA = 05h 35m 25.982s → 5.59055h, Dec = −05° 54′ 35.6″ → −5.9099°
    return starEclipticLon(5.59055, -5.9099, time)
}

@VisibleForTesting
fun alulaBorealis(time: Time): Double {
    // https://en.wikipedia.org/wiki/Nu_Ursae_Majoris
    // Nu Ursae Majoris = الأولى الشمالية "The First Northern [Spring]", J2000 ICRS: HIP 55219
    // RA = 11h 18m 28.737s → 11.3080h, Dec = +33° 05′ 39.51″ → +33.0943°
    return starEclipticLon(11.3080, 33.0943, time)
}

// Converts J2000 ICRS equatorial coordinates (RA in hours, Dec in degrees) to
// ecliptic longitude in degrees, without mutating any global state.
private fun starEclipticLon(raHours: Double, decDeg: Double, time: Time): Double {
    val ra = raHours * (Math.PI / 12.0)
    val dec = decDeg * (Math.PI / 180.0)
    val cosD = cos(dec)
    return equatorialToEcliptic(Vector(cosD * cos(ra), cosD * sin(ra), sin(dec), time)).elon
}

@VisibleForTesting
fun meanApogee(time: Time): Double {
    val t = time.tt / 36525.0
    // https://ftp.space.dtu.dk/pub/DTU10/DTU10_TIDEMODEL/SOFTWARE/test_perth3.f#:~:text=lunar%20perigee
    val meanPerigee = ((-1.249172e-5 * t - 1.032e-2) * t + 4069.0137287) * t + 83.3532465
    return (meanPerigee + 180).mod(360.0)
}

@VisibleForTesting
fun meanAscendingNode(time: Time): Double {
    // Interpolate the true ascending node between the nearest bracketing Moon node crossings.
    // At an ascending crossing the Moon's longitude equals the ascending node longitude.
    // At a descending crossing the ascending node longitude = Moon's longitude − 180°.
    // Using both crossing kinds halves the interval (~13.6 days) for better accuracy.
    var prevLon = Double.NaN
    var prevTt = Double.NaN
    moonNodesAfter(time.addDays(-16.0)).forEach { event ->
        val moonLon = eclipticGeoMoon(event.time).lon
        val nodeLon = if (event.kind == NodeEventKind.Ascending) moonLon
        else (moonLon - 180.0).mod(360.0)
        if (event.time.tt > time.tt) {
            if (prevLon.isNaN()) return@forEach
            val fraction = (time.tt - prevTt) / (event.time.tt - prevTt)
            // Normalize delta to [-180, 180] to handle retrograde wraparound near 0°/360°
            val delta = (nodeLon - prevLon + 180).mod(360.0) - 180
            return (prevLon + fraction * delta).mod(360.0)
        }
        prevLon = nodeLon
        prevTt = event.time.tt
    }
    // Fallback: polynomial formula for the mean ascending node
    // https://ftp.space.dtu.dk/pub/DTU10/DTU10_TIDEMODEL/SOFTWARE/test_perth3.f#:~:text=ascending%20lunar%20node
    val t = time.tt / 36525.0
    return (((2.22222e-6 * t + 2.0708e-3) * t - 1934.136261e0) * t + 125.04452e0).mod(360.0)
}

// True apogee's time is calculatable like this though not related to our usecase
// eclipticGeoMoon(
//     lunarApsidesAfter(time)
//         .first { it.kind == ApsisKind.Apocenter }
//         .time
// ).lon

private val abjadMap = mapOf(
    1 to "ا", 2 to "ب", 3 to "ج", 4 to "د", 5 to "ه", 6 to "و", 7 to "ز", 8 to "ح", 9 to "ط",
    10 to "ی", 20 to "ک", 30 to "ل", 40 to "م", 50 to "ن", 60 to "س", 70 to "ع", 80 to "ف",
    90 to "ص", 100 to "ق", 200 to "ر", 300 to "ش", 400 to "ت", 500 to "ث", 600 to "خ", 700 to "ذ",
    800 to "ض", 900 to "ظ", 1000 to "غ", 1000_000 to "غ غ",
).toSortedMap { x, y -> y compareTo x }

@VisibleForTesting
fun toAbjad(number: Int): String {
    if (number == 0) return "۰" // It is like this though https://imgur.com/a/0eMBO2c
    var n = number
    return buildString {
        abjadMap.keys.forEach { value ->
            while (n >= value) {
                append(abjadMap[value])
                n -= value
            }
        }
    }
}

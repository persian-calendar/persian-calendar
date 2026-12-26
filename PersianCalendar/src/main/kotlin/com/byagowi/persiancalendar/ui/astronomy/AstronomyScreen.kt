package com.byagowi.persiancalendar.ui.astronomy

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.core.util.lruCache
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MAP
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MOON
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_TIME_BAR
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Season
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.global.spacedColon
import com.byagowi.persiancalendar.global.spacedComma
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.moon
import com.byagowi.persiancalendar.shared.generated.resources.next_x
import com.byagowi.persiancalendar.shared.generated.resources.previous_x
import com.byagowi.persiancalendar.shared.generated.resources.select_date
import com.byagowi.persiancalendar.shared.generated.resources.sun
import com.byagowi.persiancalendar.shared.generated.resources.today
import com.byagowi.persiancalendar.shared.generated.resources.tropical
import com.byagowi.persiancalendar.shared.generated.resources.year
import com.byagowi.persiancalendar.ui.common.DatePickerDialog
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.SwitchWithLabel
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.common.TimeArrow
import com.byagowi.persiancalendar.ui.common.TodayActionButton
import com.byagowi.persiancalendar.ui.common.appTransformable
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.ui.theme.isDynamicGrayscale
import com.byagowi.persiancalendar.ui.theme.resolveAndroidCustomTypeface
import com.byagowi.persiancalendar.ui.utils.ChangesHapticFeedback
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.isLandscape
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.eclipseTypeTitleRes
import com.byagowi.persiancalendar.utils.formatDateAndTime
import com.byagowi.persiancalendar.utils.generateYearName
import com.byagowi.persiancalendar.utils.isSouthernHemisphere
import com.byagowi.persiancalendar.utils.millisOn
import com.byagowi.persiancalendar.utils.shiftCalendarDays
import com.byagowi.persiancalendar.utils.symbol
import com.byagowi.persiancalendar.utils.titleStringRes
import com.byagowi.persiancalendar.utils.toCivilDate
import com.byagowi.persiancalendar.utils.toGregorianCalendar
import com.byagowi.persiancalendar.utils.toObserver
import com.byagowi.persiancalendar.utils.upcomingEclipses
import io.github.cosinekitty.astronomy.Time
import io.github.persiancalendar.calendar.CivilDate
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.equinox.Equinox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.Date
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun SharedTransitionScope.AstronomyScreen(
    openNavigationRail: () -> Unit,
    navigateToMap: (time: Long) -> Unit,
    initialTime: Long,
    today: Jdn,
    noBackStackAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val timeInMillis = rememberSaveable { mutableLongStateOf(initialTime) }
    LaunchedEffect(Unit) {
        val interval = 10.seconds.inWholeMilliseconds
        while (true) {
            delay(interval.milliseconds)
            timeInMillis.longValue += interval
        }
    }

    var mode by rememberSaveable { mutableStateOf(AstronomyMode.entries[0]) }
    var isTropical by rememberSaveable { mutableStateOf(false) }
    var isDatePickerDialogShown by rememberSaveable { mutableStateOf(false) }
    val jdn by remember {
        derivedStateOf {
            val date = Date(timeInMillis.longValue)
            Jdn(date.toGregorianCalendar().toCivilDate())
        }
    }
    val astronomyState = AstronomyState(
        timeInMillis.longValue,
        remember(coordinates) { coordinates?.toObserver() },
    )
    val coroutineScope = rememberCoroutineScope()

    val scale = rememberSaveable { mutableFloatStateOf(.25f) }
    val offsetX = rememberSaveable { mutableFloatStateOf(0f) }
    val offsetY = rememberSaveable { mutableFloatStateOf(0f) }

    val scaledButNotOnCenter by remember {
        derivedStateOf { scale.floatValue == 1f && (offsetX.floatValue != 0f || offsetY.floatValue != 0f) }
    }
    LaunchedEffect(scaledButNotOnCenter) {
        if (scaledButNotOnCenter) {
            launch { animateToValue(offsetX, 0f) }
            launch { animateToValue(offsetY, 0f) }
        }
    }

    var initialAnimation by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (initialAnimation) {
            animate(
                initialValue = .25f,
                targetValue = 1f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
            ) { value, _ -> scale.floatValue = value }
            initialAnimation = false
        }
    }

    val resetButtonAction: () -> Unit = {
        coroutineScope.launch {
            animateToValue(
                state = scale,
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        coroutineScope.launch { animateToValue(offsetX, 0f) }
        coroutineScope.launch { animateToValue(offsetY, 0f) }
        coroutineScope.launch { animateToTime(timeInMillis, System.currentTimeMillis()) }
    }
    val isScaled by remember { derivedStateOf { scale.floatValue != 1f } }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.astronomy),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            maxFontSize = LocalTextStyle.current.fontSize,
                            minFontSize = 10.sp,
                        ),
                    )
                },
                colors = appTopAppBarColors(),
                navigationIcon = {
                    if (noBackStackAction != null) NavigationNavigateUpIcon(noBackStackAction)
                    else NavigationOpenNavigationRailIcon(openNavigationRail)
                },
                actions = {
                    TodayActionButton(
                        visible = jdn != today || run {
                            isScaled && !initialAnimation
                        } || offsetX.floatValue != 0f || offsetY.floatValue != 0f,
                    ) { resetButtonAction() }
                    AnimatedVisibility(visible = mode == AstronomyMode.EARTH) {
                        SwitchWithLabel(
                            label = stringResource(Res.string.tropical),
                            checked = isTropical,
                            labelBeforeSwitch = true,
                            useUncheckedBorderColorForChecked = true,
                            onValueChange = { isTropical = it },
                        )
                    }

                    var showHoroscopeDialog by rememberSaveable { mutableStateOf(false) }
                    if (showHoroscopeDialog) HoroscopeDialog(
                        timeInMillis = timeInMillis.longValue,
                    ) { showHoroscopeDialog = false }
                    var showYearHoroscopeDialog by rememberSaveable { mutableStateOf(false) }
                    if (showYearHoroscopeDialog) {
                        YearHoroscopeDialog(initialPersianYear = jdn.toPersianDate().year) {
                            showYearHoroscopeDialog = false
                        }
                    }

                    var showPlanetaryHoursDialog by rememberSaveable { mutableStateOf(false) }
                    if (showPlanetaryHoursDialog) coordinates?.also {
                        PlanetaryHoursDialog(coordinates = it, now = timeInMillis.longValue) {
                            showPlanetaryHoursDialog = false
                        }
                    }

                    var showMoonInScorpioDialog by rememberSaveable { mutableStateOf(false) }
                    if (showMoonInScorpioDialog) MoonInScorpioDialog(
                        Date(timeInMillis.longValue).toGregorianCalendar(),
                    ) { showMoonInScorpioDialog = false }

                    ThreeDotsDropdownMenu { closeMenu ->
                        AstronomyMenuItems(coordinates != null, spacedComma) { action ->
                            closeMenu()
                            when (action) {
                                SkyAction.DatePicker -> isDatePickerDialogShown = true
                                SkyAction.Map -> navigateToMap(timeInMillis.longValue)
                                SkyAction.Horoscope -> showHoroscopeDialog = true
                                SkyAction.YearHoroscope -> showYearHoroscopeDialog = true
                                SkyAction.PlanetaryHours -> showPlanetaryHoursDialog = true
                                SkyAction.MoonInScorpio -> showMoonInScorpioDialog = true
                            }
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        ScreenSurface(
            Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .appTransformable(
                    scale = scale,
                    offsetX = offsetX,
                    offsetY = offsetY,
                    disableHorizontalLimit = true,
                    disableVerticalLimit = true,
                    disablePan = !isScaled,
                ),
        ) {
            AstronomyLayout(
                landscape = isLandscape(),
                bottomPadding = paddingValues.calculateBottomPadding(),
                details = {
                    Header(
                        modifier = it,
                        astronomyState = astronomyState,
                        jdn = jdn,
                        mode = mode,
                        isTropical = isTropical,
                        timeInMillis = timeInMillis,
                    )
                },
                chart = {
                    SolarDisplay(
                        modifier = it,
                        timeInMillis = timeInMillis,
                        astronomyState = astronomyState,
                        mode = mode,
                        onModeChange = { mode = it },
                        isTropical = isTropical,
                        navigateToMap = navigateToMap,
                        scale = scale,
                        isScaled = isScaled,
                        offsetX = offsetX,
                        offsetY = offsetY,
                    )
                },
                slider = {
                    SliderBar(timeInMillis, resetButtonAction) { isDatePickerDialogShown = true }
                },
            )
        }
    }

    if (isDatePickerDialogShown) DatePickerDialog(
        today = today,
        initialJdn = jdn,
        onDismissRequest = { isDatePickerDialogShown = false },
    ) { jdn ->
        coroutineScope.launch {
            animateToTime(
                timeInMillis,
                targetValue = Date(timeInMillis.longValue).toGregorianCalendar().millisOn(jdn),
            )
        }
    }
}

private suspend fun animateToTime(timeInMillis: MutableLongState, targetValue: Long) {
    val initialValue = timeInMillis.longValue
    animate(
        initialValue = 0f,
        targetValue = (targetValue - initialValue).toFloat(),
        animationSpec = spring(dampingRatio = .9f, stiffness = Spring.StiffnessLow),
    ) { value, _ -> timeInMillis.longValue = value.toLong() + initialValue }
}

private suspend fun animateToValue(
    state: MutableFloatState,
    targetValue: Float,
    animationSpec: AnimationSpec<Float> = spring(),
) {
    animate(
        initialValue = state.floatValue,
        targetValue = targetValue,
        animationSpec = animationSpec,
    ) { value, _ -> state.floatValue = value }
}

private val oneDay = 1.days.inWholeMilliseconds

@Composable
private fun SharedTransitionScope.SliderBar(
    timeInMillis: MutableLongState,
    resetButtonAction: () -> Unit,
    showDatePickerDialog: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    fun buttonScrollSlider(days: Int) {
        coroutineScope.launch {
            animateToTime(
                timeInMillis,
                targetValue = timeInMillis.longValue.shiftCalendarDays(days),
            )
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text(
            text = Date(timeInMillis.longValue).toGregorianCalendar().formatDateAndTime(),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = showDatePickerDialog,
                    onClickLabel = stringResource(Res.string.select_date),
                    onLongClick = resetButtonAction,
                    onLongClickLabel = stringResource(Res.string.today),
                )
                .sharedElement(
                    sharedContentState = rememberSharedContentState(
                        key = SHARED_CONTENT_KEY_TIME_BAR,
                    ),
                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                    boundsTransform = appBoundsTransform,
                ),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            TimeArrow(::buttonScrollSlider, isPrevious = true)
            AstronomyTimeSlider(timeInMillis)
            ChangesHapticFeedback(sampleMillis = 250) { timeInMillis.longValue / oneDay }
            TimeArrow(::buttonScrollSlider, isPrevious = false)
        }
    }
}

@Composable
private fun SharedTransitionScope.TimeArrow(
    buttonScrollSlider: (Int) -> Unit,
    isPrevious: Boolean,
    modifier: Modifier = Modifier,
) {
    TimeArrow(
        onClick = { buttonScrollSlider(if (isPrevious) -1 else 1) },
        onClickLabel = stringResource(
            if (isPrevious) Res.string.previous_x else Res.string.next_x,
            stringResource(Res.string.day),
        ),
        onLongClick = { buttonScrollSlider(if (isPrevious) -365 else 365) },
        onLongClickLabel = stringResource(
            if (isPrevious) Res.string.previous_x else Res.string.next_x,
            stringResource(Res.string.year),
        ),
        isPrevious = isPrevious,
        modifier = modifier,
    )
}

@Composable
private fun SharedTransitionScope.SolarDisplay(
    scale: MutableFloatState,
    isScaled: Boolean,
    offsetX: MutableFloatState,
    offsetY: MutableFloatState,
    timeInMillis: MutableLongState,
    astronomyState: AstronomyState,
    mode: AstronomyMode,
    onModeChange: (AstronomyMode) -> Unit,
    isTropical: Boolean,
    navigateToMap: (time: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        AstronomyModes(
            mode, onModeChange, astronomyState.phase,
            modifier = Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = SHARED_CONTENT_KEY_MOON),
                animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                boundsTransform = appBoundsTransform,
            ),
        )
        val map = stringResource(Res.string.map)
        NavigationRailItem(
            modifier = Modifier
                .size(56.dp)
                .align(Alignment.CenterEnd)
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = SHARED_CONTENT_KEY_MAP),
                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                    boundsTransform = appBoundsTransform,
                ),
            selected = false,
            onClick = { navigateToMap(timeInMillis.longValue) },
            icon = { Text("🗺", modifier = Modifier.semantics { this.contentDescription = map }) },
        )
        val canvasModifier = Modifier
            .aspectRatio(1f)
            .graphicsLayer {
                this.scaleX = scale.floatValue
                this.scaleY = scale.floatValue
                this.translationX = offsetX.floatValue
                this.translationY = offsetY.floatValue
            }
        Crossfade(
            targetState = mode,
            modifier = Modifier
                .padding(horizontal = 56.dp)
                .align(Alignment.Center),
        ) { mode ->
            when (mode) {
                AstronomyMode.EARTH -> EarthView(
                    isTropical = isTropical,
                    state = astronomyState,
                    modifier = canvasModifier,
                    isScaled = isScaled,
                    timeInMillis = timeInMillis,
                )

                AstronomyMode.MOON -> MoonDisplay(astronomyState, numeral, canvasModifier)

                AstronomyMode.SUN -> {
                    val textPath = remember { Path() }
                    val heliocentricPlanetsTitles = AstronomyState.heliocentricPlanetsList.map {
                        stringResource(it.titleStringRes) + " " + it.symbol
                    }
                    val typeface = resolveAndroidCustomTypeface()
                    val colorTextPaint = remember(typeface) {
                        Paint(Paint.ANTI_ALIAS_FLAG).also {
                            it.textAlign = Paint.Align.CENTER
                            it.typeface = typeface
                        }
                    }
                    colorTextPaint.color = LocalContentColor.current.toArgb()
                    Canvas(modifier = canvasModifier) {
                        val radius = this.center.x
                        val canvas = this.drawContext.canvas.nativeCanvas
                        colorTextPaint.textSize = radius / 11
                        colorTextPaint.alpha = 255
                        repeat(8) {
                            val color = Color.Gray.copy(alpha = (9 - it) / 50f)
                            drawCircle(color, radius / 10 * (it + 2))
                        }
                        drawCircle(Color(0xFFEEBB22), radius / 35)
                        astronomyState.heliocentricPlanets.forEachIndexed { i, ecliptic ->
                            rotate(degrees = -ecliptic.elon.toFloat() + 90) {
                                textPath.rewind()
                                val rectSize = radius / 9 * (1 + i) * .95f
                                textPath.asAndroidPath().addArc(
                                    radius - rectSize,
                                    radius - rectSize,
                                    radius + rectSize,
                                    radius + rectSize,
                                    180f, 180f,
                                )
                                canvas.drawTextOnPath(
                                    heliocentricPlanetsTitles[i],
                                    textPath.asAndroidPath(), 0f, 0f, colorTextPaint,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    astronomyState: AstronomyState,
    jdn: Jdn,
    mode: AstronomyMode,
    isTropical: Boolean,
    timeInMillis: MutableLongState,
    modifier: Modifier = Modifier,
) {
    val sunZodiac = if (isTropical) Zodiac.fromTropical(astronomyState.sun.elon)
    else Zodiac.fromIau(astronomyState.sun.elon)
    val moonZodiac = if (isTropical) Zodiac.fromTropical(astronomyState.moon.lon)
    else Zodiac.fromIau(astronomyState.moon.lon)

    val resources = LocalResources.current
    val headerCache = remember(resources, language, coordinates) {
        val observer = coordinates?.toObserver()
        lruCache(
            1024,
            create = { jdn: Jdn ->
                val time = Time.fromMillisecondsSince1970(jdn.toGregorianCalendar().timeInMillis)
                upcomingEclipses(time, observer)
            },
        )
    }

    Column(modifier) {
        val header = headerCache[jdn] ?: null.debugAssertNotNull ?: emptyList()
        header.fastForEach { [isSolar, kind, peak] ->
            val formattedDate = Date(peak.toMillisecondsSince1970()).toGregorianCalendar()
                .formatDateAndTime()
            val type = stringResource(eclipseTypeTitleRes(isSolar, kind))
            AstronomyLine(
                stringResource(Res.string.next_x, type) + spacedColon + formattedDate,
            )
        }
        AstronomyLine(
            generateYearName(
                jdn = jdn,
                withOldEraName = language.isPersianOrDari,
                withEmoji = true,
                timeInMillis = timeInMillis.longValue,
            ),
        )
        Seasons(jdn, timeInMillis)
        AnimatedVisibility(visible = mode == AstronomyMode.EARTH) {
            Row(Modifier.padding(top = 8.dp)) {
                listOf(
                    // ☉☀️
                    Triple(sunZodiac, Res.string.sun, Color(0xcceaaa00)),
                    // ☽it.moonPhaseEmoji
                    Triple(moonZodiac, Res.string.moon, Color(0xcc606060)),
                ).forEach { [zodiac, titleRes, color] ->
                    Box(Modifier.weight(1f)) {
                        val title = stringResource(titleRes)
                        val value = stringResource(zodiac.titleRes)
                        AstronomyCell(
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {
                                    this.contentDescription = title + spacedColon + value
                                }
                                .clearAndSetSemantics {}
                                .align(Alignment.Center),
                            color = if (isDynamicGrayscale()) Color(0xCC808080) else color,
                            title = title,
                            value = zodiac.symbol + " " + value,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Seasons(jdn: Jdn, timeInMillis: MutableLongState) {
    val seasonsCache = remember {
        lruCache(
            maxSize = 1024,
            create = { year: Int ->
                Equinox.entries.map {
                    val time = it of year
                    time to Date(time).toGregorianCalendar().formatDateAndTime(withSeconds = true)
                }
            },
        )
    }
    val seasonsOrder = remember {
        if (coordinates?.isSouthernHemisphere == true) {
            listOf(Season.WINTER, Season.SPRING, Season.SUMMER, Season.AUTUMN)
        } else listOf(Season.SUMMER, Season.AUTUMN, Season.WINTER, Season.SPRING)
    }
    val coroutineScope = rememberCoroutineScope()
    val equinoxes = run {
        val persianYear = jdn.toPersianDate().year
        (1..4).map { i ->
            seasonsCache[
                CivilDate(PersianDate(persianYear, i * 3, 29)).year,
            ]?.getOrNull(i % 4) ?: null.debugAssertNotNull
        }
    }
    repeat(2) { row ->
        Row(Modifier.padding(top = 8.dp)) {
            repeat(2) { cell ->
                Box(Modifier.weight(1f)) {
                    val title = stringResource(seasonsOrder[cell + row * 2].nameStringRes)
                    val [time, formattedTime] = equinoxes[cell + row * 2] ?: return@Box
                    AstronomyCell(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .semantics(true) {
                                this.contentDescription = title + spacedComma + formattedTime
                            }
                            .clickable(onClickLabel = stringResource(Res.string.select_date)) {
                                coroutineScope.launch { animateToTime(timeInMillis, time) }
                            }
                            .clearAndSetSemantics {},
                        color = if (isDynamicGrayscale()) Color(0xCC808080) else seasonsOrder[cell + row * 2].color,
                        title = title,
                        value = formattedTime,
                    )
                }
            }
        }
    }
}

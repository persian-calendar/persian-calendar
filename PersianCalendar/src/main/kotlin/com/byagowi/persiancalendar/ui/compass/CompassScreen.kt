package com.byagowi.persiancalendar.ui.compass

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.PREF_SHOW_QIBLA_IN_COMPASS
import com.byagowi.persiancalendar.PREF_TRUE_NORTH_IN_COMPASS
import com.byagowi.persiancalendar.QIBLA_LATITUDE
import com.byagowi.persiancalendar.QIBLA_LONGITUDE
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_COMPASS
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_LEVEL
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_MAP
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_STOP
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.EarthPosition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.global.cityName
import com.byagowi.persiancalendar.global.coordinates
import com.byagowi.persiancalendar.global.isAstronomicalExtraFeaturesEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.showQibla
import com.byagowi.persiancalendar.global.showTrueNorth
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.above_ground
import com.byagowi.persiancalendar.shared.generated.resources.below_ground
import com.byagowi.persiancalendar.shared.generated.resources.calibrate_compass_summary
import com.byagowi.persiancalendar.shared.generated.resources.compass
import com.byagowi.persiancalendar.shared.generated.resources.compass_not_found
import com.byagowi.persiancalendar.shared.generated.resources.compass_traditional_directions
import com.byagowi.persiancalendar.shared.generated.resources.compass_traditional_directions_result
import com.byagowi.persiancalendar.shared.generated.resources.east
import com.byagowi.persiancalendar.shared.generated.resources.empty
import com.byagowi.persiancalendar.shared.generated.resources.help
import com.byagowi.persiancalendar.shared.generated.resources.ic_level
import com.byagowi.persiancalendar.shared.generated.resources.level
import com.byagowi.persiancalendar.shared.generated.resources.map
import com.byagowi.persiancalendar.shared.generated.resources.north
import com.byagowi.persiancalendar.shared.generated.resources.north_east
import com.byagowi.persiancalendar.shared.generated.resources.north_west
import com.byagowi.persiancalendar.shared.generated.resources.qibla
import com.byagowi.persiancalendar.shared.generated.resources.show_sun_and_moon_path_in_24_hours
import com.byagowi.persiancalendar.shared.generated.resources.south
import com.byagowi.persiancalendar.shared.generated.resources.south_east
import com.byagowi.persiancalendar.shared.generated.resources.south_west
import com.byagowi.persiancalendar.shared.generated.resources.true_north
import com.byagowi.persiancalendar.shared.generated.resources.west
import com.byagowi.persiancalendar.ui.common.AngleDisplay
import com.byagowi.persiancalendar.ui.common.AppBottomAppBar
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuCheckableItem
import com.byagowi.persiancalendar.ui.common.AppDropdownMenuItem
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.StopButton
import com.byagowi.persiancalendar.ui.common.ThreeDotsDropdownMenu
import com.byagowi.persiancalendar.ui.icons.in24HoursIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.mapIcon
import com.byagowi.persiancalendar.ui.theme.appSliderColor
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.ui.utils.ChangesHapticFeedback
import com.byagowi.persiancalendar.ui.utils.SensorEventAnnouncer
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import com.byagowi.persiancalendar.utils.debugLog
import com.byagowi.persiancalendar.utils.formatCoordinateISO6709
import com.byagowi.persiancalendar.utils.handleAngleWrappingDegrees
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.toEarthPosition
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import java.util.GregorianCalendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

@Composable
fun SharedTransitionScope.CompassScreen(
    openNavigationRail: () -> Unit,
    navigateToLevel: () -> Unit,
    navigateToMap: () -> Unit,
    navigateToSettingsLocationTab: () -> Unit,
    noBackStackAction: (() -> Unit)?,
    today: Jdn,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val orientation = remember(LocalConfiguration.current) {
        when (ActivityCompat.getDisplayOrDefault(context).rotation) {
            android.view.Surface.ROTATION_0 -> 0f
            android.view.Surface.ROTATION_90 -> 90f
            android.view.Surface.ROTATION_180 -> 180f
            android.view.Surface.ROTATION_270 -> 270f
            else -> 0f
        }
    }
    var sensorNotFound by remember { mutableStateOf(false) }
    val coordinates = coordinates
    var stopSlideAnimation by remember { mutableStateOf(false) }
    val sliderState = remember { SliderState(value = 0f, trackRange = 0f..24f) }
    val isSliderShown = sliderState.value != 0f
    val time = GregorianCalendar().also {
        it.timeInMillis = now
        it.add(GregorianCalendar.MINUTE, (sliderState.value * 60f).roundToInt())
    }
    var isStopped by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    fun showSnackbarMessage(message: String, duration: SnackbarDuration) {
        coroutineScope.launch { snackbarHostState.showSnackbar(message, duration = duration) }
    }

    val angle = rememberSaveable { mutableFloatStateOf(0f) }
    val qiblaHeading = coordinates?.toEarthPosition()
        ?.toEarthHeading(EarthPosition(QIBLA_LATITUDE, QIBLA_LONGITUDE))

    val declination = remember(coordinates, now) {
        derivedStateOf {
            coordinates?.let {
                GeomagneticField(
                    it.latitude.toFloat(),
                    it.longitude.toFloat(),
                    it.elevation.toFloat(),
                    now,
                ).declination
            } ?: 0f
        }
    }

    val compassNotFoundString by rememberUpdatedState(
        stringResource(Res.string.compass_not_found),
    )
    val calibrateCompassSummaryString by rememberUpdatedState(
        stringResource(Res.string.calibrate_compass_summary),
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isSliderShown) Clock(time).toBasicFormatString() else stringResource(
                                Res.string.compass,
                            ),
                        )
                        val subtitle = cityName ?: coordinates?.run {
                            formatCoordinateISO6709(
                                latitude,
                                longitude,
                                elevation.takeIf { it != 0.0 },
                            )
                        }
                        if (subtitle != null) SelectionContainer {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                },
                colors = appTopAppBarColors(),
                navigationIcon = {
                    if (noBackStackAction != null) NavigationNavigateUpIcon(noBackStackAction)
                    else NavigationOpenNavigationRailIcon(openNavigationRail)
                },
                actions = {
                    if (coordinates != null) AppIconButton(
                        icon = in24HoursIcon,
                        title = stringResource(Res.string.show_sun_and_moon_path_in_24_hours),
                        modifier = Modifier.rotate(sliderState.value / 24f * 360f),
                    ) {
                        if (sliderState.value != 0f) {
                            stopSlideAnimation = true
                            sliderState.value = 0f
                        } else coroutineScope.launch {
                            stopSlideAnimation = false
                            animate(
                                0f, 24f,
                                animationSpec = tween(durationMillis = 10.seconds.inWholeMilliseconds.toInt()),
                            ) { v, _ -> if (!stopSlideAnimation) sliderState.value = v }
                            if (!stopSlideAnimation) sliderState.value = 0f
                        }
                    }
                    if (coordinates != null) ThreeDotsDropdownMenu { closeMenu ->
                        AppDropdownMenuCheckableItem(
                            text = { Text(stringResource(Res.string.true_north)) },
                            isChecked = showTrueNorth,
                        ) {
                            context.preferences.edit { putBoolean(PREF_TRUE_NORTH_IN_COMPASS, it) }
                            closeMenu()
                        }
                        AppDropdownMenuCheckableItem(
                            text = { Text(stringResource(Res.string.qibla)) },
                            isChecked = showQibla,
                        ) {
                            closeMenu()
                            context.preferences.edit { putBoolean(PREF_SHOW_QIBLA_IN_COMPASS, it) }
                        }
                        if (isAstronomicalExtraFeaturesEnabled && language.isPersianOrDari) {
                            var showResult by remember { mutableStateOf(false) }
                            AppDropdownMenuItem(
                                text = {
                                    Crossfade(
                                        targetState = if (showResult) {
                                            val dayOfMonth = today.toIslamicDate().dayOfMonth
                                            stringResource(
                                                Res.string.compass_traditional_directions_result,
                                                stringResource(
                                                    when (dayOfMonth) {
                                                        1, 9, 17, 25 -> Res.string.east
                                                        2, 10, 18, 26 -> Res.string.north_east
                                                        3, 11, 19, 27 -> Res.string.north
                                                        4, 12, 20, 28 -> Res.string.north_west
                                                        5, 13, 21, 29 -> Res.string.west
                                                        6, 14, 22, 30 -> Res.string.south_west
                                                        7, 15, 23 -> Res.string.south
                                                        8, 16, 24 -> Res.string.south_east
                                                        else -> Res.string.empty
                                                    },
                                                ),
                                                stringResource(
                                                    when (dayOfMonth) {
                                                        1, 11, 21 -> Res.string.east
                                                        2, 12, 22 -> Res.string.south_east
                                                        3, 13, 23 -> Res.string.south
                                                        4, 14, 24 -> Res.string.south_west
                                                        5, 15, 25 -> Res.string.west
                                                        6, 16, 26 -> Res.string.north_west
                                                        7, 17, 27 -> Res.string.north
                                                        8, 18, 28 -> Res.string.north_east
                                                        9, 19, 29 -> Res.string.below_ground
                                                        10, 20, 30 -> Res.string.above_ground
                                                        else -> Res.string.empty
                                                    },
                                                ),
                                            )
                                        } else stringResource(Res.string.compass_traditional_directions),
                                        Modifier.animateContentSize(appContentSizeAnimationSpec),
                                    ) { Text(it) }
                                },
                            ) { showResult = !showResult }
                        }
                        if (BuildConfig.DEVELOPMENT) AppDropdownMenuItem({ Text("Do a rotation") }) {
                            closeMenu()
                            coroutineScope.launch {
                                val (from, to) = listOf(0f to 360f, 360f to 0f).random()
                                animate(
                                    initialValue = from,
                                    targetValue = to,
                                    animationSpec = tween(10_000),
                                ) { value, _ -> angle.floatValue = value }
                            }
                        }
                    }
                },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        ScreenSurface(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            Column {
                Box(Modifier.weight(1f, fill = false)) {
                    Box(
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = SHARED_CONTENT_KEY_COMPASS,
                            ),
                            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                            boundsTransform = appBoundsTransform,
                        ),
                    ) {
                        Compass(
                            declination = declination.value,
                            qiblaHeading = qiblaHeading,
                            time = time,
                            angle = angle,
                        )
                    }
                    Column {
                        AnimatedVisibility(
                            visible = isSliderShown,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Slider(
                                state = sliderState,
                                onValueChange = {
                                    stopSlideAnimation = true
                                    sliderState.value = it
                                },
                                colors = appSliderColor(),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
                }
                AppBottomAppBar(overlay = { Angle(angle, declination.value) }) {
                    AppIconButton(
                        icon = vectorResource(Res.drawable.ic_level),
                        title = stringResource(Res.string.level),
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = SHARED_CONTENT_KEY_LEVEL,
                            ),
                            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                            boundsTransform = appBoundsTransform,
                        ),
                        onClick = navigateToLevel,
                    )
                    AppIconButton(
                        icon = mapIcon,
                        title = stringResource(Res.string.map),
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = SHARED_CONTENT_KEY_MAP,
                            ),
                            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                            boundsTransform = appBoundsTransform,
                        ),
                        onClick = navigateToMap,
                    )
                    Spacer(Modifier.weight(1f))
                    AppIconButton(icon = infoIcon, title = stringResource(Res.string.help)) {
                        showSnackbarMessage(
                            if (sensorNotFound) compassNotFoundString else calibrateCompassSummaryString,
                            duration = SnackbarDuration.Long,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(
                                key = SHARED_CONTENT_KEY_STOP,
                            ),
                            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                            boundsTransform = appBoundsTransform,
                        ),
                    ) { StopButton(isStopped) { isStopped = it } }
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val northString by rememberUpdatedState(stringResource(Res.string.north))
    val eastString by rememberUpdatedState(stringResource(Res.string.east))
    val westString by rememberUpdatedState(stringResource(Res.string.west))
    val southString by rememberUpdatedState(stringResource(Res.string.south))
    val qiblaString by rememberUpdatedState(stringResource(Res.string.qibla))
    DisposableEffect(lifecycleOwner) {
        val sensorManager =
            context.getSystemService<SensorManager>() ?: return@DisposableEffect onDispose {}
        val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        @Suppress("DEPRECATION") val orientationSensor =
            sensorManager.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        // Accessibility announcing helpers on when the phone is headed on a specific direction
        val checkIfA11yAnnounceIsNeeded = run {
            val northAnnouncer = object : SensorEventAnnouncer() {
                override val text: String get() = northString
            }
            val eastAnnouncer = object : SensorEventAnnouncer(false) {
                override val text: String get() = eastString
            }
            val westAnnouncer = object : SensorEventAnnouncer(false) {
                override val text: String get() = westString
            }
            val southAnnouncer = object : SensorEventAnnouncer(false) {
                override val text: String get() = southString
            }
            val qiblaAnnouncer = object : SensorEventAnnouncer(false) {
                override val text: String get() = qiblaString
            };
            { angle: Float ->
                northAnnouncer.check(context, isNearToDegree(0f, angle))
                eastAnnouncer.check(context, isNearToDegree(90f, angle))
                southAnnouncer.check(context, isNearToDegree(180f, angle))
                westAnnouncer.check(context, isNearToDegree(270f, angle))
                qiblaHeading?.also {
                    qiblaAnnouncer.check(context, isNearToDegree(it.heading, angle))
                }
                Unit
            }
        }
        val orientationSensorListener = object : OrientationSensorListener() {
            override fun setAngle(value: Float) {
                angle.floatValue = value
            }

            override val getDeclination: Float get() = declination.value
            override val isStopped: Boolean get() = isStopped
            override val orientation: Float get() = orientation
            override fun checkIfA11yAnnounceIsNeeded(angle: Float) =
                checkIfA11yAnnounceIsNeeded(angle)
        }
        val accelerometerMagneticSensorListener = object : AccelerometerMagneticSensorListener() {
            override fun setAngle(value: Float) {
                angle.floatValue = value
            }

            override val getDeclination: Float get() = declination.value
            override val isStopped: Boolean get() = isStopped
            override val orientation: Float get() = orientation
            override fun checkIfA11yAnnounceIsNeeded(angle: Float) =
                checkIfA11yAnnounceIsNeeded(angle)
        }

        var isListening = true
        fun unregisterListeners() {
            if (isListening) {
                if (orientationSensor != null) {
                    sensorManager.unregisterListener(orientationSensorListener)
                } else if (accelerometerSensor != null && magnetometerSensor != null) {
                    sensorManager.unregisterListener(accelerometerMagneticSensorListener)
                }
                isListening = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                debugLog("compass: ON_RESUME")
                if (orientationSensor != null) {
                    sensorManager.registerListener(
                        orientationSensorListener,
                        orientationSensor,
                        SensorManager.SENSOR_DELAY_FASTEST,
                    )
                    if (BuildConfig.DEVELOPMENT) Toast.makeText(
                        context, "dev: orientation", Toast.LENGTH_SHORT,
                    )?.show()
                    isListening = true
                } else if (accelerometerSensor != null && magnetometerSensor != null) {
                    sensorManager.registerListener(
                        accelerometerMagneticSensorListener,
                        accelerometerSensor,
                        SensorManager.SENSOR_DELAY_GAME,
                    )
                    sensorManager.registerListener(
                        accelerometerMagneticSensorListener,
                        magnetometerSensor,
                        SensorManager.SENSOR_DELAY_GAME,
                    )
                    if (BuildConfig.DEVELOPMENT) Toast.makeText(
                        context, "dev: acc+magnet", Toast.LENGTH_SHORT,
                    )?.show()
                    isListening = true
                } else if (coordinates != null) {
                    showSnackbarMessage(compassNotFoundString, duration = SnackbarDuration.Short)
                    sensorNotFound = true
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) unregisterListeners()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            unregisterListeners()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
private fun Angle(angle: MutableFloatState, declination: Float) {
    val angleToDisplay by remember {
        derivedStateOf {
            (angle.floatValue + if (showTrueNorth) declination else 0f).roundToInt().mod(360)
        }
    }
    ChangesHapticFeedback { angleToDisplay }
    val context = LocalContext.current
    val angleDisplay = remember { AngleDisplay(context, "0", "888") }
    Canvas(Modifier.fillMaxSize()) {
        angleDisplay.updatePlacement(center.x.roundToInt(), center.y.roundToInt())
        angleDisplay.draw(drawContext.canvas.nativeCanvas, angleToDisplay.toFloat())
    }
}

private abstract class BaseSensorListener : SensorEventListener {
    /*
     * time smoothing constant for low-pass filter 0 ≤ alpha ≤ 1 ; a smaller
     * value basically means more smoothing See:
     * https://en.wikipedia.org/wiki/Low-pass_filter#Discrete-time_realization
     */
    private val alpha = 0.15f
    private var azimuth: Float = 0f

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    abstract fun setAngle(value: Float)
    abstract val isStopped: Boolean
    abstract val getDeclination: Float
    abstract val orientation: Float
    abstract fun checkIfA11yAnnounceIsNeeded(angle: Float)

    protected fun update(value: Float) {
        if (!value.isFinite()) return
        // angle between the magnetic north direction
        // 0=North, 90=East, 180=South, 270=West
        val angle = if (isStopped) -getDeclination else value + orientation
        if (!isStopped) checkIfA11yAnnounceIsNeeded(angle)
        azimuth = lowPass(angle, azimuth)
        setAngle(azimuth)
    }

    /**
     * https://en.wikipedia.org/wiki/Low-pass_filter#Algorithmic_implementation
     * https://developer.android.com/reference/android/hardware/SensorEvent.html#values
     */
    private fun lowPass(input: Float, output: Float): Float =
        output + alpha * handleAngleWrappingDegrees(input - output)
}

private abstract class OrientationSensorListener : BaseSensorListener() {
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        update(event.values[0])
    }
}

private abstract class AccelerometerMagneticSensorListener : BaseSensorListener() {
    private val acceleration = FloatArray(3)
    private val magneticField = FloatArray(3)
    private var isAccelerationsAvailable = false
    private var isMagneticFieldAvailable = false
    private val rotationMatrix = FloatArray(9)
    private val orientationMatrix = FloatArray(3)

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            acceleration[0] = event.values[0]
            acceleration[1] = event.values[1]
            acceleration[2] = event.values[2]
            isAccelerationsAvailable = true
        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            magneticField[0] = event.values[0]
            magneticField[1] = event.values[1]
            magneticField[2] = event.values[2]
            isMagneticFieldAvailable = true
        }

        if (isAccelerationsAvailable && isMagneticFieldAvailable && SensorManager.getRotationMatrix(
                rotationMatrix, null, acceleration, magneticField,
            )
        ) {
            SensorManager.getOrientation(rotationMatrix, orientationMatrix)
            update(Math.toDegrees(orientationMatrix[0].toDouble()).toFloat())
            isAccelerationsAvailable = false
            isMagneticFieldAvailable = false
        }
    }
}

@VisibleForTesting
fun isNearToDegree(compareTo: Float, degree: Float): Boolean {
    val difference = abs(degree - compareTo)
    return if (difference > 180) 360 - difference < 3f else difference < 3f
}

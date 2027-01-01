package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_alula_borealis
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_ascendant
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_descendant
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_hatysa
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_ketu
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_rahu
import com.byagowi.persiancalendar.shared.generated.resources.black_moon
import com.byagowi.persiancalendar.shared.generated.resources.kilometer
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.NodeEventKind
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.equatorialToEcliptic
import io.github.cosinekitty.astronomy.helioVector
import io.github.cosinekitty.astronomy.moonNodesAfter
import io.github.persiancalendar.praytimes.Coordinates
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

fun formatAngle(value: Double, isAbjad: Boolean, numeral: Numeral): String {
    val rounded = (value * 60).roundToInt()
    val degrees = rounded / 60
    val minutes = rounded - degrees * 60
    if (isAbjad) return toAbjad(degrees) + " " + toAbjad(minutes)

    fun digits(n: Int) = n.toString().padStart(2, '0')
    return numeral.format("\u200e${digits(degrees)}°:${digits(minutes)}’\u200e")
}

@Composable
fun PlanetDistances(time: Time, numeral: Numeral, isArabicScript: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        var mode by rememberSaveable { mutableStateOf(AstronomyMode.EARTH) }

        @Composable
        fun format(body: Body, longitude: Double, distance: Double): String {
            val angle = formatAngle(longitude % 30, false, numeral)
            val sign = Zodiac.fromTropical(longitude).symbol
            val km = numeral.formatLongNumber((distance * KM_PER_AU).roundToLong())
            val mark = if (isArabicScript) "\u200f" else ""
            return stringResource(body.titleStringRes) + ": $angle $sign $mark$km " +
                stringResource(Res.string.kilometer)
        }

        val text = @Suppress("SimplifiableCallChain") when (mode) {
            AstronomyMode.EARTH -> {
                geocentricDistanceBodies
                    .map { body ->
                        val [longitude, distance] = geocentricLongitudeAndDistanceOfBody(body, time)
                        format(body, longitude, distance)
                    }.joinToString("\n")
            }

            AstronomyMode.SUN -> {
                heliocentricDistanceBodies
                    .map { body ->
                        val [longitude, distance] =
                            helioVector(body, time).let {
                                // See also eclipticLongitude of the astronomy library
                                equatorialToEcliptic(it).elon to it.length()
                            }
                        format(body, longitude, distance)
                    }.joinToString("\n")
            }

            else -> {
                ""
            }
        }
        Text(
            text,
            maxLines = text.lines().size,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = LocalTextStyle.current.fontSize,
                ),
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = 24.dp),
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
}

private val easternHoroscopePositions =
    listOf(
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
fun EasternHoroscopePattern(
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
            easternHoroscopePositions.forEachIndexed { i, [x, y] ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .absoluteOffset(this.maxWidth * x, this.maxHeight * y)
                            .semantics {
                                this.traversalIndex = i + 1f
                                this.isTraversalGroup = true
                            }.size(this.maxWidth / 3),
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

private val geocentricDistanceBodies =
    listOf(
        Body.Sun, Body.Moon, Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter,
        Body.Saturn, Body.Uranus, Body.Neptune, Body.Pluto,
    )

private val heliocentricDistanceBodies =
    listOf(
        Body.Mercury, Body.Venus, Body.Earth, Body.Moon, Body.Mars, Body.Jupiter,
        Body.Saturn, Body.Uranus, Body.Neptune, Body.Pluto,
    )

private val ascendantBodies =
    listOf(
        Body.Sun, Body.Moon, Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter, Body.Saturn,
    )

@Composable
fun AscendantZodiac(
    numeral: Numeral,
    time: Time,
    coordinates: Coordinates,
    abjad: Boolean,
    modifier: Modifier = Modifier,
    progress: Float = 1f,
) {
    val bodiesZodiac =
        ascendantBodies
            .map { body ->
                body to ((geocentricLongitudeAndDistanceOfBody(body, time).first * 60).roundToInt() / 60.0)
            }.sortedBy { [_, longitude] -> longitude }
            .groupBy { [_, longitude] ->
                Zodiac.fromTropical(longitude)
            }
    val houses = houses(coordinates.latitude, coordinates.longitude, time)
    val ascendantZodiac = Zodiac.fromTropical(houses[0])
    val ascendingNode = meanAscendingNode(time)
    val extras =
        listOf(
            meanApogee(time) to stringResource(Res.string.black_moon),
            // North Node / Dragon's Head (ascending node, Rāhu) — Moon crosses going north
            ascendingNode to stringResource(Res.string.astronomy_rahu),
            // South Node / Dragon's Tail (descending node, Ketu) — Moon crosses going south
            (ascendingNode + 180).mod(360f) to stringResource(Res.string.astronomy_ketu),
            // Hatysa (ι Orionis Aa) = نير السيف "Bright one of the Sword"
            nairAlSaif(time) to stringResource(Res.string.astronomy_hatysa),
            // Alula Borealis (ν UMa) = الأولى الشمالية "The First Northern [Spring]"
            alulaBorealis(time) to stringResource(Res.string.astronomy_alula_borealis),
        ).map { [longitude, title] -> Triple(Zodiac.fromTropical(longitude), longitude, title) }

    fun StringBuilder.appendAngle(title: String, value: Double) {
        append(title).append('\u00a0').append(formatAngle(value % 30, abjad, numeral))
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
        @Suppress("SimplifiableCallChain") val house =
            setOf(
                zodiac, Zodiac.fromTropical(houses[i]),
            ).map { it.shortTitle }.joinToString("/")
        val text =
            buildString {
                appendAngle(
                    title =
                        when (i) {
                            0 -> stringResource(Res.string.astronomy_ascendant) + "\n"
                            6 -> stringResource(Res.string.astronomy_descendant) + "\n"
                            else -> ""
                        } + house,
                    value = houses[i],
                )
                val bodies = bodiesZodiac[zodiac] ?: emptyList()
                bodies.forEach { [body, longitude] ->
                    appendLine()
                    appendAngle(stringResource(body.titleStringRes), longitude)
                }
                extras.filter { [sign] -> zodiac == sign }.forEach { [_, value, title] ->
                    appendLine()
                    appendAngle(title, value)
                }
            }
        Text(
            text,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(progress),
            style =
                LocalTextStyle.current.copy(
                    lineHeight =
                        with(LocalDensity.current) {
                            LocalTextStyle.current.lineHeight
                                .toDp()
                                .coerceAtMost(20.dp)
                                .toSp()
                        },
                ),
            softWrap = false,
            maxLines = text.count { it == '\n' } + 1,
        )
    }
}

// Determine day/night sect: Sun is above horizon when between DSC (houses[6]) and ASC (houses[0]
fun isDiurnal(houses: List<Double>, time: Time): Boolean {
    val sunLon = geocentricLongitudeAndDistanceOfBody(Body.Sun, time).first
    val ascendant = houses[0]
    val descendant = houses[6]
    return (sunLon - descendant).mod(360.0) < (ascendant - descendant).mod(360.0)
}

fun nairAlSaif(time: Time): Double {
    // https://en.wikipedia.org/wiki/Iota_Orionis
    // Hatysa (ι Orionis Aa) = نير السيف "Bright one of the Sword", J2000 ICRS: HIP 26241
    // RA = 05h 35m 25.982s → 5.59055h, Dec = −05° 54′ 35.6″ → −5.9099°
    return starEclipticLon(5.59055, -5.9099, time)
}

fun alulaBorealis(time: Time): Double {
    // https://en.wikipedia.org/wiki/Nu_Ursae_Majoris
    // Nu Ursae Majoris = الأولى الشمالية "The First Northern [Spring]", J2000 ICRS: HIP 55219
    // RA = 11h 18m 28.737s → 11.3080h, Dec = +33° 05′ 39.51″ → +33.0943°
    return starEclipticLon(11.3080, 33.0943, time)
}

// Converts J2000 ICRS equatorial coordinates (RA in hours, Dec in degrees) to
// ecliptic longitude in degrees, without mutating any global state.
private fun starEclipticLon(raHours: Double, decDeg: Double, time: Time): Double {
    val ra = raHours * (PI / 12.0)
    val dec = decDeg * (PI / 180.0)
    val cosD = cos(dec)
    return equatorialToEcliptic(Vector(cosD * cos(ra), cosD * sin(ra), sin(dec), time)).elon
}

fun meanApogee(time: Time): Double {
    val t = time.tt / 36525.0
    // https://ftp.space.dtu.dk/pub/DTU10/DTU10_TIDEMODEL/SOFTWARE/test_perth3.f#:~:text=lunar%20perigee
    val meanPerigee = ((-1.249172e-5 * t - 1.032e-2) * t + 4069.0137287) * t + 83.3532465
    return (meanPerigee + 180).mod(360.0)
}

fun meanAscendingNode(time: Time): Double {
    // Interpolate the true ascending node between the nearest bracketing Moon node crossings.
    // At an ascending crossing the Moon's longitude equals the ascending node longitude.
    // At a descending crossing the ascending node longitude = Moon's longitude − 180°.
    // Using both crossing kinds halves the interval (~13.6 days) for better accuracy.
    var prevLon = Double.NaN
    var prevTt = Double.NaN
    moonNodesAfter(time.addDays(-16.0)).forEach { event ->
        val moonLon = eclipticGeoMoon(event.time).lon
        val nodeLon =
            if (event.kind == NodeEventKind.Ascending)
                moonLon
            else
                (moonLon - 180.0).mod(360.0)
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

private val abjadMap =
    mapOf(
        1 to "ا", 2 to "ب", 3 to "ج", 4 to "د", 5 to "ه", 6 to "و", 7 to "ز", 8 to "ح", 9 to "ط",
        10 to "ی", 20 to "ک", 30 to "ل", 40 to "م", 50 to "ن", 60 to "س", 70 to "ع", 80 to "ف",
        90 to "ص", 100 to "ق", 200 to "ر", 300 to "ش", 400 to "ت", 500 to "ث", 600 to "خ", 700 to "ذ",
        800 to "ض", 900 to "ظ", 1000 to "غ", 1000_000 to "غ غ",
    ).entries.reversed()

fun toAbjad(number: Int): String {
    if (number == 0) return "۰" // It is like this though https://imgur.com/a/0eMBO2c
    var n = number
    return buildString {
        abjadMap.forEach { [value, letter] ->
            while (n >= value) {
                append(letter)
                n -= value
            }
        }
    }
}

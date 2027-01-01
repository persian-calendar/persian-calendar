package com.byagowi.persiancalendar.ui.about

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES10
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.view.InputDevice
import android.view.RoundedCorner
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.cutoutPath
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.waterfall
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toSvg
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.getSystemService
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.device_information
import com.byagowi.persiancalendar.shared.generated.resources.help
import com.byagowi.persiancalendar.shared.generated.resources.print
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.ShareActionButton
import com.byagowi.persiancalendar.ui.icons.material.filled.androidIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.motorcycleIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.printIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.settingsIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.sportsEsportsIcon
import com.byagowi.persiancalendar.ui.icons.material.outlined.mobileInfoOutlinedIcon
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.showUnsupportedActionToast
import kotlinx.html.body
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.html
import kotlinx.html.meta
import kotlinx.html.script
import kotlinx.html.stream.createHTML
import kotlinx.html.style
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.unsafe
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

@Composable
fun SharedTransitionScope.DeviceInformationScreen(
    modifier: Modifier = Modifier,
    navigateUp: () -> Unit,
) {
    val scrollBehavior = exitUntilCollapsedScrollBehavior()
    Column(modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) {
        val context = LocalContext.current
        val primaryColor = MaterialTheme.colorScheme.primary
        val activity = LocalActivity.current
        val insets =
            listOf(
                "captionBar" to WindowInsets.captionBar,
                "displayCutout" to WindowInsets.displayCutout,
                "ime" to WindowInsets.ime,
                "mandatorySystemGestures" to WindowInsets.mandatorySystemGestures,
                "navigationBars" to WindowInsets.navigationBars,
                "statusBars" to WindowInsets.statusBars,
                "systemBars" to WindowInsets.systemBars,
                "systemGestures" to WindowInsets.systemGestures,
                "tappableElement" to WindowInsets.tappableElement,
                "waterfall" to WindowInsets.waterfall,
                "safeDrawing" to WindowInsets.safeDrawing,
                "safeGestures" to WindowInsets.safeGestures,
                "safeContent" to WindowInsets.safeContent,
            ).joinToString("\n") {
                if (it.second.toString().startsWith(it.first)) {
                    "${it.second}"
                } else {
                    "${it.first}: ${it.second}"
                }
            } + "\ncutoutPath: " + WindowInsets.cutoutPath?.toSvg(false)
        val items =
            remember(primaryColor) {
                createItemsList(
                    activity ?: return@remember emptyList(),
                    primaryColor,
                    insets,
                    Runtime.getRuntime() ?: return@remember emptyList(),
                )
            }
        val shareFacilitator =
            ShareFacilitator.create(stringResource(Res.string.device_information))
        LargeTopAppBar(
            scrollBehavior = scrollBehavior,
            title = { Text(stringResource(Res.string.device_information)) },
            colors = appTopAppBarColors(),
            navigationIcon = { NavigationNavigateUpIcon(navigateUp) },
            actions = {
                ShareActionButton {
                    shareFacilitator.shareTextFile(
                        generateHtmlReport(items),
                        "device.html",
                        "text/html",
                    )
                }
                AppIconButton(
                    icon = printIcon,
                    title = stringResource(Res.string.print),
                ) { shareFacilitator.openHtmlInBrowser(generateHtmlReport(items)) }
                AppIconButton(
                    icon = sportsEsportsIcon,
                    title = "Game",
                ) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_MAIN)
                                .setClassName(
                                    "com.android.systemui", "com.android.systemui.egg.MLandActivity",
                                ).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure(logException).onFailure { showUnsupportedActionToast(context) }
                }
            },
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            ScreenSurface {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    contentPadding =
                        WindowInsets.safeDrawing
                            .only(
                                sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ).asPaddingValues(),
                ) {
                    item {
                        Box(
                            Modifier
                                .padding(top = 16.dp)
                                .semantics(mergeDescendants = true) { hideFromAccessibility() }
                                .clearAndSetSemantics {},
                        ) { OverviewTopBar(Modifier.padding(horizontal = 16.dp)) }
                    }
                    itemsIndexed(items) { i, item ->
                        if (i > 0)
                            HorizontalDivider(
                                Modifier.padding(horizontal = 20.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = .5f),
                            )
                        Column(Modifier.padding(vertical = 4.dp, horizontal = 24.dp)) {
                            Text(item.title, fontWeight = FontWeight.Bold)
                            Row {
                                SelectionContainer {
                                    when (val content = item.content) {
                                        is AnnotatedString -> Text(content)
                                        else -> Text(content.toString())
                                    }
                                }
                                Spacer(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                )
                                Text(item.version)
                            }
                        }
                    }
                }
                ScrollShadow(listState)
            }
        }
    }
}

private fun sdkNumber(): String {
    return if (Build.VERSION.SDK_INT >= 36) {
        val minor = Build.getMinorSdkVersion(Build.VERSION.SDK_INT_FULL)
        val major = Build.VERSION.SDK_INT
        if (minor > 0) "$major.$minor" else major.toString()
    } else {
        Build.VERSION.SDK_INT.toString()
    }
}

@Composable
private fun OverviewTopBar(modifier: Modifier = Modifier) {
    var showScheduleDialog by rememberSaveable { mutableStateOf(false) }
    if (showScheduleDialog) ScheduleAlarm { showScheduleDialog = false }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        val keyItems =
            remember {
                listOf(
                    Triple(androidIcon, Build.VERSION.RELEASE) { showScheduleDialog = true },
                    Triple(
                        settingsIcon,
                        "API " + sdkNumber(),
                    ) { showScheduleDialog = true },
                    Triple(motorcycleIcon, Build.SUPPORTED_ABIS[0]) {
                        showScheduleDialog = true
                    },
                    Triple(mobileInfoOutlinedIcon, Build.MODEL) {
                        showScheduleDialog = true
                    },
                )
            }
        var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
        keyItems.forEachIndexed { i, [icon, title, action] ->
            val clickHandler = createEasterEggClickHandler(action)
            NavigationRailItem(
                selected = i == selectedIndex,
                onClick = {
                    selectedIndex = i
                    clickHandler()
                },
                label = { Text(title) },
                icon = {
                    Icon(
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                        imageVector = icon,
                        contentDescription = stringResource(Res.string.help),
                    )
                },
            )
        }
    }
}

// https://stackoverflow.com/a/52557989
// fun <T> T.circularRevealFromMiddle() where T : View?, T : CircularRevealWidget {
//     post {
//         val viewWidth = width
//         val viewHeight = height
//         val diagonal = hypot(viewWidth.toDouble(), viewHeight.toDouble()).toInt()
//         AnimatorSet().also {
//             it.playTogether(
//                 CircularRevealCompat.createCircularReveal(
//                     this, viewWidth / 2f, viewHeight / 2f, 10f, diagonal / 2f
//                 ),
//                 ObjectAnimator.ofArgb(
//                     this,
//                     CircularRevealWidget.CircularRevealScrimColorProperty.CIRCULAR_REVEAL_SCRIM_COLOR,
//                     Color.GRAY, Color.TRANSPARENT
//                 )
//             )
//             it.duration = resources.getInteger(android.R.integer.config_longAnimTime).toLong()
//         }.start()
//     }
// }

// @Language("AGSL")
// private const val demoRuntimeShader = """
// // This is a SkSl/AGSL flavor shader only usable in Android 13, see also:
// // * https://shaders.skia.org/?id=de2a4d7d893a7251eb33129ddf9d76ea517901cec960db116a1bbd7832757c1f
// // * https://developer.android.com/about/versions/13/features#graphics
// // * https://cs.android.com/android/platform/superproject/+/master:external/skia/src/sksl/SkSLMain.cpp;l=275
//
// uniform float iTime;
// uniform vec2 iResolution;
//
// // Source: @notargs https://twitter.com/notargs/status/1250468645030858753
// half4 main(vec2 fragCoord) {
//     vec3 d = .5 - fragCoord.xy1 / iResolution.y, p = vec3(0), o;
//     for (int i = 0; i < 32; ++i) {
//         o = p;
//         o.z -= iTime * 9.;
//         float a = o.z * .1;
//         o.xy *= mat2(cos(a), sin(a), -sin(a), cos(a));
//         p += (.1 - length(cos(o.xy) + sin(o.yz))) * d;
//     }
//     return ((sin(p) + vec3(2, 5, 12)) / length(p)).xyz1;
// }
// """

// class CheckerBoard(context: Context) : View(context) {
//     private val checkerBoard = createCheckerRoundedBoard(40f, 8f, Color.parseColor("#100A0A0A"))
//     // private val startTime = System.nanoTime()
//     // private val shader by lazy(LazyThreadSafetyMode.NONE) {
//     //     runCatching {
//     //         if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@runCatching null
//     //         RuntimeShader(demoRuntimeShader).also {
//     //             val width = context.resources?.displayMetrics?.widthPixels?.toFloat() ?: 800f
//     //             val height = context.resources?.displayMetrics?.heightPixels?.toFloat() ?: 800f
//     //             it.setFloatUniform("iResolution", width, height)
//     //         }
//     //     }.onFailure(logException).getOrNull().debugAssertNotNull
//     // }
//     // private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
//     //     if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//     //         it.shader = shader
//     //     }
//     // }
//
//     override fun onDraw(canvas: Canvas) {
//         // if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//         //     shader?.setFloatUniform("iTime", (System.nanoTime() - startTime) / 1e9f)
//         //     canvas.drawPaint(shaderPaint)
//         //     invalidate()
//         // } else
//         canvas.drawPaint(checkerBoard)
//     }
// }

// https://stackoverflow.com/a/58471997
// @Suppress("SameParameterValue")
// private fun createCheckerRoundedBoard(
//     tileSize: Float, r: Float, @ColorInt color: Int
// ) = Paint(Paint.ANTI_ALIAS_FLAG).also { paint ->
//     val tileSize2x = tileSize.toInt() * 2
//     val fill = Paint(Paint.ANTI_ALIAS_FLAG).also {
//         it.style = Paint.Style.FILL
//         it.color = color
//     }
//     val bitmap = createBitmap(tileSize2x, tileSize2x).applyCanvas {
//         drawRoundRect(0f, 0f, tileSize, tileSize, r, r, fill)
//         drawRoundRect(tileSize, tileSize, tileSize * 2f, tileSize * 2f, r, r, fill)
//     }
//     paint.shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
// }

// https://stackoverflow.com/a/68822715
// instead android.text.format.Formatter.formatShortFileSize() to control its locale
private fun humanReadableByteCountBin(bytes: Long): String =
    when {
        bytes >= 1 shl 30 -> "%.1f GB".format(Locale.ENGLISH, bytes.toDouble() / (1 shl 30))
        bytes >= 1 shl 20 -> "%.1f MB".format(Locale.ENGLISH, bytes.toDouble() / (1 shl 20))
        bytes >= 1 shl 10 -> "%.0f kB".format(Locale.ENGLISH, bytes.toDouble() / (1 shl 10))
        else -> "$bytes bytes"
    }

private data class Item(val title: String, val content: CharSequence?, val version: String = "")

@Suppress("PrivateApi")
private fun getSystemProperty(key: String?): String? {
    return runCatching {
        Class
            .forName("android.os.SystemProperties")
            .getDeclaredMethod("get", String::class.java)
            .invoke(null, key) as? String
    }.getOrNull()
}

@Suppress("PrivateApi")
fun isMiuiOptimizationDisabled(): Boolean {
    val sysProp = getSystemProperty("persist.sys.miui_optimization")
    return sysProp == "0" || sysProp == "false" || runCatching {
        Class
            .forName("android.miui.AppOpsUtils")
            .getDeclaredMethod("isXOptMode")
            .invoke(null) as? Boolean
    }.getOrNull() ?: false
}

private fun createItemsList(
    activity: Activity,
    primaryColor: Color,
    insets: String,
    runtime: Runtime,
) = listOf(
    Item(
        "CPU Instructions Sets",
        buildString {
            append(Build.SUPPORTED_ABIS.joinToString(", "))
            if (BuildConfig.DEVELOPMENT)
                runCatching {
                    appendLine()
                    append("Kernel architecture: ")
                    append(
                        runtime
                            .exec(
                                arrayOf("uname", "-m"),
                            )?.inputStream
                            ?.bufferedReader()
                            ?.readText()
                            .orEmpty()
                            .trim(),
                    )
                }.getOrNull().debugAssertNotNull
            System.getProperty("os.arch", null)?.let {
                appendLine()
                append("os.arch: $it")
            }
        },
    ),
    Item(
        "Android Version",
        listOfNotNull(
            Build.VERSION.RELEASE + " (${Build.VERSION.CODENAME})",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val value = Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY
                if (value != Build.VERSION.RELEASE) "Release or preview display: $value" else null
            } else {
                null
            },
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val value = Build.VERSION.RELEASE_OR_CODENAME
                if (value != Build.VERSION.RELEASE) "Release or codename: $value" else null
            } else {
                null
            },
            runCatching {
                val semPlatformIntField =
                    Build.VERSION::class.java.getDeclaredField("SEM_PLATFORM_INT")
                val version = semPlatformIntField.getInt(null) - 90000
                val oneUiVersion =
                    when {
                        version < 0 -> 1.0
                        else -> ((version / 10000).toString() + "." + version % 10000 / 100).toDouble()
                    }
                if (version < 1.0) "Samsung eXperience" else "One UI version: $oneUiVersion"
            }.getOrNull(),
            "Incremental: " + Build.VERSION.INCREMENTAL,
            run {
                val miuiVersion =
                    getSystemProperty("ro.miui.ui.version.name")?.takeIf {
                        it.isNotEmpty()
                    } ?: return@run null
                val displayVersion =
                    Build.VERSION.INCREMENTAL
                        .substringBefore('.')
                        .trimStart('V')
                        .toIntOrNull()
                "MIUI Version: $miuiVersion ($displayVersion) (optimization: ${isMiuiOptimizationDisabled()})"
            },
        ).joinToString("\n"),
        sdkNumber(),
    ),
    Item("OS Version", System.getProperty("os.version", null).orEmpty()),
    Item("Model", Build.MODEL),
    Item("Product", Build.PRODUCT),
    Item(
        "Screen Resolution",
        activity.windowManager?.let {
            "%d*%d pixels".format(
                Locale.ENGLISH,
                activity.resources?.displayMetrics?.widthPixels ?: 0,
                activity.resources?.displayMetrics?.heightPixels ?: 0,
            )
        },
        "%.1fHz".format(
            Locale.ENGLISH,
            ActivityCompat.getDisplayOrDefault(activity).refreshRate,
        ),
    ),
    Item(
        "DPI",
        "${activity.resources?.displayMetrics?.densityDpi}, xdpi: ${activity.resources?.displayMetrics?.xdpi}, ydpi: ${activity.resources?.displayMetrics?.ydpi}",
    ),
    Item("Available Processors", runtime.availableProcessors().toString()),
    Item("Industrial Design Name", Build.DEVICE),
    Item("Manufacturer", Build.MANUFACTURER),
    Item("Brand", Build.BRAND),
    Item("Android Id", Build.ID),
    Item("Board", Build.BOARD),
    Item("Radio Firmware Version", Build.getRadioVersion()),
    Item("Build User", Build.USER),
    Item("Host", Build.HOST),
    Item("Boot Loader", Build.BOOTLOADER),
    Item("Tags", Build.TAGS),
    Item("Hardware", Build.HARDWARE),
    Item("Type", Build.TYPE),
    Item("Display", Build.DISPLAY),
    Item("Device Fingerprints", Build.FINGERPRINT),
    Item(
        "RAM (Activity Manager)",
        buildString {
            val activityManager = activity.getSystemService<ActivityManager>()
            val memoryInfo =
                ActivityManager.MemoryInfo().also {
                    activityManager?.getMemoryInfo(it)
                }
            appendLine(
                listOf(
                    "Available Memory" to memoryInfo.availMem,
                    "Total Memory" to memoryInfo.totalMem,
                    "Threshold" to memoryInfo.threshold,
                ).let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                        it + ("Free Memory" to memoryInfo.freeMem)
                    } else {
                        it
                    }
                }.joinToString("\n") { [title, bytes] ->
                    title + ": " + humanReadableByteCountBin(bytes)
                },
            )
            appendLine("Is Low Memory: ${memoryInfo.lowMemory}")
            append("Is Low Ram Device: ${activityManager?.isLowRamDevice}")
        },
    ),
    Item(
        "RAM (Runtime)",
        listOf(
            "Free Memory" to runtime.freeMemory(),
            "Max Memory" to runtime.maxMemory(),
            "Total Memory" to runtime.totalMemory(),
        ).joinToString("\n") { [title, bytes] ->
            title + ": " + humanReadableByteCountBin(bytes)
        },
    ),
    Item(
        "Battery",
        activity
            .getSystemService<BatteryManager>()
            ?.let {
                listOf("Charging: ${it.isCharging}") +
                    listOf(
                        "Capacity" to BatteryManager.BATTERY_PROPERTY_CAPACITY,
                        "Charge Counter" to BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER,
                        "Current Avg" to BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE,
                        "Current Now" to BatteryManager.BATTERY_PROPERTY_CURRENT_NOW,
                        "Energy Counter" to BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER,
                    ).map { [title: String, id: Int] -> "$title: ${it.getLongProperty(id)}" }
            }?.joinToString("\n"),
    ),
    Item("App Standby Bucket", appStandbyStatus(activity)),
    Item("Display Metrics",
        activity.resources
            ?.displayMetrics
            ?.toString()
            .orEmpty()
    ),
    Item(
        "Display Cutout",
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            run {
                val cutout =
                    activity.window
                        ?.decorView
                        ?.rootWindowInsets
                        ?.displayCutout ?: return@run "None"
                listOf(
                    "Safe Inset Top" to cutout.safeInsetTop,
                    "Safe Inset Right" to cutout.safeInsetRight,
                    "Safe Inset Bottom" to cutout.safeInsetBottom,
                    "Safe Inset Left" to cutout.safeInsetLeft,
                    "Rects" to cutout.boundingRects.joinToString(","),
                ).joinToString("\n") { [key, detail] -> "$key: $detail" }
            }
        else
            "None",
    ),
    Item("Insets", insets),
    Item(
        "Display Rounded Corners",
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            run {
                val insets = activity.window?.decorView?.rootWindowInsets ?: return@run "None"
                listOf(
                    "Top Left Corner" to RoundedCorner.POSITION_TOP_LEFT,
                    "Top Right Corner" to RoundedCorner.POSITION_TOP_RIGHT,
                    "Bottom Right Corner" to RoundedCorner.POSITION_BOTTOM_RIGHT,
                    "Bottom Left Corner" to RoundedCorner.POSITION_BOTTOM_LEFT,
                ).joinToString("\n") { [title, id] ->
                    val corner = insets.getRoundedCorner(id) ?: return@joinToString "$title: null"
                    "$title: radius=${corner.radius} center=${corner.center}"
                }
            }
        else
            "None",
    ),
    Item(
        "Display Features",
        run {
            val configuration = activity.resources.configuration
            listOfNotNull(
                "Is Screen Round" to configuration.isScreenRound,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) "Is Screen HDR" to configuration.isScreenHdr else null,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) "Is Screen Wide Color Gamut" to configuration.isScreenWideColorGamut else null,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "Is Night Mode Active" to configuration.isNightModeActive else null,
            ).joinToString("\n") { [title, enabled] -> "$title: $enabled" }
        },
    ),
    Item("Resources Configuration", activity.resources.configuration.toString()),
    Item(
        "Install Source of ${activity.packageName}",
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.packageManager?.getInstallSourceInfo(activity.packageName)?.run {
                    """
                    |Initiating Package Name: $initiatingPackageName
                    |Installing Package Name: $installingPackageName
                    |Originating Package Name: $originatingPackageName
                    |Initiating Package Signing Info: $initiatingPackageSigningInfo
                    |Installer Package Name: ${
                        @Suppress("DEPRECATION") activity.packageManager
                            ?.getInstallerPackageName(
                                activity.packageName,
                            ).orEmpty()
                    }
                    """.trimMargin("|").trim()
                }
            } else {
                @Suppress("DEPRECATION") run {
                    activity.packageManager?.getInstallerPackageName(activity.packageName).orEmpty()
                }
            }
        }.onFailure(logException).getOrNull(),
    ),
    Item(
        "Sensors",
        activity
            .getSystemService<SensorManager>()
            ?.getSensorList(Sensor.TYPE_ALL)
            ?.joinToString("\n"),
    ),
    Item(
        "Input Device",
        InputDevice
            .getDeviceIds()
            ?.map(InputDevice::getDevice)
            .orEmpty()
            .joinToString(),
    ),
    Item(
        "System Features", activity.packageManager?.systemAvailableFeatures?.joinToString("\n"),
    ),
) + (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    listOf(
        Item(
            "Is Cross Window Blur Enabled",
            activity.window
                ?.windowManager
                ?.isCrossWindowBlurEnabled
                .toString(),
        ),
    )
else
    emptyList()) + (runCatching {
    // Quick kung fu to create a gl context, https://stackoverflow.com/a/27092070
    val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    val versions = IntArray(2)
    EGL14.eglInitialize(display, versions, 0, versions, 1)
    val configAttr =
        intArrayOf(
            EGL14.EGL_COLOR_BUFFER_TYPE,
            EGL14.EGL_RGB_BUFFER,
            EGL14.EGL_LEVEL,
            0,
            EGL14.EGL_RENDERABLE_TYPE,
            EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE,
            EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_NONE,
        )
    val configs = arrayOfNulls<EGLConfig?>(1)
    val configsCount = IntArray(1)
    EGL14.eglChooseConfig(display, configAttr, 0, configs, 0, 1, configsCount, 0)
    if (configsCount[0] != 0) {
        val surf =
            EGL14.eglCreatePbufferSurface(
                display,
                configs[0],
                intArrayOf(EGL14.EGL_WIDTH, 64, EGL14.EGL_HEIGHT, 64, EGL14.EGL_NONE),
                0,
            )
        EGL14.eglMakeCurrent(
            display, surf, surf,
            EGL14.eglCreateContext(
                display,
                configs[0],
                EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
                0,
            ),
        )
    }
    listOf(
        Item(
            "OpenGL",
            (listOf(
                "GL_VERSION" to GLES20.GL_VERSION,
                "GL_RENDERER" to GLES20.GL_RENDERER,
                "GL_VENDOR" to GLES20.GL_VENDOR,
            ).map { [title: String, id: Int] -> "$title: ${GLES20.glGetString(id)}" } +
                listOf(
                    "GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS" to GLES20.GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS,
                    "GL_MAX_CUBE_MAP_TEXTURE_SIZE" to GLES20.GL_MAX_CUBE_MAP_TEXTURE_SIZE,
                    "GL_MAX_FRAGMENT_UNIFORM_VECTORS" to GLES20.GL_MAX_FRAGMENT_UNIFORM_VECTORS,
                    "GL_MAX_RENDERBUFFER_SIZE" to GLES20.GL_MAX_RENDERBUFFER_SIZE,
                    "GL_MAX_TEXTURE_IMAGE_UNITS" to GLES20.GL_MAX_TEXTURE_IMAGE_UNITS,
                    "GL_MAX_TEXTURE_SIZE" to GLES20.GL_MAX_TEXTURE_SIZE,
                    "GL_MAX_VARYING_VECTORS" to GLES20.GL_MAX_VARYING_VECTORS,
                    "GL_MAX_VERTEX_ATTRIBS" to GLES20.GL_MAX_VERTEX_ATTRIBS,
                    "GL_MAX_VERTEX_TEXTURE_IMAGE_UNITS" to GLES20.GL_MAX_VERTEX_TEXTURE_IMAGE_UNITS,
                    "GL_MAX_VERTEX_UNIFORM_VECTORS" to GLES20.GL_MAX_VERTEX_UNIFORM_VECTORS,
                    "GL_MAX_VIEWPORT_DIMS" to GLES20.GL_MAX_VIEWPORT_DIMS,
                ).map { [title: String, id: Int] ->
                    val intBuffer = IntArray(1)
                    GLES10.glGetIntegerv(id, intBuffer, 0)
                    "$title: ${intBuffer[0]}"
                }
            ).joinToString("\n"),
        ),
        Item(
            "OpenGL Extensions",
            buildAnnotatedString {
                val extensions =
                    GLES20
                        .glGetString(GLES20.GL_EXTENSIONS)
                        ?.trim()
                        .orEmpty()
                        .split(" ")
                val regex = Regex("GL_([a-zA-Z]+)_(.+)")
                extensions.forEachIndexed { i, it ->
                    if (i != 0) appendLine()

                    if (!regex.matches(it))
                        append(it)
                    else
                        withLink(
                            LinkAnnotation.Url(
                                url =
                                    it.replace(
                                        regex,
                                        "https://www.khronos.org/registry/OpenGL/extensions/$1/$1_$2.txt",
                                    ),
                                styles =
                                    TextLinkStyles(
                                        SpanStyle(
                                            color = primaryColor,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    ),
                            ),
                        ) { append(it) }
                }
            },
        ),
    )
}.onFailure(logException).getOrDefault(emptyList()))

private fun generateHtmlReport(items: List<Item>) =
    createHTML().html {
        head {
            meta(charset = "utf8")
            style { unsafe { +"td { padding: .5em; border-top: 1px solid lightgray }" } }
        }
        body {
            h1 { +"Device Information" }
            table {
                thead {
                    tr {
                        th { +"Item" }
                        th { +"Value" }
                    }
                }
                tbody {
                    items.forEach {
                        tr {
                            th { +(it.title + if (it.version.isEmpty()) "" else " (${it.version})") }
                            th { +it.content.toString() }
                        }
                    }
                }
            }
            script { unsafe { +"print()" } }
        }
    }

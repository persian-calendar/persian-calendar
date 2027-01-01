package com.byagowi.persiancalendar.tv

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.byagowi.persiancalendar.entities.Jdn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import com.byagowi.persiancalendar.shared.R as SharedR

class TvActivity : ComponentActivity() {
    private lateinit var state: TvState

    override fun attachBaseContext(newBase: Context) {
        val localized = localizedContext(newBase)
        // Shared Compose strings read the process locale independently of Android resources.
        Locale.setDefault(localized.resources.configuration.locales[0])
        super.attachBaseContext(localized)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        state = TvState(this, savedInstanceState?.getStringArray("path"))
        if (savedInstanceState != null) {
            state.selected = Jdn(savedInstanceState.getLong("day", state.today.value))
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!state.prefs.getStringSet(PRAYER_ALERTS, null).isNullOrEmpty()) schedulePrayerAlerts(applicationContext)
                while (true) {
                    state.refresh()
                    delay(60_000L - state.now.mod(60_000L))
                }
            }
        }
        setContent { TvHome(state) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("day", state.selected.value)
        outState.putStringArray("path", state.path.map { it.name }.toTypedArray())
        super.onSaveInstanceState(outState)
    }
}

private val night =
    darkColorScheme(
        background = Color(0xff25262b), onBackground = Color(0xffe4e2e8),
        surface = Color(0xff121318), onSurface = Color(0xffe4e2e8),
        primary = Color(0xffb2c5ff), onPrimary = Color(0xff182e60),
        primaryContainer = Color(0xff404659), onPrimaryContainer = Color(0xffe0e5ff),
    )
private val day =
    lightColorScheme(
        background = Color(0xffe1e2eb), onBackground = Color(0xff171f32),
        surface = Color(0xfffbf8ff), onSurface = Color(0xff171f32),
        primary = Color(0xff215492), onPrimary = Color.White,
        primaryContainer = Color(0xffcddefb), onPrimaryContainer = Color(0xff102f61),
    )

@Composable
private fun TvHome(state: TvState) {
    val context = LocalContext.current
    val compass = remember { hasCompass(context) }
    val sections =
        remember {
            Destination.entries.filter { it != Destination.Compass || compass || hasLevel(context) }
        }
    val current = state.destination.takeIf { it in sections } ?: Destination.Calendar
    val rail = remember { FocusRequester() }
    val entry = remember(current) { FocusRequester() }
    val body = remember { FocusRequester() }
    var inBody by remember(current) { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    var inRail by remember { mutableStateOf(false) }
    BackHandler(enabled = !inRail) {
        if (!state.returnToSource()) rail.requestFocus()
    }
    val colors = if (state.dark) night else day
    val layoutDirection = if (state.persian) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(colorScheme = colors) {
            CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
                Row(
                    Modifier.fillMaxSize().background(colors.background).background(
                        Brush.linearGradient(listOf(colors.background, colors.onBackground.copy(alpha = .14f)))
                    ),
                ) {
                    Column(
                        Modifier
                            .width(96.dp)
                            .fillMaxHeight()
                            .background(colors.surface)
                            .onFocusChanged { inRail = it.hasFocus }
                            .focusGroup()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TvText(state.time(state.now), Modifier.padding(bottom = 6.dp))
                        sections.forEach { screen ->
                            val label = if (screen == Destination.Compass && !compass) SharedR.string.level else screen.title
                            val active = screen == current
                            Surface(
                                onClick = { if (active) body.requestFocus() else state.select(screen) },
                                modifier =
                                    (if (active) Modifier.focusRequester(rail) else Modifier)
                                        .semantics { selected = active },
                                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                                colors =
                                    ClickableSurfaceDefaults.colors(
                                        containerColor = Color.Transparent, contentColor = colors.onSurface,
                                        focusedContainerColor = colors.primary, focusedContentColor = colors.onPrimary,
                                    ),
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        Modifier
                                            .background(
                                                if (active) colors.primaryContainer else Color.Transparent, CircleShape,
                                            ).padding(horizontal = 16.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            screen.icon, null, Modifier.size(21.dp),
                                            tint = if (active) colors.onPrimaryContainer else LocalContentColor.current,
                                        )
                                    }
                                    Text(
                                        stringResource(label), fontSize = 12.sp, lineHeight = 16.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(14.dp)
                            .onFocusChanged { inBody = it.hasFocus }
                            .focusRequester(body)
                            .focusRestorer()
                            .focusGroup(),
                    ) {
                        holder.SaveableStateProvider(current.name) {
                            val last = rememberSaveable { mutableStateOf<Long?>(null) }
                            val restore =
                                remember {
                                    if (current == Destination.Settings && state.enteringLocationSettings) null else last
                                }
                            LaunchedEffect(current) {
                                // Lazy items request their saved focus during the first layout.
                                if (restore?.value != null) withFrameNanos {}
                                if (!inBody) entry.requestFocus()
                            }
                            CompositionLocalProvider(LocalTvFocus provides restore) {
                                when (current) {
                                    Destination.Calendar -> CalendarScreen(state, entry)
                                    Destination.Prayers -> PrayerScreen(state, entry)
                                    Destination.Converter -> ConverterScreen(state, entry)
                                    Destination.Astronomy -> AstronomyScreen(state, entry)
                                    Destination.Map -> MapScreen(state, entry)
                                    Destination.Compass -> CompassScreen(state, entry)
                                    Destination.Settings -> SettingsScreen(state, entry)
                                    Destination.About -> AboutScreen(state, entry)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

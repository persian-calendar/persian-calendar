package com.byagowi.persiancalendar.tv

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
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

private val night = darkColorScheme(
    background = Color(0xff11141c), onBackground = Color(0xffeceff9),
    surface = Color(0xff202532), onSurface = Color(0xffeceff9),
    primary = Color(0xffb3cdff), onPrimary = Color(0xff092959),
    primaryContainer = Color(0xff344f7b), onPrimaryContainer = Color(0xfff0f4ff),
)
private val day = lightColorScheme(
    background = Color(0xffe6edfa), onBackground = Color(0xff171f32),
    surface = Color(0xfff9faff), onSurface = Color(0xff171f32),
    primary = Color(0xff215492), onPrimary = Color.White,
    primaryContainer = Color(0xffcddefb), onPrimaryContainer = Color(0xff102f61),
)

@Composable
private fun TvHome(state: TvState) {
    val context = LocalContext.current
    val compass = remember { hasCompass(context) }
    val sections = remember {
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
                    Modifier.fillMaxSize().background(Brush.linearGradient(listOf(colors.background, colors.surface)))
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(
                        Modifier.width(144.dp).fillMaxHeight().onFocusChanged { inRail = it.hasFocus }
                            .focusGroup().verticalScroll(rememberScrollState()).padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(painterResource(R.mipmap.ic_launcher), stringResource(SharedR.string.app_name), Modifier.size(36.dp))
                            TvTitle(state.time(state.now))
                        }
                        sections.forEach { screen ->
                            val label = if (screen == Destination.Compass && !compass) SharedR.string.level else screen.title
                            val active = screen == current
                            TvAction(
                                text = stringResource(label),
                                modifier = if (active) Modifier.fillMaxWidth().focusRequester(rail) else Modifier.fillMaxWidth(),
                                selected = active,
                            ) {
                                if (active) body.requestFocus() else state.select(screen)
                            }
                        }
                    }
                    Box(
                        Modifier.weight(1f).fillMaxHeight().onFocusChanged { inBody = it.hasFocus }
                            .focusRequester(body).focusRestorer().focusGroup(),
                    ) {
                        holder.SaveableStateProvider(current.name) {
                            val last = rememberSaveable { mutableStateOf<Long?>(null) }
                            val restore = remember {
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

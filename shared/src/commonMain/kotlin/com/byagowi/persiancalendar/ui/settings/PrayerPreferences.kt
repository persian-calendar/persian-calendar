package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.asr_hanafi_juristic
import com.byagowi.persiancalendar.shared.generated.resources.high_latitudes_method
import com.byagowi.persiancalendar.shared.generated.resources.midnight
import com.byagowi.persiancalendar.shared.generated.resources.pray_methods
import com.byagowi.persiancalendar.shared.generated.resources.pray_methods_calculation
import com.byagowi.persiancalendar.shared.generated.resources.spaced_comma
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import io.github.persiancalendar.praytimes.MidnightMethod
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrayerPreferences(
    hasLocation: Boolean,
    highLatitude: Boolean,
    method: CalculationMethod,
    highLatitudes: HighLatitudesMethod,
    hanafi: Boolean,
    midnight: MidnightMethod?,
    onMethod: (CalculationMethod) -> Unit,
    onHighLatitudes: (HighLatitudesMethod) -> Unit,
    onHanafi: (Boolean) -> Unit,
    onMidnight: (MidnightMethod?) -> Unit,
    colors: SwitchColors = SwitchDefaults.colors(),
    content: @Composable () -> Unit = {},
) {
    AnimatedVisibility(hasLocation) {
        SettingsChoice(
            stringResource(Res.string.pray_methods), method,
            CalculationMethod.entries.associateWith { stringResource(it.titleStringRes) },
            dialogTitle = stringResource(Res.string.pray_methods_calculation), change = onMethod,
        )
    }
    AnimatedVisibility(hasLocation && highLatitude) {
        SettingsChoice(
            stringResource(Res.string.high_latitudes_method), highLatitudes,
            HighLatitudesMethod.entries.associateWith { stringResource(it.titleStringRes) },
            change = onHighLatitudes,
        )
    }
    AnimatedVisibility(hasLocation && !method.isJafari) {
        SettingsSwitchRow(
            stringResource(Res.string.asr_hanafi_juristic), null, hanafi, onHanafi, colors = colors,
        )
    }
    content()
    AnimatedVisibility(hasLocation) {
        val options =
            MidnightMethod.entries.filter { method.isJafari || !it.isJafariOnly }.associateWith { option ->
                @Suppress("SimplifiableCallChain")
                PrayTime.pairFromMidnightMethod(option).map { stringResource(it.stringRes) }.joinToString("–")
            }
        val default =
            stringResource(method.titleStringRes) + stringResource(Res.string.spaced_comma) +
                options[method.defaultMidnight].orEmpty()
        SettingsChoice(
            stringResource(Res.string.midnight), midnight?.takeIf { it in options },
            mapOf<MidnightMethod?, String>(null to default) + options, change = onMidnight,
        )
    }
}

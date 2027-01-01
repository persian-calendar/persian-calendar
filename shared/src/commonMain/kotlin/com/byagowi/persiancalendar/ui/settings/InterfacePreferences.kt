package com.byagowi.persiancalendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.enable_native_digits
import com.byagowi.persiancalendar.shared.generated.resources.language
import com.byagowi.persiancalendar.shared.generated.resources.native_digits
import com.byagowi.persiancalendar.shared.generated.resources.select_skin
import org.jetbrains.compose.resources.stringResource

@Composable
fun InterfacePreferences(
    themeName: String?,
    languageName: String?,
    persian: Boolean,
    englishMonths: Boolean,
    nativeDigits: Boolean,
    themeDialog: @Composable (() -> Unit) -> Unit,
    languageDialog: @Composable (() -> Unit) -> Unit,
    changeMonths: (Boolean) -> Unit,
    changeDigits: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showDigits: Boolean = true,
    openTheme: Boolean = false,
    themeModifier: Modifier = Modifier,
    colors: SwitchColors = SwitchDefaults.colors(),
    regionalOptions: @Composable () -> Unit = {},
) {
    Column(modifier) {
        Box(themeModifier) {
            SettingsClickable(
                title = stringResource(Res.string.select_skin),
                summary = themeName,
                defaultOpen = openTheme,
                dialog = themeDialog,
            )
        }
        SettingsClickable(
            title = stringResource(Res.string.language),
            summary = languageName,
            dialog = languageDialog,
        )
        AnimatedVisibility(persian) {
            SettingsSwitchRow(
                "ماه‌های میلادی با نام انگلیسی", "جون، جولای، آگوست، …",
                englishMonths, changeMonths, colors = colors,
            )
        }
        regionalOptions()
        AnimatedVisibility(showDigits) {
            SettingsSwitchRow(
                stringResource(Res.string.native_digits), stringResource(Res.string.enable_native_digits),
                nativeDigits, changeDigits, colors = colors,
            )
        }
    }
}

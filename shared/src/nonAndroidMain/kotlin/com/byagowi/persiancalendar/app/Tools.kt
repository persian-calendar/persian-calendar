package com.byagowi.persiancalendar.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.app_version
import com.byagowi.persiancalendar.shared.generated.resources.splash_icon
import com.byagowi.persiancalendar.shared.generated.resources.version
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.shared.generated.resources.web_platform
import com.byagowi.persiancalendar.shared.generated.resources.year_version
import com.byagowi.persiancalendar.ui.about.AboutHeader
import com.byagowi.persiancalendar.ui.about.AboutPage
import com.byagowi.persiancalendar.ui.about.FeedbackDialog
import com.byagowi.persiancalendar.ui.about.LicensesPage
import com.byagowi.persiancalendar.ui.about.PeriodicTableContent
import com.byagowi.persiancalendar.utils.supportedYearOfIranCalendar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun About(licenses: Boolean, buildCommit: String?, showLicenses: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    var periodicTable by remember { mutableStateOf(false) }
    if (periodicTable) PeriodicTableContent({ periodicTable = false })
    val uri = LocalUriHandler.current
    if (licenses) {
        Panel(Modifier.fillMaxSize()) {
            LicensesPage(if (isBrowser) "Wasm" else platformName) {
                var count by remember { mutableIntStateOf(0) }
                val click: () -> Unit = { if (++count % 10 == 0) periodicTable = true }
                click
            }
        }
        return
    }
    val subject = stringResource(Res.string.app_name)
    val platform = if (isBrowser) stringResource(Res.string.web_platform) else platformName
    val revision = if (buildCommit.isNullOrBlank()) "" else " • \u2066$buildCommit\u2069"
    AboutPage(
        showHelp = true,
        navigateToLicenses = showLicenses,
        header = { modifier ->
            AboutHeader(
                stringResource(Res.string.version, numeral.format(stringResource(Res.string.app_version), skipSeparators = true)) +
                    " • $platform$revision\n" +
                    stringResource(
                        Res.string.year_version, (supportedYearOfIranCalendar - 1).num(), supportedYearOfIranCalendar.num(),
                    ),
                modifier,
                versionContent = if (isBrowser) { version -> AppUpdateStatus(version) } else null,
            ) {
                val rotation by animateFloatAsState(taps * 360f)
                Image(painterResource(Res.drawable.splash_icon), stringResource(Res.string.app_name),
                    Modifier
                        .fillMaxSize()
                        .clickable {
                            if (++taps % 10 == 0) periodicTable = true
                        }.padding(50.dp)
                        .rotate(rotation))
            }
        },
        surface = { modifier, _, content -> Panel(modifier.fillMaxWidth()) { content() } },
        email = { dismiss ->
            FeedbackDialog(numeral, dismiss) { message ->
                uri.openUri("mailto:persian-calendar-admin@googlegroups.com?subject=" + encode(subject) + "&body=" + encode(message))
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        TextButton(
            onClick = { uri.openUri("https://github.com/persian-calendar/persian-calendar") },
            modifier = Modifier.padding(horizontal = 24.dp),
        ) { Text(stringResource(Res.string.view_source)) }
    }
}

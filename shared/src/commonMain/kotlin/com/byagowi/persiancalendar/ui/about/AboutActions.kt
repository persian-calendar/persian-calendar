package com.byagowi.persiancalendar.ui.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_developers
import com.byagowi.persiancalendar.shared.generated.resources.about_email_sum
import com.byagowi.persiancalendar.shared.generated.resources.about_license_sum
import com.byagowi.persiancalendar.shared.generated.resources.about_license_title
import com.byagowi.persiancalendar.shared.generated.resources.about_send_mail
import com.byagowi.persiancalendar.shared.generated.resources.licenses
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.icons.material.filled.androidIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.emailIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.folderIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.paletteIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.translateIcon
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

const val deviceInformationHeader = "===Device Information==="

private val deviceFields =
    listOf(
        "Manufacturer:", "Model:", "Android Version:", "App Version Code:", "Standby Bucket:",
    )

fun hasFeedbackMessage(message: String): Boolean {
    val text = message.trimStart()
    if (!text.startsWith(deviceInformationHeader)) return text.isNotEmpty()
    return text.lineSequence().any { line ->
        val content = line.trim()
        content.isNotEmpty() && content != deviceInformationHeader && deviceFields.none(content::startsWith)
    }
}

@Composable
fun AboutActions(
    navigateToLicenses: () -> Unit,
    isTalkBackEnabled: Boolean = false,
    emailDialog: @Composable (dismiss: () -> Unit) -> Unit,
) {
    // Licenses
    Text(
        stringResource(Res.string.licenses), style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp),
    )
    AboutScreenButton(
        icon = folderIcon,
        action = navigateToLicenses,
        title = Res.string.about_license_title,
        summary = Res.string.about_license_sum,
    )

    var showMore by remember { mutableStateOf(false) }
    AnimatedVisibility(!showMore) {
        TextButton(
            modifier =
                Modifier
                    .alpha(AppBlendAlpha)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            onClick = { showMore = true },
        ) { Text(stringResource(Res.string.more)) }
    }
    // Bug report
    AnimatedVisibility(showMore) {
        var showDialog by rememberSaveable { mutableStateOf(false) }
        AboutScreenButton(
            icon = emailIcon,
            action = { showDialog = true },
            title = Res.string.about_send_mail,
            summary = Res.string.about_email_sum,
        )
        if (showDialog) emailDialog { showDialog = false }
    }

    AnimatedVisibility(showMore) { Developers(isTalkBackEnabled) }
}

@Composable
private fun AboutScreenButton(
    icon: ImageVector,
    action: () -> Unit,
    title: StringResource,
    summary: StringResource,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clickable(onClick = action)
                .padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                .fillMaxWidth(),
    ) {
        Row {
            Icon(
                modifier = Modifier.size(with(LocalDensity.current) { 24.sp.toDp() }),
                imageVector = icon,
                contentDescription = null,
            )
            Column(Modifier.padding(start = 4.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(summary), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Developers(isTalkBackEnabled: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        var refreshToken by remember { mutableIntStateOf(0) }
        val shuffledDevelopers = remember(refreshToken) { developers.shuffled() }

        Text(
            stringResource(Res.string.about_developers),
            style = MaterialTheme.typography.bodyLarge,
            modifier =
                Modifier
                    .padding(start = 24.dp, end = 12.dp, top = 12.dp)
                    .then(
                        if (isTalkBackEnabled) Modifier else Modifier.clickable { ++refreshToken },
                    ),
        )
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Ltr,
            LocalMinimumInteractiveComponentSize provides 0.dp,
        ) {
            FlowRow(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                val uriHandler = LocalUriHandler.current
                shuffledDevelopers.forEach { [username, displayName, icon] ->
                    ElevatedFilterChip(
                        modifier = Modifier.padding(all = 4.dp),
                        onClick = {
                            if (username != null) uriHandler.openUri("https://github.com/$username")
                        },
                        label = { Text(displayName) },
                        selected = true,
                        colors = FilterChipDefaults.elevatedFilterChipColors(),
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = displayName,
                                modifier = Modifier.size(AssistChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
    }
}

private val developers: List<Triple<String?, String, ImageVector>> by lazy(LazyThreadSafetyMode.NONE) {
    listOf(
        listOf(
            null to "Iman Soltanian",
            "behdude" to "Behdad Pournader",
            "MehraraAbedi" to "Mehrara Abedi",
            "Arasteh" to "Mahmoud Arasteh",
            "MEHDIMYADI" to "Mehdi Dimyadi",
            null to "Seyed Hamed",
        ).map { Triple(it.first, it.second, paletteIcon) },
        listOf(
            "ebraminio" to "Ebrahim Byagowi",
            "hamidsafdari" to "Hamid Safdari",
            "behdad222" to "Behdad Abedi",
            "HrBDev" to "Hamidreza Bayat",
            "alirezaafkar" to "Alireza Afkar",
            "MEHDIMYADI" to "Mehdi Dimyadi",
            "runo280" to "Ruhollah Nosrati",
            "FtADev" to "Fatemeh Akhlaghi",
            "MasoodFallahpoor" to "Masood Fallahpoor",
            "beigirad" to "Farhad BeigiRad",
            "ilius" to "Saeed Rasooli",
            "IamRezaMousavi" to "Reza Mousavi",
            "roozbehp" to "Roozbeh Pournader",
            "MohammadHanifi" to "Mohammad Hanifi",
            "Developer-N" to "Mohsen Ahmadnia",
            "La-Volpe" to "Javad Arjmandi",
            "mehdisadeghi" to "Mehdi Sadeghi",
            "abbas-oveissi" to "Abbas Oveissi",
            "aysha319" to "Aysha Aminnejad",
            "Tenkei" to "Keivan Esbati",
            "mohamadhadibi" to "Mohammad Hadi",
            "alirezaivaz" to "Alireza Ivaz",
            "AminBakhtiyari" to "Amin Bakhtiyari",
            "SCR-IR" to "SCR-IR",
            "MMeshkiny" to "Mohsen Meshkini",
            "AryanAhadinia" to "Aryan Ahadinia",
            "shahabhm" to "Shahab Hosseini Moghaddam",
            "MohammadKashaniJabbari" to "Mohammad Kashani",
            "nullkit" to "Hamid Mahmoudi",
            "xmha97" to "Muhammadhussein Ammari",
            "ivadham" to "Ali Mahdavi",
            "omasouri" to "Omid Masouri",
            "mb-real" to "Mehdi Bahrami",
            "shhonarmandi" to "Mohsen Honarmandi",
            "Arazavi260353" to "Ardalan Razavi",
            "Mpartoa" to "Mehdi Hassanian",
            "hidp123" to "hidp123",
            "danialbehzadi" to "Danial Behzadi",
            "M-D-6" to "Mohammad Daemi",
            "ifarbod" to "iFarbod",
            "rzasharifi" to "RzaSharifi",
            "AmirApA" to "AMiR",
            "griffin0t03h" to "Sina Moradi",
            "Developer-N" to "Mohsen Ahmadnia",
            "MeHajHo3ein" to "Hossein Mirjani",
            "Amirroid" to "Amirreza Gholami",
            "SM2A" to "Seyed Mohammad Amin Atyabi",
            "adenoxi" to "Adel Noruzi",
        ).map { Triple(it.first, it.second, androidIcon) },
        listOf(
            "mehdy" to "Mehdy Khoshnoody",
            "yethrosh" to "Muhammad Shuaib",
            "TaherAzizi" to "Taher Azizi",
            "LordArma" to "Alireza Moayed Ahmadi",
            "Matjafari" to "Mahdieh Jafari",
            "raminjavadi" to "Ramin Javadi",
            "alborzjafari" to "Alborz Jafari",
            "Mg136" to "Mokhtar Garmehi",
            "alaaddinb" to "Alaaddin Biçici",
            "darafsh" to "Mohammad HeidarZadeh",
            "NP-Sagar-Dhakal" to "Sagar Dhakal",
            "szescxz" to "szescxz",
            "DannyRavi" to "Daniel Khosravi",
            "rzasharifi" to "RzaSharifi",
            "TamilNeram" to "Tamil Neram",
            "shhonarmandi" to "Mohsen Honarmandi",
            "bgo-eiu" to "bgo-eiu",
            "arifpedia" to "Arif Budiman",
        ).map { Triple(it.first, it.second, translateIcon) },
    ).flatten()
}

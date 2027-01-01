package com.byagowi.persiancalendar.ui.about

import android.os.Build
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.device_information
import com.byagowi.persiancalendar.shared.generated.resources.version
import com.byagowi.persiancalendar.shared.generated.resources.year_version
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.icons.material.outlined.mobileInfoOutlinedIcon
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import com.byagowi.persiancalendar.ui.touchExplorationEnabled
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeTop
import com.byagowi.persiancalendar.utils.supportedYearOfIranCalendar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.AboutScreen(
    hasIranEvents: Boolean,
    openNavigationRail: () -> Unit,
    navigateToDeviceInformation: () -> Unit,
    navigateToLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalCalendarText.current.language
    val isTalkBackEnabled = touchExplorationEnabled()
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = { Text(stringResource(Res.string.about)) },
                navigationIcon = {
                    NavigationOpenNavigationRailIcon(openNavigationRail)
                },
                actions = {
                    AppIconButton(
                        icon = mobileInfoOutlinedIcon,
                        title = stringResource(Res.string.device_information),
                        onClick = navigateToDeviceInformation,
                    )
                },
            )
        },
    ) { paddingValues ->
        AboutPage(
            showHelp = language.isUserAbleToReadPersian || hasIranEvents,
            navigateToLicenses = navigateToLicenses,
            header = { Header(it) },
            surface = { surfaceModifier, disable, content ->
                ScreenSurface(surfaceModifier, disableSharedContent = disable) { content() }
            },
            email = { EmailDialog(onDismissRequest = it) },
            modifier = Modifier.padding(top = paddingValues.calculateTopPadding()).clip(materialCornerExtraLargeTop()),
            bottomPadding = paddingValues.calculateBottomPadding(),
            isTalkBackEnabled = isTalkBackEnabled,
        )
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    val [language, numeral] = LocalCalendarText.current
    val mainCalendar = LocalCalendars.current.mainCalendar
    var showPeriodicTableDialog by rememberSaveable { mutableStateOf(false) }
    if (showPeriodicTableDialog) PeriodicTableDialog { showPeriodicTableDialog = false }
    val clickHandler = createEasterEggClickHandler { showPeriodicTableDialog = true }

    var logoAnimationAtEnd by remember { mutableStateOf(false) }
    var logoEffect by remember { mutableStateOf<RenderEffect?>(null) }
    LaunchedEffect(Unit) { logoAnimationAtEnd = !logoAnimationAtEnd }

    val effectsGenerator =
        remember {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                createIconRandomEffects()
            else
                null
        }

    val interactionSource = remember { MutableInteractionSource() }
    AboutHeader(
        version =
            buildString {
                val version =
                    // Don't use local numeral if version name is multi-parted (debug and nightly builds)
                    if ("-" in BuildConfig.VERSION_NAME)
                        BuildConfig.VERSION_NAME
                    else
                        numeral.format(BuildConfig.VERSION_NAME, skipSeparators = true)
                append(stringResource(Res.string.version, version))
                if (language.isUserAbleToReadPersian || mainCalendar == Calendar.SHAMSI) {
                    appendLine()
                    append(
                        stringResource(
                            Res.string.year_version,
                            numeral.format(supportedYearOfIranCalendar - 1),
                            numeral.format(supportedYearOfIranCalendar),
                        ),
                    )
                }
            },
        modifier = modifier.indication(interactionSource = interactionSource, indication = ripple()),
    ) {
        Box(
            Modifier.fillMaxSize().clickable(indication = null, interactionSource = interactionSource) {
                logoAnimationAtEnd = !logoAnimationAtEnd
                clickHandler()
                logoEffect = effectsGenerator?.invoke()
            },
        ) {
            val image =
                AnimatedImageVector.animatedVectorResource(R.drawable.splash_icon_animation)
            Image(
                modifier =
                    Modifier
                        .graphicsLayer { renderEffect = logoEffect }
                        .fillMaxSize(),
                painter = rememberAnimatedVectorPainter(image, logoAnimationAtEnd),
                contentDescription = stringResource(Res.string.app_name),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

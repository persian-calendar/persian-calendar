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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.BuildConfig
import com.byagowi.persiancalendar.R
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.global.eventsRepository
import com.byagowi.persiancalendar.global.isTalkBackEnabled
import com.byagowi.persiancalendar.global.language
import com.byagowi.persiancalendar.global.mainCalendar
import com.byagowi.persiancalendar.global.numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.device_information
import com.byagowi.persiancalendar.shared.generated.resources.version
import com.byagowi.persiancalendar.shared.generated.resources.year_version
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.common.NavigationOpenNavigationRailIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.icons.material.outlined.mobileInfoOutlinedIcon
import com.byagowi.persiancalendar.ui.theme.appTopAppBarColors
import com.byagowi.persiancalendar.ui.utils.materialCornerExtraLargeTop
import com.byagowi.persiancalendar.utils.supportedYearOfIranCalendar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.AboutScreen(
    openNavigationRail: () -> Unit,
    navigateToDeviceInformation: () -> Unit,
    navigateToLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.about)) },
                colors = appTopAppBarColors(),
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
        BoxWithConstraints(
            modifier = Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .clip(materialCornerExtraLargeTop()),
        ) {
            val maxHeight = this.maxHeight
            val scrollState = rememberScrollState()
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                Header(Modifier.offset { IntOffset(0, scrollState.value * 3 / 4) })
                val headerPx = with(LocalDensity.current) { headerSize.toPx() }
                val bottomPadding = paddingValues.calculateBottomPadding()
                ScreenSurface(
                    modifier = Modifier.defaultMinSize(
                        minHeight = (maxHeight - headerSize).coerceAtLeast(0.dp),
                    ),
                    disableSharedContent = remember {
                        derivedStateOf { scrollState.value > headerPx }
                    }.value,
                ) { AboutScreenContent(navigateToLicenses, bottomPadding) }
            }
            ScrollShadow(scrollState, skipTop = true)
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier) {
    var showPeriodicTableDialog by rememberSaveable { mutableStateOf(false) }
    if (showPeriodicTableDialog) PeriodicTableDialog { showPeriodicTableDialog = false }
    val clickHandler = createEasterEggClickHandler { showPeriodicTableDialog = true }

    var logoAnimationAtEnd by remember { mutableStateOf(false) }
    var logoEffect by remember { mutableStateOf<RenderEffect?>(null) }
    LaunchedEffect(Unit) { logoAnimationAtEnd = !logoAnimationAtEnd }

    val effectsGenerator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) createIconRandomEffects()
        else null
    }

    val interactionSource = remember { MutableInteractionSource() }
    AboutHeader(
        version = buildString {
            val version =
                // Don't use local numeral if version name is multi-parted (debug and nightly builds)
                if ("-" in BuildConfig.VERSION_NAME) BuildConfig.VERSION_NAME
                else numeral.format(BuildConfig.VERSION_NAME, skipSeparators = true)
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
                modifier = Modifier
                    .graphicsLayer { renderEffect = logoEffect }
                    .fillMaxSize(),
                painter = rememberAnimatedVectorPainter(image, logoAnimationAtEnd),
                contentDescription = stringResource(Res.string.app_name),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun AboutScreenContent(navigateToLicenses: () -> Unit, bottomPadding: Dp) {
    Column(
        Modifier.windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        ),
    ) {
        // Help
        if (language.isUserAbleToReadPersian || eventsRepository.iranHolidays || eventsRepository.iranOthers) {
            AboutHelp()
        } else Spacer(Modifier.height(20.dp))

        AboutActions(navigateToLicenses, isTalkBackEnabled) { dismiss -> EmailDialog(onDismissRequest = dismiss) }
        Spacer(Modifier.height(bottomPadding))
    }
}

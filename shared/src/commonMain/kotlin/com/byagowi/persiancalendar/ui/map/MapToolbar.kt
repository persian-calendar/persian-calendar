package com.byagowi.persiancalendar.ui.map

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.show_direct_path_label
import com.byagowi.persiancalendar.shared.generated.resources.show_globe_view_label
import com.byagowi.persiancalendar.shared.generated.resources.show_grid_label
import com.byagowi.persiancalendar.shared.generated.resources.show_location_label
import com.byagowi.persiancalendar.shared.generated.resources.show_my_location_label
import com.byagowi.persiancalendar.shared.generated.resources.show_night_mask_label
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled._3dRotationIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.grid3x3Icon
import com.byagowi.persiancalendar.ui.icons.material.filled.locationOnIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.myLocationIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.nightlightRoundIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.socialDistanceIcon
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

const val mapMenuHeight = 56

@Composable
fun MapToolbar(
    showGlobeView: Boolean,
    isDirectPathMode: Boolean,
    displayGrid: Boolean,
    displayLocation: Boolean,
    layers: Boolean,
    onGlobe: () -> Unit,
    onDirect: () -> Unit,
    onGrid: () -> Unit,
    onGps: () -> Unit,
    onMarker: () -> Unit,
    onLayers: () -> Unit,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier
                .alpha(.85f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .height(mapMenuHeight.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                content()
            }

            @Composable
            fun MenuItem(
                icon: ImageVector,
                titleRes: StringResource,
                modifier: Modifier = Modifier,
                isEnabled: Boolean = false,
                onClick: () -> Unit,
            ) {
                Box(modifier.weight(weight = 1f)) {
                    val tint by animateColorAsState(
                        targetValue =
                            if (isEnabled) {
                                MaterialTheme.colorScheme.inversePrimary
                            } else {
                                LocalContentColor.current
                            },
                    )
                    CompositionLocalProvider(LocalContentColor provides tint) {
                        AppIconButton(icon, title = stringResource(titleRes), onClick = onClick)
                    }
                }
            }

            MenuItem(
                icon = _3dRotationIcon,
                titleRes = Res.string.show_globe_view_label,
                isEnabled = showGlobeView,
            ) { onGlobe() }

            MenuItem(
                icon = socialDistanceIcon,
                titleRes = Res.string.show_direct_path_label,
                isEnabled = isDirectPathMode,
                modifier =
                    Modifier.alpha(
                        alpha =
                            animateFloatAsState(
                                targetValue = if (showGlobeView) .25f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ).value,
                    ),
            ) {
                if (!showGlobeView) onDirect()
            }

            MenuItem(
                icon = grid3x3Icon,
                titleRes = Res.string.show_grid_label,
                isEnabled = displayGrid,
            ) { onGrid() }

            MenuItem(
                icon = myLocationIcon,
                titleRes = Res.string.show_my_location_label,
            ) { onGps() }

            MenuItem(
                icon = locationOnIcon,
                titleRes = Res.string.show_location_label,
                isEnabled = displayLocation,
            ) {
                onMarker()
            }

            MenuItem(
                icon = nightlightRoundIcon,
                titleRes = Res.string.show_night_mask_label,
                isEnabled = layers,
            ) {
                onLayers()
            }
        }
    }
}

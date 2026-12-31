package com.byagowi.persiancalendar.ui.common

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_THREE_DOTS_MENU
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.more_options
import com.byagowi.persiancalendar.ui.icons.material.filled.moreVertIcon
import com.byagowi.persiancalendar.ui.utils.appBoundsTransform
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.ThreeDotsDropdownMenu(
    modifier: Modifier = Modifier,
    grouped: Boolean = false,
    content: @Composable ColumnScope.(onDismissRequest: () -> Unit) -> Unit,
) {
    OverflowMenu(
        modifier.sharedElement(
            sharedContentState = rememberSharedContentState(
                key = SHARED_CONTENT_KEY_THREE_DOTS_MENU,
            ),
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            boundsTransform = appBoundsTransform,
        ),
        grouped = grouped,
        content = content,
    )
}

@Composable
fun OverflowMenu(
    modifier: Modifier = Modifier,
    grouped: Boolean = false,
    content: @Composable ColumnScope.(onDismissRequest: () -> Unit) -> Unit,
) {
    Box(modifier) {
        var expanded by rememberSaveable { mutableStateOf(false) }
        run {
            val rotation by animateFloatAsState(
                targetValue = if (!expanded) 0f
                else if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                ),
            )
            AppIconButton(
                icon = moreVertIcon,
                title = stringResource(Res.string.more_options),
                modifier = Modifier.rotate(rotation),
            ) { expanded = !expanded }
        }
        AppDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            grouped = grouped,
            content = content,
        )
    }
}

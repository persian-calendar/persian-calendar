package com.byagowi.persiancalendar.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.byagowi.persiancalendar.SHARED_CONTENT_KEY_SHARE_BUTTON
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.share
import com.byagowi.persiancalendar.ui.icons.material.filled.shareIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShareActionButton(
    modifier: Modifier = Modifier,
    action: () -> Unit,
) {
    AppIconButton(
        icon = shareIcon,
        title = stringResource(Res.string.share),
        modifier = modifier.screenElement(SHARED_CONTENT_KEY_SHARE_BUTTON),
        onClick = action,
    )
}

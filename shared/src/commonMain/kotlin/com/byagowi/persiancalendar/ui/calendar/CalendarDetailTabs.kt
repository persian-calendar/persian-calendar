package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.times
import com.byagowi.persiancalendar.ui.theme.animateColor
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class DetailsTab(val title: StringResource) {
    Calendar(Res.string.calendar), Events(Res.string.events), Times(Res.string.times),
}

@Composable
fun CalendarDetailTabs(
    tabs: List<DetailsTab>,
    selectedTab: DetailsTab?,
    onSelectedTabChange: (DetailsTab?) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        val defaultColors = SegmentedButtonDefaults.colors()
        val colors =
            defaultColors.copy(
                inactiveContainerColor = animateColor(MaterialTheme.colorScheme.surfaceContainer).value,
                inactiveContentColor = animateColor(defaultColors.inactiveContentColor).value,
                activeContainerColor = animateColor(defaultColors.activeContainerColor).value,
                activeContentColor = animateColor(defaultColors.activeContentColor).value,
            )
        tabs.forEachIndexed { index, button ->
            SegmentedButton(
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
                onClick = {
                    onSelectedTabChange(if (selectedTab == button) null else button)
                },
                contentPadding = PaddingValues.Zero,
                colors = colors,
                border =
                    BorderStroke(
                        width = 1.dp,
                        color = animateColor(MaterialTheme.colorScheme.outlineVariant).value,
                    ),
                selected = selectedTab == button,
                icon = {},
                shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                label = {
                    Text(
                        text = stringResource(button.title),
                        modifier = Modifier.alpha(AppBlendAlpha),
                    )
                },
            )
        }
    }
}

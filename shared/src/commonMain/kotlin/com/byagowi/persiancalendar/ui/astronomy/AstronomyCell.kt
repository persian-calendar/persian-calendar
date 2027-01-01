package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec

@Composable
fun AstronomyCell(
    color: Color,
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .heightIn(max = 64.dp)
            .animateContentSize(appContentSizeAnimationSpec),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            modifier =
                Modifier
                    .background(
                        color = color,
                        shape = MaterialTheme.shapes.small,
                    ).align(alignment = Alignment.CenterVertically)
                    .padding(vertical = 4.dp, horizontal = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            fontSize =
                with(receiver = LocalDensity.current) {
                    MaterialTheme.typography.bodyMedium.fontSize
                        .toDp()
                        .coerceAtMost(18.dp)
                        .toSp()
                },
        )
        SelectionContainer {
            Text(
                value,
                style =
                    LocalTextStyle.current.copy(
                        lineHeight =
                            with(LocalDensity.current) {
                                LocalTextStyle.current.lineHeight
                                    .toDp()
                                    .coerceAtMost(28.dp)
                                    .toSp()
                            },
                    ),
                modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                maxLines = if (LocalDensity.current.fontScale > 1) 2 else 1,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    ),
            )
        }
    }
}

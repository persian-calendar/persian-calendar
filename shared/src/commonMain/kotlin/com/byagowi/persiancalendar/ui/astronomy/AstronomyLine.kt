package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec

@Composable
fun AstronomyLine(line: String) {
    AnimatedContent(targetState = line, transitionSpec = appCrossfadeSpec) {
        SelectionContainer {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                softWrap = false,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    ),
            )
        }
    }
}

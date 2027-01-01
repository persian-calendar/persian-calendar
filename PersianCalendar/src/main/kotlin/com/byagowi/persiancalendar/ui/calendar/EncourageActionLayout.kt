package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.ignore
import com.byagowi.persiancalendar.shared.generated.resources.settings
import com.byagowi.persiancalendar.ui.theme.animateColor
import org.jetbrains.compose.resources.stringResource

@Composable
fun ColumnScope.EncourageActionLayout(
    header: String,
    modifier: Modifier = Modifier,
    hideOnAccept: Boolean = true,
    acceptButton: String = stringResource(Res.string.settings),
    discardAction: () -> Unit = {},
    acceptAction: () -> Unit,
) {
    var shown by rememberSaveable { mutableStateOf(true) }
    AnimatedVisibility(modifier = modifier, visible = shown) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .semantics { this.isTraversalGroup = true },
        ) {
            Text(
                header,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier =
                    Modifier
                        .sizeIn(maxWidth = 400.dp)
                        .align(Alignment.CenterHorizontally),
            ) {
                OutlinedButton(
                    onClick = {
                        discardAction()
                        shown = false
                    },
                    Modifier.weight(1f),
                ) { Text(stringResource(Res.string.ignore), textAlign = TextAlign.Center) }
                Spacer(Modifier.width(8.dp))
                val defaultButtonColors = ButtonDefaults.buttonColors()
                Button(
                    onClick = {
                        if (hideOnAccept) shown = false
                        acceptAction()
                    },
                    Modifier.weight(1f),
                    colors =
                        defaultButtonColors.copy(
                            containerColor = animateColor(defaultButtonColors.containerColor).value,
                            contentColor = animateColor(defaultButtonColors.contentColor).value,
                            disabledContainerColor = animateColor(defaultButtonColors.disabledContainerColor).value,
                            disabledContentColor = animateColor(defaultButtonColors.disabledContentColor).value,
                        ),
                ) { Text(acceptButton, textAlign = TextAlign.Center) }
            }
        }
    }
}

package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.persiancalendar.calculator.eval
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun calculate(expression: String): String? =
    runCatching {
        val normalized =
            buildString {
                for (c in expression) {
                    append(
                        when (c) {
                            '×' -> '*'
                            '÷' -> '/'
                            '−' -> '-'
                            '٫' -> '.'
                            '٪' -> '%'
                            else -> c.digitToIntOrNull()?.digitToChar() ?: c
                        },
                    )
                }
            }
        eval(normalized)
    }.getOrNull()

@Composable
internal fun Calculator(state: TvState) {
    var expression by rememberSaveable { mutableStateOf("") }
    val result by produceState<String?>(null, expression) {
        val input = expression
        value = withContext(Dispatchers.Default) { calculate(input) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TvText(
                    if (expression.isBlank())
                        "0"
                    else
                        result?.let(state::format)
                            ?: stringResource(R.string.tools_invalid_expression),
                )
            }
        }
        Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TvInput(
                stringResource(R.string.tools_expression), expression, { expression = it },
                Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvAction(stringResource(R.string.tools_erase)) { expression = expression.dropLast(1) }
                TvAction(stringResource(R.string.tools_clear)) { expression = "" }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                listOf("789÷(d", "456×)h", "123−^m", "0.%+ s").forEach { keys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        keys.forEach { key ->
                            val label = if (key == ' ') stringResource(R.string.tools_space) else state.format(key)
                            TvAction(label, Modifier.weight(1f)) { expression += key }
                        }
                    }
                }
            }
        }
    }
}

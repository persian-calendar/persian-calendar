package com.byagowi.persiancalendar.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.persiancalendar.qr.Qr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.byagowi.persiancalendar.shared.R as SharedR

@Composable
internal fun QrCode() {
    var text by rememberSaveable { mutableStateOf("https://example.com") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.weight(1f).height(300.dp), contentAlignment = Alignment.Center) {
                if (text.isNotEmpty()) key(text) { QrPreview(text) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TvInput(stringResource(R.string.tools_qr_text), text, { text = it }, Modifier.fillMaxWidth())
                TvAction(stringResource(R.string.tools_clear)) { text = "" }
            }
        }
    }
}

@Composable
private fun QrPreview(text: String) {
    val symbol by produceState<Qr?>(null) {
        value = withContext(Dispatchers.Default) { Qr(text) }
    }
    val qr = symbol ?: return
    if (qr.size == 0) {
        TvText(stringResource(SharedR.string.qr_input_too_long))
        return
    }
    val description = stringResource(SharedR.string.qr_code)
    Canvas(Modifier.size(300.dp).background(Color.White).semantics { contentDescription = description }) {
        // Integer modules and a four-module quiet zone keep edges sharp on TV panels.
        val cell = size.minDimension.toInt() / (qr.size + 8)
        val left = (size.width.toInt() - qr.size * cell) / 2
        val top = (size.height.toInt() - qr.size * cell) / 2
        val module = Size(cell.toFloat(), cell.toFloat())
        repeat(qr.size) { y ->
            repeat(qr.size) { x ->
                if (qr[x, y])
                    drawRect(
                        Color.Black, Offset((left + x * cell).toFloat(), (top + y * cell).toFloat()), module,
                    )
            }
        }
    }
}

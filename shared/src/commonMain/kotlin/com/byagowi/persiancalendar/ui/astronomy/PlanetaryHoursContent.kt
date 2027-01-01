package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.ui.common.AppDialog

@Composable
fun PlanetaryHoursContent(
    title: String,
    rows: List<PlanetaryHourRow>,
    format: (Double) -> String,
    modifier: Modifier = Modifier,
    emptyMessage: String? = null,
    onDismissRequest: () -> Unit,
) {
    AppDialog(onDismissRequest = onDismissRequest, modifier = modifier) {
        Text(
            title,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        )
        if (rows.isEmpty() && emptyMessage != null) Text(emptyMessage)
        PlanetaryHoursTable(rows, format)
    }
}

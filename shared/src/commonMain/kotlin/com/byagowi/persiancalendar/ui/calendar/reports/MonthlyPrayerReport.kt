package com.byagowi.persiancalendar.ui.calendar.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.byagowi.persiancalendar.entities.Calendar
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.entities.PrayTime
import com.byagowi.persiancalendar.entities.hourOf
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.shared.generated.resources.month_pray_times
import com.byagowi.persiancalendar.shared.generated.resources.print
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.arrowBackIcon
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.praytimes.PrayTimes
import org.jetbrains.compose.resources.stringResource

class MonthlyPrayerReport(
    calendar: Calendar,
    date: AbstractDate,
    isJafari: Boolean,
    private val numeral: Numeral,
    private val calculate: (Jdn) -> PrayTimes,
    private val format: (Double) -> String,
) {
    val columns = PrayTime.allTimes(isJafari)
    val days =
        List(calendar.getMonthLength(date.year, date.month)) {
            Jdn(calendar, date.year, date.month, it + 1)
        }

    fun row(index: Int): List<String> {
        val times = calculate(days[index])
        return listOf(numeral.format(index + 1)) + columns.map { format(times.hourOf(it)) }
    }
}

@Composable
fun PrayerReportDialog(
    report: MonthlyPrayerReport,
    month: String,
    close: () -> Unit,
    printReport: (() -> Unit)? = null,
    select: (Jdn) -> Unit,
) {
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconButton(arrowBackIcon, stringResource(Res.string.close), onClick = close)
                    Text(stringResource(Res.string.month_pray_times) + " " + month, Modifier.weight(1f))
                    if (printReport != null)
                        TextButton(onClick = printReport) {
                            Text(stringResource(Res.string.print))
                        }
                }
                PrayerTable(report, select)
            }
        }
    }
}

@Composable
private fun PrayerTable(report: MonthlyPrayerReport, select: (Jdn) -> Unit) {
    val labels = listOf(stringResource(Res.string.day)) + report.columns.map { stringResource(it.stringRes) }

    @Composable
    fun TimesRow(values: List<String>, modifier: Modifier = Modifier) {
        Row(modifier.padding(vertical = 6.dp)) {
            values.forEach { Text(it, Modifier.width(84.dp), textAlign = TextAlign.Center) }
        }
    }
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        TimesRow(labels)
        LazyColumn {
            items(report.days.size) { index ->
                val values = remember(report, index) { report.row(index) }
                TimesRow(values, Modifier.clickable { select(report.days[index]) })
            }
        }
    }
}

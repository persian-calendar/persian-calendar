package com.byagowi.persiancalendar.ui.calendar.reports

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.byagowi.persiancalendar.appSettings
import com.byagowi.persiancalendar.entities.Clock
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Language
import com.byagowi.persiancalendar.entities.toGregorianCalendar
import com.byagowi.persiancalendar.shared.ShareFacilitator
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.calendar
import com.byagowi.persiancalendar.shared.generated.resources.day
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.LocalCalendars
import com.byagowi.persiancalendar.ui.utils.isRtl
import com.byagowi.persiancalendar.utils.calculatePrayTimes
import com.byagowi.persiancalendar.utils.monthName
import com.byagowi.persiancalendar.utils.stringResId
import com.byagowi.persiancalendar.utils.titleStringRes
import io.github.persiancalendar.calendar.AbstractDate
import io.github.persiancalendar.praytimes.CalculationMethod
import kotlinx.coroutines.launch
import kotlinx.html.body
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.html
import kotlinx.html.meta
import kotlinx.html.script
import kotlinx.html.stream.createHTML
import kotlinx.html.style
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.tfoot
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.unsafe
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun MonthPrayerTimes(date: AbstractDate, close: () -> Unit, select: (Jdn) -> Unit) {
    val calendarText = LocalCalendarText.current
    val [language, numeral] = calendarText
    val mainCalendar = LocalCalendars.current.mainCalendar
    val settings = LocalContext.current.appSettings.prayerSettings
    val [coordinates, cityName] = LocalContext.current.appSettings.location
    val location = coordinates ?: return
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val share = ShareFacilitator.create(stringResource(Res.string.calendar))
    val report =
        MonthlyPrayerReport(
            mainCalendar, date, settings.method.isJafari, numeral,
            calculate = { location.calculatePrayTimes(settings, it.toGregorianCalendar()) },
            format = { Clock(it).toBasicFormatString(numeral) },
        )
    val title =
        listOfNotNull(
            cityName, language.my.format(date.monthName(calendarText), numeral.format(date.year)),
        ).joinToString(calendarText.spacedComma)
    PrayerReportDialog(report, title, close, printReport = {
        scope.launch {
            share.openHtmlInBrowser(prayTimeHtmlReport(resources, title, report, settings.method, language))
        }
    }, select = select)
}

private suspend fun prayTimeHtmlReport(
    resources: Resources, title: String, report: MonthlyPrayerReport,
    calculationMethod: CalculationMethod, language: Language,
): String {
    val calculationMethodString =
        if (calculationMethod != language.preferredCalculationMethod) {
            getString(calculationMethod.titleStringRes)
        } else {
            null
        }
    val dayString = getString(Res.string.day)
    return createHTML().html {
        attributes["lang"] = language.language
        attributes["dir"] = if (resources.isRtl(language)) "rtl" else "ltr"
        head {
            meta(charset = "utf8")
            style {
                unsafe {
                    val css =
                        """
                        body { font-family: system-ui }
                        th, td { padding: 0 .5em; text-align: center }
                        td { border-top: 1px solid lightgray; font-size: 95% }
                        h1 { text-align: center; font-size: 110% }
                        table { margin: 0 auto; }
                        """.trimIndent()
                    +css
                }
            }
        }
        body {
            h1 { +title }
            table {
                thead {
                    tr {
                        th { +dayString }
                        report.columns.forEach { th { +resources.getString(it.stringResId) } }
                    }
                }
                tbody {
                    report.days.indices.forEach { index ->
                        val values = report.row(index)
                        tr {
                            th { +values.first() }
                            values.drop(1).forEach { value -> td { +value } }
                        }
                    }
                }
                if (calculationMethodString != null)
                    tfoot {
                        tr {
                            td {
                                colSpan = (report.columns.size + 1).toString()
                                +calculationMethodString
                            }
                        }
                    }
            }
            script { unsafe { +"print()" } }
        }
    }
}

package com.byagowi.persiancalendar.ui.about

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_no_client
import com.byagowi.persiancalendar.shared.generated.resources.about_send_mail
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.ui.LocalCalendarText
import org.jetbrains.compose.resources.stringResource

@Composable
fun EmailDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val numeral = LocalCalendarText.current.numeral
    val context = LocalContext.current
    val subject = stringResource(Res.string.app_name)
    val chooserTitle = stringResource(Res.string.about_send_mail)
    val noClientTitle = stringResource(Res.string.about_no_client)
    FeedbackDialog(numeral, onDismissRequest, modifier) { message ->
        launchEmailIntent(context, subject, message, chooserTitle, noClientTitle)
    }
}

@Composable
fun EnableInDeviceCalendar(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    FilledTonalButton(
        modifier = modifier.fillMaxWidth(.7f),
        onClick = { uriHandler.openUri("https://support.google.com/calendar/answer/13748345?hl=fa") },
    ) {
        Text(
            text = "راهنمای فعال‌سازی رویدادهای بیشتر از تقویم دستگاه",
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(9.sp, LocalTextStyle.current.fontSize),
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
internal fun EmailDialogPreview() = EmailDialog {}

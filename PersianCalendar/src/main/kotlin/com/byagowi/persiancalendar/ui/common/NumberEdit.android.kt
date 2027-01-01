package com.byagowi.persiancalendar.ui.common

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.incorrect_date
import com.byagowi.persiancalendar.ui.LocalCalendarText
import org.jetbrains.compose.resources.stringResource

@Composable
fun NumberEdit(
    initialValue: Int,
    isValid: (Int) -> Boolean,
    dismissNumberEdit: () -> Unit,
    pendingConfirms: SnapshotStateList<() -> Unit>,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
) {
    val numeral = LocalCalendarText.current.numeral
    NumberEdit(
        numeral, initialValue, isValid, dismissNumberEdit, pendingConfirms, modifier, onValueChange,
    )
}

@Composable
fun NumberEditEffects(inError: Boolean, clearFocus: () -> Unit) {
    @Suppress("UseBackHandlerInsteadOfPredictiveBackHandler")
    BackHandler { clearFocus() }
    val context = LocalContext.current
    val incorrectDateTitle by rememberUpdatedState(stringResource(Res.string.incorrect_date))
    LaunchedEffect(inError) {
        if (inError) Toast.makeText(context, incorrectDateTitle, Toast.LENGTH_SHORT)?.show()
    }
}

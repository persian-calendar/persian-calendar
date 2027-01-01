package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.close
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.ui.common.AppIconButton
import com.byagowi.persiancalendar.ui.icons.material.filled.closeIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalendarSearchBar(
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    LaunchedEffect(textFieldState.text.isNotEmpty()) {
        if (textFieldState.text.isEmpty() && searchBarState.currentValue == SearchBarValue.Expanded) {
            searchBarState.animateToCollapsed()
        } else if (textFieldState.text.isNotEmpty() && searchBarState.currentValue == SearchBarValue.Collapsed) {
            searchBarState.animateToExpanded()
        }
    }

    val inputField = @Composable {
        SearchBarDefaults.InputField(
            modifier = modifier,
            onSearch = {},
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            placeholder = { Text(stringResource(Res.string.search_in_events)) },
            trailingIcon = {
                AppIconButton(closeIcon, stringResource(Res.string.close), onClick = onClose)
            },
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        modifier =
            Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ).padding(horizontal = 16.dp, vertical = 6.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .height(54.dp),
    )

    ExpandedFullScreenSearchBar(state = searchBarState, inputField = inputField) { content() }
}

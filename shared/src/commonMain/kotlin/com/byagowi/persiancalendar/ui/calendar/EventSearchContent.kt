package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.search_in_events
import com.byagowi.persiancalendar.ui.calendar.CalendarSearchBar
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

fun createSearchRegex(searchTerm: String): Regex =
    Regex("\\b" + Regex.escape(searchTerm), RegexOption.IGNORE_CASE)

@Composable
fun <T> EventSearchContent(
    requestFocus: Boolean,
    events: List<T>,
    titleOf: (T) -> String,
    aliasOf: (T) -> String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    direction: (String) -> LayoutDirection? = { null },
    onSelect: (T) -> Unit,
    personalResults: @Composable (String) -> List<T>,
) {
    val coroutineScope = rememberCoroutineScope()
    val textFieldState = rememberTextFieldState()
    val searchTerm = textFieldState.text.toString()
    val personal = personalResults(searchTerm)
    val items =
        remember(searchTerm, personal, events) {
            if (searchTerm.isBlank()) return@remember emptyList()
            val regex = createSearchRegex(searchTerm)
            personal +
                events
                    .asSequence()
                    .filter {
                        regex.containsMatchIn(titleOf(it)) || aliasOf(it)?.let(regex::containsMatchIn) == true
                    }.take(50)
                    .toList()
        }

    val search = stringResource(Res.string.search_in_events)
    val searchBarState = rememberSearchBarState()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestFocus) { if (requestFocus) focusRequester.requestFocus() }
    CalendarSearchBar(
        textFieldState, searchBarState, Modifier.focusRequester(focusRequester).semantics { contentDescription = search },
        onClose = {
            coroutineScope.launch {
                searchBarState.animateToCollapsed()
                onClose()
            }
        },
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Box(modifier) {
                val lazyListState = rememberLazyListState()
                LazyColumn(
                    state = lazyListState,
                    contentPadding =
                        WindowInsets.safeDrawing
                            .only(
                                sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ).asPaddingValues(),
                ) {
                    items(items) {
                        Box(
                            Modifier
                                .clickable {
                                    coroutineScope.launch { searchBarState.animateToCollapsed() }
                                    onClose()
                                    onSelect(it)
                                }.fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = titleOf(it),
                                transitionSpec = appCrossfadeSpec,
                            ) { title ->
                                val titleDirection =
                                    direction(title) ?: LocalLayoutDirection.current
                                CompositionLocalProvider(LocalLayoutDirection provides titleDirection) {
                                    Text(
                                        title,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                    )
                                }
                            }
                        }
                    }
                }
                ScrollShadow(lazyListState)
            }
        }
    }
}

package com.byagowi.persiancalendar.ui.settings.interfacecalendar

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.EventKeys
import com.byagowi.persiancalendar.generated.EventSource
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.accept
import com.byagowi.persiancalendar.shared.generated.resources.afghanistan
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.events
import com.byagowi.persiancalendar.shared.generated.resources.holiday
import com.byagowi.persiancalendar.shared.generated.resources.other_holidays
import com.byagowi.persiancalendar.shared.generated.resources.spaced_comma
import com.byagowi.persiancalendar.shared.generated.resources.view_source
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.highlightItem
import org.jetbrains.compose.resources.stringResource

@Composable
fun EventTypesDialog(
    initial: Set<String>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    destinationItem: String? = null,
    nepal: Boolean = false,
    afghanistan: Boolean = false,
    afghanistanFirst: Boolean = afghanistan,
    iranTitle: String? = null,
    labels: Map<String, String> = emptyMap(),
    save: (Set<String>) -> Unit,
) {
    val enabledTypes = rememberSaveable { initial.toMutableStateList() }
    val spacedComma = stringResource(Res.string.spaced_comma)
    AppDialog(
        title = { Text(stringResource(Res.string.events)) },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismissRequest()
                    save(enabledTypes.toSet())
                },
            ) { Text(stringResource(Res.string.accept)) }
        },
        modifier = modifier,
        onDismissRequest = onDismissRequest,
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            LocalLayoutDirection provides
                when {
                    nepal -> LayoutDirection.Ltr
                    labels.isNotEmpty() -> LocalLayoutDirection.current
                    else -> LayoutDirection.Rtl
                },
        ) {
            if (!nepal) {
                @Composable
                fun Iran() {
                    CountryEvents(
                        sourceLink = EventSource.Iran.link,
                        holidaysTitle =
                            labels[EventKeys.IRAN_HOLIDAYS_KEY] ?: "تعطیلات رسمی تنظیم‌شدهٔ مرکز تقویم دانشگاه تهران" +
                                run {
                                    if (!afghanistan && EventKeys.IRAN_HOLIDAYS_KEY in enabledTypes) {
                                        spacedComma + "پیش‌فرض برنامه"
                                    } else {
                                        ""
                                    }
                                },
                        nonHolidaysTitle = labels[EventKeys.IRAN_OTHERS_KEY] ?: "مناسبت‌های تقویم رسمی تنظیم‌شدهٔ دانشگاه تهران",
                        enabledTypes = enabledTypes,
                        holidaysKey = EventKeys.IRAN_HOLIDAYS_KEY,
                        nonHolidaysKey = EventKeys.IRAN_OTHERS_KEY,
                        destinationItem = destinationItem,
                        title = iranTitle ?: "مناسبت‌های رسمی تنظیم‌شدهٔ مرکز تقویم دانشگاه تهران",
                    )
                }

                @Composable
                fun Afghanistan() {
                    CountryEvents(
                        sourceLink = EventSource.Afghanistan.link,
                        holidaysTitle = labels[EventKeys.AFGHANISTAN_HOLIDAYS_KEY] ?: "رخصتی‌های افغانستان",
                        nonHolidaysTitle = labels[EventKeys.AFGHANISTAN_OTHERS_KEY] ?: "سایر مناسبت‌های افغانستان",
                        enabledTypes = enabledTypes,
                        holidaysKey = EventKeys.AFGHANISTAN_HOLIDAYS_KEY,
                        nonHolidaysKey = EventKeys.AFGHANISTAN_OTHERS_KEY,
                        destinationItem = destinationItem,
                        title = stringResource(Res.string.afghanistan),
                    )
                }

                @Composable
                fun International() {
                    ItemCheckBox(
                        label = labels[EventKeys.INTERNATIONAL_KEY] ?: "بین‌المللی",
                        enabledTypes = enabledTypes,
                        key = EventKeys.INTERNATIONAL_KEY,
                        destinationItem = destinationItem,
                    )
                }

                if (afghanistanFirst) {
                    Afghanistan()
                    International()
                    Iran()
                } else {
                    Iran()
                    Afghanistan()
                    Box(
                        Modifier.defaultMinSize(minHeight = HolidaysSettingsItemHeight.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            stringResource(Res.string.other_holidays),
                            modifier =
                                Modifier
                                    .padding(horizontal = SettingsHorizontalPaddingItem.dp)
                                    .semantics { this.hideFromAccessibility() },
                        )
                    }
                    if (!afghanistan)
                        ItemCheckBox(
                            label = labels[EventKeys.IRAN_ANCIENT_KEY] ?: "مناسبت‌های ایران باستان",
                            enabledTypes = enabledTypes,
                            key = EventKeys.IRAN_ANCIENT_KEY,
                            destinationItem = destinationItem,
                        )
                    International()
                }
            } else {
                CountryEvents(
                    sourceLink = EventSource.Nepal.link,
                    holidaysTitle = stringResource(Res.string.holiday),
                    nonHolidaysTitle = stringResource(Res.string.other_holidays),
                    enabledTypes = enabledTypes,
                    holidaysKey = EventKeys.NEPAL_HOLIDAYS_KEY,
                    nonHolidaysKey = EventKeys.NEPAL_OTHERS_KEY,
                    destinationItem = destinationItem,
                    title = "नेपाल",
                )
            }
        }
    }
}

@Composable
private fun CountryEvents(
    sourceLink: String,
    holidaysTitle: String,
    nonHolidaysTitle: String,
    enabledTypes: SnapshotStateList<String>,
    holidaysKey: String,
    nonHolidaysKey: String,
    destinationItem: String?,
    title: String,
    modifier: Modifier = Modifier,
    // This is only not enabled in UI test, in real deployment the a11y service doesn't see the first row
    hideTheFirstRowFromAccessibility: Boolean = true,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(
                    if (hideTheFirstRowFromAccessibility) {
                        Modifier
                            .semantics(mergeDescendants = true) { this.hideFromAccessibility() }
                            .clearAndSetSemantics {}
                    } else {
                        Modifier
                    },
                ).clickable {
                    if (holidaysKey in enabledTypes && nonHolidaysKey in enabledTypes) {
                        enabledTypes -= holidaysKey
                        enabledTypes -= nonHolidaysKey
                    } else {
                        if (holidaysKey !in enabledTypes) enabledTypes += holidaysKey
                        if (nonHolidaysKey !in enabledTypes) enabledTypes += nonHolidaysKey
                    }
                }.defaultMinSize(minHeight = HolidaysSettingsItemHeight.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TriStateCheckbox(
                state =
                    when {
                        holidaysKey in enabledTypes && nonHolidaysKey in enabledTypes -> ToggleableState.On

                        holidaysKey in enabledTypes || nonHolidaysKey in enabledTypes -> ToggleableState.Indeterminate

                        else -> ToggleableState.Off
                    },
                onClick = null,
                modifier = Modifier.padding(start = SettingsHorizontalPaddingItem.dp),
            )
            Spacer(Modifier.width(HolidaysHorizontalPaddingItem.dp))
            Text(
                buildAnnotatedString {
                    append(title)
                    append(stringResource(Res.string.spaced_comma))
                    withLink(
                        link =
                            LinkAnnotation.Url(
                                url = sourceLink,
                                styles =
                                    TextLinkStyles(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.primary,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    ),
                            ),
                    ) { append(stringResource(Res.string.view_source)) }
                },
            )
        }
        listOf(
            holidaysTitle to holidaysKey,
            nonHolidaysTitle to nonHolidaysKey,
        ).forEach { [title, key] ->
            ItemCheckBox(
                label = title,
                enabledTypes = enabledTypes,
                key = key,
                destinationItem = destinationItem,
            )
        }
    }
}

@Composable
private fun ItemCheckBox(
    label: String,
    enabledTypes: SnapshotStateList<String>,
    key: String,
    destinationItem: String?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .highlightItem(destinationItem == key)
            .toggleable(value = key in enabledTypes, role = Role.Checkbox) {
                if (it) enabledTypes += key else enabledTypes -= key
            }.defaultMinSize(minHeight = HolidaysSettingsItemHeight.dp)
            .padding(
                start = SettingsHorizontalPaddingItem.dp,
                end = HolidaysHorizontalPaddingItem.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(HolidaysSettingsItemHeight.dp))
        Checkbox(key in enabledTypes, onCheckedChange = null)
        Spacer(Modifier.width(HolidaysHorizontalPaddingItem.dp))
        Crossfade(targetState = label) { Text(it) }
    }
}

private const val HolidaysSettingsItemHeight = 40
private const val HolidaysHorizontalPaddingItem = 16

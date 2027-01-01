package com.byagowi.persiancalendar.ui.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.generated.credits
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.icons.material.filled.infoIcon
import com.byagowi.persiancalendar.ui.icons.material.filled.motorcycleIcon
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec

@Composable
fun LicenseList(listState: LazyListState = rememberLazyListState()) {
    val sections =
        remember {
            credits.replace("\r\n", "\n").split("\n----\n").map {
                val lines = it.trim().lines()
                val parts = lines.first().split(" - ")
                Triple(parts[0], parts.getOrNull(1), lines.drop(1).joinToString("\n").trim())
            }
        }
    var expandedItem by rememberSaveable { mutableIntStateOf(-1) }
    val expandArrowSizeModifier = Modifier.size(with(LocalDensity.current) { 24.sp.toDp() })
    LazyColumn(
        state = listState,
        contentPadding =
            WindowInsets.safeDrawing
                .only(
                    sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                ).asPaddingValues(),
    ) {
        itemsIndexed(sections) { i, [title, license, text] ->
            if (i > 0)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp, end = 88.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = .5f),
                )
            val verticalPadding by animateDpAsState(
                if (expandedItem == i) 6.dp else 4.dp,
                animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            )
            Column(
                modifier =
                    Modifier
                        .toggleable(i == expandedItem) {
                            expandedItem = if (it) i else -1
                        }.padding(
                            start = 16.dp,
                            end = 88.dp,
                            top = verticalPadding + if (i == 0) 12.dp else 0.dp,
                            bottom = verticalPadding,
                        ).fillMaxWidth()
                        .animateContentSize(appContentSizeAnimationSpec),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ExpandArrow(
                        isExpanded = expandedItem == i,
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = null,
                        isLineStart = true,
                        modifier = expandArrowSizeModifier,
                    )
                    Text(
                        title,
                        modifier = Modifier.align(alignment = Alignment.CenterVertically),
                        maxLines = 1,
                        autoSize =
                            TextAutoSize.StepBased(
                                minFontSize = 11.sp,
                                maxFontSize = LocalTextStyle.current.fontSize,
                            ),
                    )
                    if (license != null)
                        Text(
                            // Maybe linkify them just like https://stackoverflow.com/q/66130513
                            //  Linkify.addLinks(it, Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES)
                            license,
                            maxLines = 1,
                            modifier =
                                Modifier
                                    .background(
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.shapes.extraSmall,
                                    ).align(alignment = Alignment.CenterVertically)
                                    .padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                }
                AnimatedVisibility(visible = expandedItem == i) {
                    SelectionContainer { Text(text) }
                }
            }
        }
    }
}

// Each item needs its own remembered click handler.
@Suppress("ComposableLambdaParameterNaming")
@Composable
fun LicenseSidebar(
    platform: String,
    modifier: Modifier = Modifier,
    clickHandler: @Composable () -> (() -> Unit),
) {
    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    WideNavigationRail(
        modifier,
        windowInsets = WindowInsets(),
        colors = WideNavigationRailDefaults.colors(containerColor = Color.Transparent),
        contentPadding = PaddingValues.Zero,
    ) {
        listOf("GPLv3", KotlinVersion.CURRENT.toString(), platform).forEachIndexed { i, title ->
            val click = clickHandler()
            WideNavigationRailItem(
                railExpanded = false, selected = selectedItem == i,
                onClick = {
                    selectedItem = i
                    click()
                },
                icon = {
                    when (i) {
                        0 -> Icon(imageVector = infoIcon, contentDescription = "License")
                        1 -> Text("Kotlin", style = MaterialTheme.typography.bodySmall)
                        else -> Icon(imageVector = motorcycleIcon, contentDescription = platform)
                    }
                },
                label = { Text(title) },
            )
        }
    }
}

package com.byagowi.persiancalendar.ui.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.generated.faq
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.app_name
import com.byagowi.persiancalendar.shared.generated.resources.help
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.shared.generated.resources.version
import com.byagowi.persiancalendar.ui.common.ExpandArrow
import com.byagowi.persiancalendar.ui.icons.MaterialIconDimension
import com.byagowi.persiancalendar.ui.icons.material.filled.helpIcon
import com.byagowi.persiancalendar.ui.utils.appContentSizeAnimationSpec
import org.jetbrains.compose.resources.stringResource

val headerSize = 250.dp

@Composable
fun AboutHeader(
    version: String,
    modifier: Modifier = Modifier,
    versionContent: (@Composable (@Composable () -> Unit) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(modifier.height(headerSize).fillMaxWidth()) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxSize()
                .then(
                    if (versionContent == null) Modifier.padding(horizontal = MaterialIconDimension.dp)
                    else Modifier.padding(start = 16.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column {
                Text(
                    stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = LocalContentColor.current,
                )
                val versionText: @Composable () -> Unit = {
                    Text(
                        version,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalContentColor.current,
                    )
                }
                if (versionContent == null) versionText() else versionContent(versionText)
            }
        }
        Box(
            Modifier
                .weight(1f)
                .semantics { hideFromAccessibility() },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { content() }
        }
    }
}

@Composable
fun AboutHelp() {
    Row(modifier = Modifier.padding(top = 24.dp, start = 20.dp)) {
        Icon(
            modifier = Modifier.size(with(LocalDensity.current) { 24.sp.toDp() }),
            imageVector = helpIcon,
            contentDescription = stringResource(Res.string.help),
        )
        Column(Modifier.padding(start = 4.dp)) {
            Text(
                stringResource(Res.string.help), style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HelpItems()
    }
}

@Composable
private fun HelpItems() {
    val sections =
        remember {
            val faq = (faq as? String?).orEmpty() // weird but happens…
            faq.split(Regex("^={4}$", RegexOption.MULTILINE)).map { it.trim().lines() }.map { lines ->
                val title = lines.first()
                val body = lines.drop(1).joinToString("\n").trim()
                title to body
            }
        }
    Column {
        var expandedItem by rememberSaveable { mutableIntStateOf(-1) }
        val expandArrowSizeModifier = Modifier.size(with(LocalDensity.current) { 24.sp.toDp() })
        sections.forEachIndexed { i, [title, body] ->
            Column(
                modifier =
                    Modifier
                        .toggleable(expandedItem == i) {
                            expandedItem = if (it) i else -1
                        }.padding(
                            horizontal = 4.dp,
                            vertical =
                                animateDpAsState(
                                    if (expandedItem == i) 6.dp else 4.dp,
                                    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
                                ).value,
                        ).fillMaxWidth()
                        .animateContentSize(appContentSizeAnimationSpec),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    ExpandArrow(
                        isExpanded = expandedItem == i,
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = stringResource(Res.string.more),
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
                }
                AnimatedVisibility(visible = expandedItem == i) {
                    SelectionContainer { Text(body, Modifier.padding(horizontal = 16.dp)) }
                }
            }
        }
    }
}

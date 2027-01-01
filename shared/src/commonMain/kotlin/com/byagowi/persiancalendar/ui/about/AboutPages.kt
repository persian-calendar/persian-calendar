package com.byagowi.persiancalendar.ui.about

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_email_sum
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.continue_button
import com.byagowi.persiancalendar.ui.common.AppDialog
import com.byagowi.persiancalendar.ui.common.BaseAppDialog
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.common.appTransformable
import org.jetbrains.compose.resources.stringResource
import kotlin.math.min

@Composable
fun AboutPage(
    showHelp: Boolean,
    navigateToLicenses: () -> Unit,
    header: @Composable (Modifier) -> Unit,
    surface: @Composable (Modifier, Boolean, @Composable () -> Unit) -> Unit,
    email: @Composable (() -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 24.dp,
    isTalkBackEnabled: Boolean = false,
    extra: @Composable () -> Unit = {},
) {
    BoxWithConstraints(modifier) {
        val height = maxHeight
        val scrollState = rememberScrollState()
        Column(Modifier.verticalScroll(scrollState)) {
            header(Modifier.offset { IntOffset(0, scrollState.value * 3 / 4) })
            val headerPx = with(LocalDensity.current) { headerSize.toPx() }
            val disableSharedContent by remember(headerPx) { derivedStateOf { scrollState.value > headerPx } }
            surface(Modifier.defaultMinSize(minHeight = (height - headerSize).coerceAtLeast(0.dp)), disableSharedContent) {
                Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                    if (showHelp) AboutHelp() else Spacer(Modifier.height(20.dp))
                    AboutActions(navigateToLicenses, isTalkBackEnabled, email)
                    extra()
                    Spacer(Modifier.height(bottomPadding))
                }
            }
        }
        ScrollShadow(scrollState, skipTop = true)
    }
}

@Suppress("ComposableLambdaParameterNaming") // Each license needs its own click handler factory.
@Composable
fun LicensesPage(
    platform: String,
    clickHandler: @Composable () -> (() -> Unit),
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize()) {
            val listState = rememberLazyListState()
            LicenseList(listState)
            ScrollShadow(listState)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .semantics(mergeDescendants = true) { hideFromAccessibility() }
                        .clearAndSetSemantics {},
                contentAlignment = Alignment.CenterEnd,
            ) {
                LicenseSidebar(platform, Modifier.padding(end = 8.dp, top = 12.dp), clickHandler)
            }
        }
    }
}

@Composable
fun FeedbackDialog(
    numeral: Numeral,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    send: (String) -> Unit,
) {
    var message by rememberSaveable { mutableStateOf("") }
    AppDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = hasFeedbackMessage(message),
                onClick = {
                    onDismissRequest()
                    send(message)
                },
            ) { Text(stringResource(Res.string.continue_button)) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringResource(Res.string.cancel)) }
        },
        title = { Text(stringResource(Res.string.about_email_sum)) },
        modifier = modifier,
    ) {
        TextField(
            value = message,
            onValueChange = { message = it },
            singleLine = false,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = 200.dp)
                    .fillMaxWidth(),
        )
        Text(
            text = numeral.format(message.length),
            modifier =
                Modifier
                    .align(Alignment.End)
                    .padding(end = 8.dp),
        )
    }
}

@Composable
fun PeriodicTableContent(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    var showRawData by rememberSaveable { mutableStateOf(false) }
    if (showRawData) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val result = periodicTableData()
            AppDialog(onDismissRequest = onDismissRequest) {
                SelectionContainer { Text(text = result) }
            }
        }
        return
    }

    var title by rememberSaveable {
        mutableStateOf(electronConfiguration)
    }
    BaseAppDialog(
        title = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Crossfade(targetState = title) { title ->
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        onDismissRequest = onDismissRequest,
        usePlatformDefaultWidth = true,
        neutralButton = null,
        confirmButton = null,
        dismissButton = null,
        modifier = modifier,
    ) {
        val textMeasurer = rememberTextMeasurer()
        val textStyle = LocalTextStyle.current
        var playMusic by remember { mutableStateOf(false) }
        if (playMusic) content()
        val scale = rememberSaveable { mutableFloatStateOf(1f) }
        val offsetX = rememberSaveable { mutableFloatStateOf(0f) }
        val offsetY = rememberSaveable { mutableFloatStateOf(0f) }
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .appTransformable(
                        scale = scale,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        scaleRange = 1f..64f,
                        contentSize = { size ->
                            val cellSize = min(size.width / 18, size.height / 9)
                            Size(width = cellSize * 18, height = cellSize * 9)
                        },
                        onClick = { x: Float, y: Float, canvasSize: Size ->
                            val index = periodicCell(x, y, canvasSize)
                            when (index) {
                                144 -> playMusic = true
                                161 -> showRawData = true
                                else -> elementInfo(index)?.let { title = it }
                            }
                        },
                    ).graphicsLayer {
                        this.scaleX = scale.floatValue
                        this.scaleY = scale.floatValue
                        this.translationX = offsetX.floatValue
                        this.translationY = offsetY.floatValue
                    },
        ) {
            drawPeriodicTable(textMeasurer, textStyle)
        }
    }
}

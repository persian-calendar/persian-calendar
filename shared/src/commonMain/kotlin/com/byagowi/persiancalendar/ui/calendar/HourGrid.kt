package com.byagowi.persiancalendar.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.byagowi.persiancalendar.entities.DeviceEventDaySegment
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.add_event
import com.byagowi.persiancalendar.ui.calendar.calendarpager.pagerArrowSizeAndPadding
import com.byagowi.persiancalendar.ui.common.ScrollShadow
import com.byagowi.persiancalendar.ui.theme.appCrossfadeSpec
import com.byagowi.persiancalendar.ui.utils.AppBlendAlpha
import com.byagowi.persiancalendar.utils.debugAssertNotNull
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private data class EventDivision<T>(
    val event: T, val segment: DeviceEventDaySegment,
    val column: Int, val columnsCount: Int,
)

private fun <T> addDivisions(
    events: List<Pair<T, DeviceEventDaySegment>>,
): List<EventDivision<T>> {
    val graph = Graph(events.size)
    events.indices.forEach { i ->
        events.indices.forEach inner@{ j ->
            if (i == j) return@inner
            val a = events[i].second
            val b = events[j].second
            if (a.startMillis < b.endMillis && b.startMillis < a.endMillis) {
                graph.addEdge(i, j)
            }
        }
    }
    val columnsCount = MutableList(events.size) { 0 }
    val colors = graph.coloring()
    graph.connectedComponents().forEach { group ->
        val max = group.maxOf { colors[it] } + 1
        group.forEach { columnsCount[it] = max }
    }
    return events.indices.map {
        EventDivision(events[it].first, events[it].second, colors[it], columnsCount[it])
    }
}

const val defaultCellHeight = 64
const val initialHour = 8

data class HourMarker(val day: Int, val hour: Float, val tint: Color, val icon: ImageVector)

@Composable
fun <T> HourGrid(
    startingDay: Jdn,
    selectedDay: Jdn,
    onSelectedDayChange: (Jdn) -> Unit,
    bottomPadding: Dp,
    days: Int,
    screenWidth: Dp,
    scrollState: ScrollState,
    scale: MutableFloatState,
    cellHeight: Dp,
    numeral: Numeral,
    currentDay: Jdn,
    currentHour: Float,
    formatMinutes: (Int) -> String,
    describeCell: (Jdn, Int) -> String?,
    timedEvents: List<List<Pair<T, DeviceEventDaySegment>>>,
    eventTitle: (T) -> String,
    eventColor: @Composable (T) -> Color,
    viewEvent: (T) -> Unit,
    addEvent: (Jdn, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollableModifier: Modifier = Modifier,
    markers: List<HourMarker> = emptyList(),
    isTalkBackEnabled: Boolean = false,
    isAddEventBoxEnabled: Boolean = false,
    onAddEventBoxEnabledChange: ((Boolean) -> Unit)? = null,
    onAddActionChange: (() -> Unit) -> Unit = {},
    header: @Composable ColumnScope.(Dp) -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    var interaction by remember { mutableStateOf<Interaction?>(null) }
    Column(
        modifier.detectZoom(
            onZoom = {
                if (interaction == null) interaction = Interaction.Zoom
                if (interaction == Interaction.Zoom)
                    coroutineScope.launch {
                        scale.floatValue = (scale.floatValue * it).coerceIn(.5f, 2f)
                    }
            },
            onRelease = { if (interaction == Interaction.Zoom) interaction = null },
        ),
    ) {
        val eventsWithTime =
            timedEvents.map { dayEvents ->
                addDivisions(
                    dayEvents.sortedWith(
                        compareBy<Pair<T, DeviceEventDaySegment>> { it.second.startMillis }
                            .thenByDescending { it.second.endMillis },
                    )
                )
            }
        val defaultWidthReduction = 2.dp
        val defaultWidthReductionPx = with(density) { defaultWidthReduction.toPx() }
        val tableWidth =
            screenWidth -
                when (days) {
                    1 -> pagerArrowSizeAndPadding.dp + 24.dp - defaultWidthReduction
                    else -> pagerArrowSizeAndPadding.dp * 2
                }
        val cellWidth = tableWidth / days

        header(cellWidth)

        // Time cells, table and indicators
        Box {
            Box(
                Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    ).verticalScroll(scrollState)
                    .then(scrollableModifier),
            ) {
                val firstColumnPx = with(density) { pagerArrowSizeAndPadding.dp.toPx() }
                val oneDayTableWidthPx = with(density) { (tableWidth + 24.dp).toPx() }
                val tableWidthPx = with(density) { tableWidth.toPx() }
                val cellWidthPx = tableWidthPx / days
                val cellHeightPx = with(density) { cellHeight.toPx() }
                var offset by remember(tableWidthPx) { mutableStateOf(Offset.Zero) }
                var duration by remember { mutableFloatStateOf(cellHeightPx / scale.floatValue) }
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                val directionSign = if (isRtl) -1 else 1
                val heightSizeReduction = 3.dp
                val heightSizeReductionPx = with(density) { heightSizeReduction.toPx() }
                // Add event box
                val x = (offset.x / cellWidthPx).roundToInt()
                LaunchedEffect(selectedDay) {
                    val selectedDayIndex = selectedDay - startingDay
                    if (selectedDayIndex != x) {
                        offset = offset.copy(x = selectedDayIndex * cellWidthPx)
                    }
                }
                val ySteps = (cellHeightPx / 4).roundToInt()
                val y = (offset.y * scale.floatValue / ySteps).roundToInt()
                val animatedOffset by animateOffsetAsState(
                    targetValue = Offset(x * cellWidthPx, y * ySteps.toFloat()),
                    animationSpec =
                        when (interaction) {
                            Interaction.Zoom, Interaction.AddBox -> snap()
                            else -> spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)
                        },
                )
                if (interaction == Interaction.AddBox) interaction = null
                val dy = (duration / (cellHeightPx / 4) * scale.floatValue).roundToInt()
                val animatedDuration by animateFloatAsState(
                    targetValue = dy * (cellHeightPx / 4),
                    animationSpec = if (interaction == Interaction.Zoom) snap() else spring(),
                )
                val widthReduction = remember { Animatable(defaultWidthReductionPx) }
                var resetOnNextRefresh by remember { mutableStateOf(false) }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    if (resetOnNextRefresh) {
                        duration = cellHeightPx / 4 * 4f
                        offset = Offset.Zero
                        onAddEventBoxEnabledChange?.invoke(false)
                        resetOnNextRefresh = false
                    }
                }
                val addAction: () -> Unit = {
                    if (!isAddEventBoxEnabled && !isTalkBackEnabled) {
                        interaction = Interaction.AddBox
                        duration = cellHeightPx / scale.floatValue
                        offset =
                            Offset(
                                cellWidthPx * (selectedDay - startingDay),
                                ceil(scrollState.value / cellHeightPx) * cellHeightPx / scale.floatValue,
                            )
                        onAddEventBoxEnabledChange?.invoke(true)
                    } else {
                        addEvent(selectedDay, y * 15, (y + dy) * 15)
                        resetOnNextRefresh = true
                    }
                }
                onAddActionChange(addAction)

                // Time cells and table
                val outlineVariant = MaterialTheme.colorScheme.outlineVariant
                Row(
                    Modifier.drawBehind {
                        val topLineY = 2.dp.toPx()
                        val paintCellWidthPx = if (days == 1) oneDayTableWidthPx else cellWidthPx
                        repeat(days + 1) { i ->
                            val x =
                                (firstColumnPx + paintCellWidthPx * i).let {
                                    if (isRtl) this.size.width - it else it
                                }
                            val y = this.size.height
                            drawLine(outlineVariant, Offset(x, topLineY), Offset(x, y))
                        }
                        val x1 = firstColumnPx.let { if (isRtl) this.size.width - it else it }
                        val x2 =
                            (firstColumnPx + paintCellWidthPx * days).let {
                                if (isRtl) this.size.width - it else it
                            }
                        val extraLineWidth = 8.dp.toPx() * directionSign
                        repeat(24) {
                            val x = x1 - if (it != 0) extraLineWidth else 0f
                            val y = if (it != 0) cellHeightPx * it else topLineY
                            drawLine(outlineVariant, Offset(x, y), Offset(x2, y))
                        }
                    },
                ) {
                    repeat(days + 2) { column ->
                        Column {
                            if (column == 0) Spacer(Modifier.height(cellHeight / 2))
                            repeat(24) { row ->
                                Box(
                                    when (column) {
                                        0, days + 1 -> {
                                            Modifier
                                        }
                                        else -> {
                                            Modifier
                                                .clickable(
                                                    indication = null,
                                                    interactionSource = null,
                                                    onClickLabel = stringResource(Res.string.add_event),
                                                ) {
                                                    if (onAddEventBoxEnabledChange == null) {
                                                        addEvent(startingDay + column - 1, row * 60, (row + 1) * 60)
                                                        return@clickable
                                                    }
                                                    if (!isAddEventBoxEnabled) {
                                                        interaction = Interaction.AddBox
                                                        duration = cellHeightPx / scale.floatValue
                                                    }
                                                    offset =
                                                        Offset(
                                                            cellWidthPx * (column - 1),
                                                            cellHeightPx * row / scale.floatValue,
                                                        )
                                                    onAddEventBoxEnabledChange(true)
                                                    duration = cellHeightPx / scale.floatValue
                                                    onSelectedDayChange(startingDay + column - 1)
                                                    if (isTalkBackEnabled) addAction()
                                                }.semantics {
                                                    describeCell(startingDay + column - 1, row)?.let {
                                                        contentDescription = it
                                                    }
                                                }
                                        }
                                    }.size(
                                        if (column == 0 || column == days + 1)
                                            pagerArrowSizeAndPadding.dp
                                        else
                                            cellWidth,
                                        when {
                                            row != 23 -> cellHeight
                                            column != 0 -> cellHeight + bottomPadding
                                            else -> 0.dp
                                        },
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (column == 0 && row != 23)
                                        Text(
                                            formatMinutes((row + 1) * 60),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                }
                            }
                        }
                    }
                }

                // Already available events boxes
                eventsWithTime.forEachIndexed { i, it ->
                    it.forEach { [event, segment, column, columnsCount] ->
                        val start = segment.startHour
                        val end = segment.endHour
                        val color = eventColor(event)
                        Text(
                            " " + eventTitle(event),
                            color = eventTextColor(color),
                            maxLines = 1,
                            style =
                                MaterialTheme.typography.bodySmall.copy(
                                    textDirection = TextDirection.Content,
                                ),
                            modifier =
                                Modifier
                                    .offset {
                                        IntOffset(
                                            (firstColumnPx + cellWidthPx * i + cellWidthPx / columnsCount * column).roundToInt(),
                                            (start * cellHeightPx).roundToInt(),
                                        )
                                    }.requiredSize(
                                        with(density) { (cellWidthPx / columnsCount - defaultWidthReductionPx).toDp() },
                                        (with(density) { ((end - start) * cellHeightPx).toDp() } - heightSizeReduction).coerceAtLeast(
                                            1.dp,
                                        ),
                                    ).clickable { viewEvent(event) }
                                    .background(color, MaterialTheme.shapes.small)
                                    .padding(all = 4.dp),
                        )
                    }
                }

                // Time indicator
                val radius = with(density) { 4.dp.toPx() }
                run {
                    val offsetDay = currentDay - startingDay
                    val primary = MaterialTheme.colorScheme.primary
                    if (offsetDay in 0..<days)
                        Canvas(
                            Modifier
                                .offset {
                                    IntOffset(
                                        (cellWidthPx * offsetDay + firstColumnPx).roundToInt(),
                                        (currentHour * cellHeightPx).roundToInt(),
                                    )
                                }.size(1.dp),
                        ) {
                            drawCircle(primary, radius)
                            drawLine(
                                color = primary,
                                start = Offset(if (isRtl) this.size.width else 0f, 0f),
                                end =
                                    Offset(
                                        directionSign * if (days == 1) oneDayTableWidthPx else cellWidthPx,
                                        0f,
                                    ),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                }

                if (markers.isNotEmpty()) {
                    val strokeWidth = with(density) { 1.dp.toPx() }
                    val size = 12
                    val centerOffset =
                        with(density) {
                            IntOffset((size / 2).dp.roundToPx(), (size / 2).dp.roundToPx())
                        }
                    val circleRadius = with(density) { (size / 4).dp.toPx() }
                    val pathEffect =
                        with(density) {
                            val dashSize = 4.dp.toPx()
                            PathEffect.dashPathEffect(floatArrayOf(dashSize, dashSize / 2))
                        }
                    markers.forEach { (offsetDay, hour, color, icon) ->
                        val tint = color.copy(alpha = AppBlendAlpha)
                        val position =
                            IntOffset(
                                (cellWidthPx * offsetDay + firstColumnPx).roundToInt(),
                                (hour * cellHeightPx).roundToInt(),
                            )
                        Canvas(
                            Modifier
                                .offset { position }
                                .size(1.dp),
                        ) {
                            if (offsetDay != 0) drawCircle(tint, circleRadius)
                            drawLine(
                                color = tint,
                                start = Offset(if (isRtl) this.size.width else 0f, 0f),
                                end =
                                    Offset(
                                        directionSign * if (days == 1) oneDayTableWidthPx else cellWidthPx,
                                        0f,
                                    ),
                                pathEffect = pathEffect,
                                strokeWidth = strokeWidth,
                            )
                        }
                        if (offsetDay == 0)
                            Icon(
                                icon,
                                null,
                                Modifier
                                    .offset { position - centerOffset }
                                    .size(size.dp),
                                tint,
                            )
                    }
                }

                if (onAddEventBoxEnabledChange != null)
                    Box(
                        Modifier
                            .offset {
                                IntOffset(
                                    (animatedOffset.x + firstColumnPx).roundToInt(),
                                    (animatedOffset.y +
                                        if (interaction == Interaction.ExtendUp) {
                                            duration * scale.floatValue - animatedDuration
                                        } else {
                                            0f
                                        }
                                    ).roundToInt(),
                                )
                            }.width(with(density) { cellWidthPx.toDp() - 1.dp })
                            .layout { measurable, constraints ->
                                val adjustment =
                                    if (interaction == Interaction.ExtendUp) {
                                        offset.y * scale.floatValue - animatedOffset.y
                                    } else {
                                        0f
                                    }
                                val height = constraints.constrainHeight((animatedDuration + adjustment).roundToInt())
                                val box = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                                layout(box.width, box.height) { box.place(0, 0) }
                            }.clickable(
                                indication = null,
                                interactionSource = null,
                                onClickLabel = stringResource(Res.string.add_event),
                            ) { addAction() }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val id = awaitFirstDown().id
                                    coroutineScope.launch { widthReduction.animateTo(0f) }
                                    drag(id) {
                                        if (!isAddEventBoxEnabled) return@drag
                                        val position = offset
                                        val delta = it.positionChange()
                                        if (interaction == null)
                                            interaction =
                                                when {
                                                    abs(it.position.y - duration * scale.floatValue) < cellHeightPx / scale.floatValue * .2f -> Interaction.ExtendDown

                                                    abs(it.position.y) < cellHeightPx / scale.floatValue * .2f -> Interaction.ExtendUp
                                                    else -> Interaction.Move
                                                }
                                        when (interaction) {
                                            Interaction.ExtendDown -> {
                                                duration =
                                                    (duration + delta.y / scale.floatValue).coerceIn(
                                                        minimumValue = ySteps * 1f / scale.floatValue,
                                                        maximumValue =
                                                            (ySteps * 24 * 4 / scale.floatValue - position.y).coerceAtLeast(
                                                                ySteps * 1f,
                                                            ),
                                                    )
                                            }

                                            Interaction.ExtendUp -> {
                                                val newValueY = position.y + delta.y / scale.floatValue
                                                offset =
                                                    position.copy(
                                                        y =
                                                            newValueY.coerceIn(
                                                                0f,
                                                                cellHeightPx / scale.floatValue * 23,
                                                            ),
                                                    )
                                                duration =
                                                    (duration - delta.y / scale.floatValue).coerceAtLeast(
                                                        ySteps * 1f,
                                                    )
                                            }

                                            Interaction.Move -> {
                                                val newValueX = position.x + directionSign * delta.x
                                                val newValueY = position.y + delta.y / scale.floatValue
                                                offset =
                                                    Offset(
                                                        newValueX.coerceIn(0f, tableWidthPx - cellWidthPx),
                                                        newValueY.coerceIn(
                                                            0f,
                                                            cellHeightPx / scale.floatValue * 24 - duration,
                                                        ),
                                                    )

                                                val effectiveColumn =
                                                    (position.x / cellWidthPx).roundToInt()
                                                onSelectedDayChange(startingDay + effectiveColumn)
                                            }

                                            Interaction.Zoom -> {}

                                            else -> {
                                                null.debugAssertNotNull
                                            }
                                        }
                                        it.consume()
                                    }
                                    interaction = null
                                    coroutineScope.launch {
                                        widthReduction.animateTo(defaultWidthReductionPx)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) addEventBox@{
                        val alpha by animateFloatAsState(
                            targetValue = if (isAddEventBoxEnabled) 1f else 0f,
                            animationSpec =
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                        )
                        if (alpha == 0f) return@addEventBox
                        val circleBorder = MaterialTheme.colorScheme.surface.copy(alpha = alpha)
                        val background = MaterialTheme.colorScheme.surface.copy(alpha = AppBlendAlpha)
                        val primaryWithAlpha = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                        val contentColor = LocalContentColor.current.copy(alpha = alpha)
                        Canvas(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxSize(),
                        ) {
                            val rectTopLeft =
                                Offset(
                                    x = if (isRtl) widthReduction.value else 0f,
                                    y = if (animatedOffset.y < radius) 1.dp.toPx() else 0f,
                                )
                            val rectSize =
                                Size(
                                    width = this.size.width - widthReduction.value,
                                    height = this.size.height - heightSizeReductionPx,
                                )
                            drawRoundRect(
                                color = background,
                                size = rectSize,
                                topLeft = rectTopLeft,
                                cornerRadius = CornerRadius(8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = primaryWithAlpha,
                                topLeft = rectTopLeft,
                                size = rectSize,
                                style = Stroke(1.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx()),
                            )
                            val circleOffset = this.size.width * .05f
                            val offset1 =
                                Offset(
                                    x = this.center.x - (this.size.width / 2 - radius - circleOffset) * directionSign,
                                    y = if (animatedOffset.y < radius) radius - animatedOffset.y else 0f,
                                )
                            val circleBorderSize = 2.dp.toPx()
                            drawCircle(circleBorder, radius + circleBorderSize, offset1)
                            drawCircle(primaryWithAlpha, radius, offset1)
                            val offset2 =
                                Offset(
                                    x = this.center.x + (this.size.width / 2 - widthReduction.value - radius - circleOffset) * directionSign,
                                    y = this.size.height - heightSizeReduction.toPx(),
                                )
                            drawCircle(circleBorder, radius + circleBorderSize, offset2)
                            drawCircle(primaryWithAlpha, radius, offset2)
                        }
                        val compact =
                            dy < 3 / scale.floatValue ||
                                run {
                                    // This is an ugly hack as the lack of proper autosize here, for now
                                    !numeral.isArabicIndicVariants
                                }
                        AnimatedContent(
                            targetState =
                                formatMinutes(y * 15) +
                                    when {
                                        !compact -> "\n"
                                        days == 7 -> " "
                                        else -> " – "
                                    } + formatMinutes((y + dy) * 15),
                            transitionSpec = appCrossfadeSpec,
                        ) {
                            Text(
                                text = it,
                                color = contentColor,
                                style =
                                    if (days == 7 && compact)
                                        MaterialTheme.typography.bodySmall
                                    else
                                        LocalTextStyle.current,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Visible,
                            )
                        }
                    }
            }
            ScrollShadow(scrollState)
        }
    }
}

private enum class Interaction { ExtendUp, ExtendDown, Move, Zoom, AddBox }

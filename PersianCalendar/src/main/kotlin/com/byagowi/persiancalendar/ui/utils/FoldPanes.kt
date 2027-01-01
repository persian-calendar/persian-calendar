package com.byagowi.persiancalendar.ui.utils

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map

@Composable
internal fun rememberSeparatingFold(): FoldingFeature? {
    val activity = LocalActivity.current ?: return null
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val folds =
        remember(activity, lifecycle) {
            WindowInfoTracker
                .getOrCreate(activity)
                .windowLayoutInfo(activity)
                .map { info ->
                    info.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull { it.isSeparating }
                }.flowWithLifecycle(lifecycle)
        }
    return folds.collectAsState(null).value
}

internal data class FoldSplit(val first: Float, val gap: Float)

// Feature coordinates are window-relative. The pane container may start below a toolbar or cutout.
internal fun foldSplit(container: Rect, hinge: Rect, vertical: Boolean, rtl: Boolean): FoldSplit? {
    val before = if (vertical) hinge.left - container.left else hinge.top - container.top
    val after = if (vertical) container.right - hinge.right else container.bottom - hinge.bottom
    if (before <= 0 || after <= 0) return null
    return FoldSplit(
        if (vertical && rtl) after else before,
        if (vertical) hinge.width else hinge.height,
    )
}

@Composable
internal fun FoldPanes(
    fold: FoldingFeature,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
) {
    val vertical = fold.orientation == FoldingFeature.Orientation.VERTICAL
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val hinge =
        fold.bounds.let {
            Rect(
                it.left.toFloat(),
                it.top.toFloat(),
                it.right.toFloat(),
                it.bottom.toFloat(),
            )
        }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                bounds = Rect(it.positionInWindow(), it.size.toSize())
            },
    ) {
        val split = foldSplit(bounds, hinge, vertical, rtl)
        val gap = with(density) { (split?.gap ?: 0f).toDp() }
        val extent =
            split?.let { with(density) { it.first.toDp() } }
                ?: (if (vertical) maxWidth else maxHeight) / 2
        if (vertical)
            Row {
                Box(
                    Modifier
                        .width(extent)
                        .clipToBounds()
                ) { first() }
                Spacer(Modifier.width(gap))
                Box(
                    Modifier
                        .weight(1f)
                        .clipToBounds()
                ) { second() }
            }
        else
            Column {
                Box(
                    Modifier
                        .height(extent)
                        .clipToBounds()
                ) { first() }
                Spacer(Modifier.height(gap))
                Box(
                    Modifier
                        .weight(1f)
                        .clipToBounds()
                ) { second() }
            }
    }
}

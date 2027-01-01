package com.byagowi.persiancalendar

import android.content.ComponentName
import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.EventBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.ui.MainActivity
import com.byagowi.persiancalendar.utils.monthLength
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.firstOrNull

class MainTileService : TileService() {
    override fun onRecentInteractionEventsAsync(
        events: MutableList<EventBuilders.TileInteractionEvent?>,
    ): ListenableFuture<Void?> {
        if (events.any { it?.eventType == EventBuilders.TileInteractionEvent.ENTER }) {
            getUpdater(this).requestUpdate(MainTileService::class.java)
        }
        return super.onRecentInteractionEventsAsync(events)
    }

    private fun tileLayout(requestParams: RequestBuilders.TileRequest, enabledEvents: Set<String>) =
        materialScope(
            applicationContext,
            deviceConfiguration = requestParams.deviceConfiguration,
        ) {
            val localeUtils = LocaleUtils()
            val today = Jdn.today()
            val root = LayoutElementBuilders.Box.Builder()
            root.addContent(
                LayoutElementBuilders.Arc
                    .Builder()
                    .addContent(
                        LayoutElementBuilders.ArcLine
                            .Builder()
                            .setLength(degrees(360f))
                            .setThickness(dp(2f))
                            .setColor(colorScheme.primaryContainer.colorProp)
                            .build(),
                    ).build(),
            )
            val sweepAngle =
                run {
                    val date = today.toPersianDate()
                    360f * date.dayOfMonth / date.monthLength
                }
            root.addContent(
                LayoutElementBuilders.Arc
                    .Builder()
                    .setAnchorAngle(degrees(sweepAngle / 2))
                    .addContent(
                        LayoutElementBuilders.ArcLine
                            .Builder()
                            .setLength(degrees(sweepAngle))
                            .setThickness(dp(2f))
                            .setColor(colorScheme.primaryDim.colorProp)
                            .build(),
                    ).build(),
            )

            val todayEntries = generateEntries(localeUtils, today, enabledEvents, 1, false)
            root.addContent(
                primaryLayout(
                    titleSlot = {
                        text(
                            text = todayEntries[0].title.layoutString,
                            typography = Typography.TITLE_SMALL,
                        )
                    },
                    mainSlot = {
                        val column =
                            LayoutElementBuilders.Column
                                .Builder()
                                .setWidth(expand())
                                .setHeight(wrap())
                                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        todayEntries
                            .drop(1)
                            .take(if (todayEntries.size > 4) 2 else 3)
                            .map {
                                if (it.type is EntryType.Holiday)
                                    text(
                                        ("تعطیلی رسمی به مناسبت " + it.title).layoutString,
                                        color = colorScheme.primary,
                                    )
                                else
                                    text(it.title.layoutString)
                            }.forEach(column::addContent)
                        if (todayEntries.size > 4) column.addContent(text("…".layoutString))
                        LayoutElementBuilders.Box
                            .Builder()
                            .setWidth(expand())
                            .setHeight(expand())
                            .setModifiers(
                                ModifiersBuilders.Modifiers
                                    .Builder()
                                    .setBackground(
                                        ModifiersBuilders.Background
                                            .Builder()
                                            .setColor(
                                                colorScheme.surfaceContainer.colorProp,
                                            ).setCorner(
                                                ModifiersBuilders.Corner
                                                    .Builder()
                                                    .setRadius(dp(24f))
                                                    .build(),
                                            ).build(),
                                    ).build(),
                            ).addContent(column.build())
                            .build()
                    },
                    bottomSlot = {
                        val activityComponent =
                            ComponentName(applicationContext, MainActivity::class.java)
                        textEdgeButton(
                            onClick = clickable(launchAction(activityComponent)),
                        ) { text("تقویم".layoutString, typography = Typography.BODY_SMALL) }
                    },
                ),
            )
            root.build()
        }

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        return SuspendToFutureAdapter.launchFuture {
            val enabledEvents =
                dataStore.data
                    .firstOrNull()
                    ?.get(enabledEventsKey)
                    .orEmpty()
            TileBuilders.Tile
                .Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setTileTimeline(
                    TimelineBuilders.Timeline.fromLayoutElement(
                        tileLayout(
                            requestParams,
                            enabledEvents,
                        ),
                    ),
                ).build()
        }
    }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> {
        return ImmediateFuture(
            ResourceBuilders.Resources
                .Builder()
                .setVersion(RESOURCES_VERSION)
                .build(),
        )
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
    }
}

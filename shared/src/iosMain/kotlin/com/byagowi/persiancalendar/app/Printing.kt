package com.byagowi.persiancalendar.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIPrintInteractionController

@Composable
@OptIn(ExperimentalForeignApi::class)
internal actual fun calendarPrinter(): (() -> Unit)? {
    if (!UIPrintInteractionController.isPrintingAvailable()) return null
    val controller = LocalUIViewController.current
    return print@{
        val view = controller.view
        if (view.window == null) return@print
        val renderer = UIGraphicsImageRenderer(bounds = view.bounds)
        var captured = false
        val image =
            renderer.imageWithActions {
                captured = view.drawViewHierarchyInRect(view.bounds, afterScreenUpdates = true)
            }
        if (!captured) return@print
        val printer = UIPrintInteractionController.sharedPrintController()
        printer.printingItem = image
        printer.presentFromRect(view.bounds, inView = view, animated = true, completionHandler = null)
    }
}

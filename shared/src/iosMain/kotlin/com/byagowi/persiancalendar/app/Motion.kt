package com.byagowi.persiancalendar.app

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMAttitudeReferenceFrameXArbitraryZVertical
import platform.CoreMotion.CMAttitudeReferenceFrameXMagneticNorthZVertical
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue

@OptIn(ExperimentalForeignApi::class)
internal actual fun listen(onReading: (Double, Double, Double, Int) -> Unit): () -> Unit {
    val manager = CMMotionManager()
    if (!manager.deviceMotionAvailable) return {}
    val north = CMAttitudeReferenceFrameXMagneticNorthZVertical
    val magnetic = CMMotionManager.availableAttitudeReferenceFrames() and north != 0uL
    manager.deviceMotionUpdateInterval = 1.0 / 30
    manager.showsDeviceMovementDisplay = magnetic
    manager.startDeviceMotionUpdatesUsingReferenceFrame(
        if (magnetic) north else CMAttitudeReferenceFrameXArbitraryZVertical,
        toQueue = NSOperationQueue.mainQueue,
    ) { motion, _ ->
        if (motion != null) {
            val heading = motion.heading.takeIf { magnetic && it >= 0 } ?: Double.NaN
            motion.gravity.useContents { reportGravity(x, y, z, heading, onReading) }
        }
    }
    return { manager.stopDeviceMotionUpdates() }
}

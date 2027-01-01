@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.byagowi.persiancalendar.app

import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.Foundation.NSError
import platform.darwin.NSObject

// CLLocationManager holds its delegate weakly until the one-shot request completes.
private val requests = mutableSetOf<LocationRequest>()

internal actual fun locate(found: (Double, Double) -> Unit, failed: () -> Unit) {
    val request = LocationRequest(found, failed)
    requests.add(request)
    request.start()
}

private class LocationRequest(
    val found: (Double, Double) -> Unit,
    val failed: () -> Unit,
) : NSObject(), CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager()

    fun start() {
        manager.delegate = this
        if (manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) {
            manager.requestWhenInUseAuthorization()
        }
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        when (manager.authorizationStatus) {
            kCLAuthorizationStatusAuthorizedAlways, kCLAuthorizationStatusAuthorizedWhenInUse -> manager.requestLocation()
            kCLAuthorizationStatusNotDetermined -> Unit
            else -> finish(null)
        }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        finish(didUpdateLocations.lastOrNull() as? CLLocation)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        finish(null)
    }

    private fun finish(location: CLLocation?) {
        manager.delegate = null
        if (!requests.remove(this)) return
        if (location == null || location.horizontalAccuracy < 0)
            failed()
        else
            location.coordinate.useContents { found(latitude, longitude) }
    }
}

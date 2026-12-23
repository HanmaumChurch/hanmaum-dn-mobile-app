package com.hanmaum.dn.mobile.core.geofence

import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLCircularRegion
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.CLRegion
import platform.CoreLocation.CLRegionState
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.darwin.NSObject

private const val REGION_ID = "church_geofence"

@OptIn(ExperimentalForeignApi::class)
class IosGeofenceManager : GeofenceManager {

    private val manager = CLLocationManager()

    private var onEnterCallback: (() -> Unit)? = null
    private var onExitCallback: (() -> Unit)? = null

    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        // The answer to requestStateForRegion, and also sent on every boundary crossing.
        // didEnterRegion alone would miss a member who is already inside.
        override fun locationManager(
            manager: CLLocationManager,
            didDetermineState: CLRegionState,
            forRegion: CLRegion,
        ) {
            if (forRegion.identifier != REGION_ID) return
            when (didDetermineState) {
                CLRegionState.CLRegionStateInside -> onEnterCallback?.invoke()
                CLRegionState.CLRegionStateOutside -> onExitCallback?.invoke()
                else -> Unit
            }
        }
    }

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }

    override fun isLocationPermissionGranted(): Boolean {
        val status = manager.authorizationStatus
        return status == kCLAuthorizationStatusAuthorizedAlways ||
               status == kCLAuthorizationStatusAuthorizedWhenInUse
    }

    override fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit) {
        onEnterCallback = onEnter
        onExitCallback = onExit
        manager.requestAlwaysAuthorization()

        val region = CLCircularRegion(
            center = CLLocationCoordinate2DMake(location.latitude, location.longitude),
            radius = location.radiusMeters,
            identifier = REGION_ID,
        )
        region.notifyOnEntry = true
        region.notifyOnExit = true
        manager.startMonitoringForRegion(region)
        manager.requestStateForRegion(region)
    }

    override fun stopMonitoring() {
        manager.monitoredRegions.filterIsInstance<CLCircularRegion>()
            .filter { it.identifier == REGION_ID }
            .forEach { manager.stopMonitoringForRegion(it) }
        onEnterCallback = null
        onExitCallback = null
    }
}

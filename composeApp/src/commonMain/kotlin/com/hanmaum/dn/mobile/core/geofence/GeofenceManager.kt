package com.hanmaum.dn.mobile.core.geofence

import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation

interface GeofenceManager {
    /** iOS keeps its existing system authorization flow. */
    val hasSeparateReminderSwitch: Boolean get() = false
    val remindersAllowed: Boolean get() = true
    fun setRemindersEnabled(enabled: Boolean) = Unit

    /** Returns true if ACCESS_FINE_LOCATION (Android) or whenInUse (iOS) is granted. */
    fun isLocationPermissionGranted(): Boolean

    /**
     * Registers the geofence with the OS, which then also reports the current state:
     * someone already inside the radius counts as entering.
     * Safe to call multiple times — re-registers if already active.
     */
    fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit)

    fun stopMonitoring()
}

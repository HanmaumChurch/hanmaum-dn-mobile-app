package com.hanmaum.dn.mobile.core.geofence

import android.Manifest
import kotlin.test.Test
import kotlin.test.assertEquals

class GeofencePermissionsTest {
    @Test
    fun arrivalRequiresOptInAndPreciseLocationAndBackgroundFromAndroid10() {
        for (sdk in listOf(24, 29, 30, 36)) {
            assertEquals(false, canMonitorArrival(false, true, sdk, true))
            assertEquals(false, canMonitorArrival(true, false, sdk, true))
            assertEquals(sdk < 29, canMonitorArrival(true, true, sdk, false))
            assertEquals(true, canMonitorArrival(true, true, sdk, true))
        }
    }

    @Test
    fun onlyRequestsForegroundLocationForCheckIn() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
            foregroundPermissions(),
        )
    }
}

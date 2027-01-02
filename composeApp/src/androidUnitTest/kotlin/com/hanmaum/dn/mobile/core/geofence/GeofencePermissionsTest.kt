package com.hanmaum.dn.mobile.core.geofence

import android.Manifest
import kotlin.test.Test
import kotlin.test.assertEquals

class GeofencePermissionsTest {
    @Test
    fun onlyRequestsForegroundLocationForCheckIn() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
            foregroundPermissions(),
        )
    }
}

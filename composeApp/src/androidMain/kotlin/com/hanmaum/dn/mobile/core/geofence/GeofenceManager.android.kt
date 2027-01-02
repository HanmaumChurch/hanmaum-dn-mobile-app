package com.hanmaum.dn.mobile.core.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.LocationServices
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation

class AndroidGeofenceManager(private val context: Context) : GeofenceManager {

    private val client = LocationServices.getGeofencingClient(context)

    override val supportsArrivalReminders = false

    override fun isLocationPermissionGranted(): Boolean =
        ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    override fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit) = Unit

    // Match the PendingIntent registered by older Android versions during upgrade.
    override fun stopMonitoring() {
        client.removeGeofences(buildPendingIntent())
    }

    private fun buildPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, GeofenceBroadcastReceiver::class.java),
        // Play services writes the transition into the intent. From Android 12 on, an immutable
        // one would arrive without it and every event would be dropped.
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0,
    )
}

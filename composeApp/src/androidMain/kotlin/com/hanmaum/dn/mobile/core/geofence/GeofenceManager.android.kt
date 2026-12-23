package com.hanmaum.dn.mobile.core.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation

class AndroidGeofenceManager(private val context: Context) : GeofenceManager {

    private val client = LocationServices.getGeofencingClient(context)

    override fun isLocationPermissionGranted(): Boolean {
        // Gates initial geofence registration. Fine location is sufficient for foreground.
        // Background location (ACCESS_BACKGROUND_LOCATION) is requested via
        // GeofencePermissionRequest on API 29+; on API 30+ the user must also set
        // "Allow all the time" in Settings for background wake-up to function.
        return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    }

    override fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        // The callbacks are not used on Android — geofence events are delivered via
        // GeofenceBroadcastReceiver, which also runs when the process was not alive.

        val geofence = Geofence.Builder()
            .setRequestId("church_geofence")
            .setCircularRegion(location.latitude, location.longitude, location.radiusMeters.toFloat())
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER or GeofencingRequest.INITIAL_TRIGGER_EXIT)
            .addGeofence(geofence)
            .build()

        try {
            client.addGeofences(request, buildPendingIntent())
        } catch (_: SecurityException) {
            // Permission can still be revoked between the check above and the platform call.
        }
    }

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

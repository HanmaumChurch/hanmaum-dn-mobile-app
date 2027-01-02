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

    private val preferences = context.getSharedPreferences("arrival_reminders", Context.MODE_PRIVATE)
    override val hasSeparateReminderSwitch = true

    private fun granted(permission: String) =
        ActivityCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    override fun isLocationPermissionGranted() = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    override val remindersAllowed: Boolean
        get() = canMonitorArrival(
            optedIn = preferences.getBoolean("enabled", false),
            fine = isLocationPermissionGranted(),
            sdk = Build.VERSION.SDK_INT,
            background = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
        )

    override fun setRemindersEnabled(enabled: Boolean) {
        preferences.edit().putBoolean("enabled", enabled).apply()
    }

    override fun startMonitoring(location: ChurchLocation, onEnter: () -> Unit, onExit: () -> Unit) {
        if (!remindersAllowed) return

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

internal fun canMonitorArrival(optedIn: Boolean, fine: Boolean, sdk: Int, background: Boolean) =
    optedIn && fine && (sdk < Build.VERSION_CODES.Q || background)

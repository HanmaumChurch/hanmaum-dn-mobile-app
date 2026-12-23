package com.hanmaum.dn.mobile.core.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // GeofencingEvent.fromIntent(Intent) was deprecated in play-services-location 21.0.0.
        // The two-arg overload (Intent, Executor) is the replacement but is not yet available
        // in the 21.x series; migration should be revisited when a compatible API lands.
        @Suppress("DEPRECATION")
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> runInBackground { it.onEntered() }
            Geofence.GEOFENCE_TRANSITION_EXIT -> runInBackground { it.onExited() }
        }
    }
}

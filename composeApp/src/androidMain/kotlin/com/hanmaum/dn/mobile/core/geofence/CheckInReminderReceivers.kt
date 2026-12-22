package com.hanmaum.dn.mobile.core.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hanmaum.dn.mobile.features.geofence.domain.GeofenceCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** A check-in window opens while the member is at church. */
class CheckInReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val definitionId = intent.getStringExtra(EXTRA_DEFINITION_ID) ?: return
        runInBackground { it.onReminderDue(definitionId) }
    }

    companion object {
        const val EXTRA_DEFINITION_ID = "definition_id"
    }
}

/** Android drops geofences and alarms on reboot. Registering again also reports whether the member is inside. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        GlobalContext.get().get<GeofenceCoordinator>().restore()
    }
}

/** Keeps the process alive until [block] is done; it may have been started for this broadcast alone. */
internal fun BroadcastReceiver.runInBackground(block: suspend (GeofenceCoordinator) -> Unit) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            block(GlobalContext.get().get<GeofenceCoordinator>())
        } finally {
            pendingResult.finish()
        }
    }
}

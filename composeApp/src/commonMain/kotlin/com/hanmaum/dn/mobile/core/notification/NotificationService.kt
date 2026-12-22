package com.hanmaum.dn.mobile.core.notification

import kotlin.time.Instant

/** Local check-in reminders. [definitionId] identifies the window; [text] is already localized. */
interface NotificationService {
    fun showCheckInReminder(definitionId: String, text: String)

    /**
     * Schedules a reminder that survives the end of the process. iOS shows [text] at
     * [dueAt]. Android wakes the app around that time, which then decides again, so
     * [text] is not used there.
     */
    fun scheduleCheckInReminder(definitionId: String, dueAt: Instant, text: String)

    /** Cancels a scheduled reminder. One already shown stays. */
    fun cancelCheckInReminder(definitionId: String)
}

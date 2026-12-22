package com.hanmaum.dn.mobile.core.notification

import kotlin.time.Instant

/** Local check-in reminders. [definitionId] identifies the window; [text] is already localized. */
interface NotificationService {
    /**
     * True when the OS shows a scheduled reminder without asking the app (iOS), so one
     * that is due has been shown. False when it only wakes the app (Android): until
     * then a due reminder is still pending, because the alarm may arrive minutes late.
     */
    val showsScheduledRemindersItself: Boolean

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

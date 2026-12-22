package com.hanmaum.dn.mobile.core.notification

import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNNotificationTrigger
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.Instant

/** Without notification permission iOS drops the requests silently; asking is not done here. */
class IosNotificationService : NotificationService {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override val showsScheduledRemindersItself = true

    override fun showCheckInReminder(definitionId: String, text: String) = add(definitionId, text, trigger = null)

    override fun scheduleCheckInReminder(definitionId: String, dueAt: Instant, text: String) {
        // The system rejects an interval of zero or less.
        val seconds = (dueAt - Clock.System.now()).toDouble(DurationUnit.SECONDS).coerceAtLeast(1.0)
        add(definitionId, text, UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false))
    }

    override fun cancelCheckInReminder(definitionId: String) =
        center.removePendingNotificationRequestsWithIdentifiers(listOf(requestId(definitionId)))

    private fun add(definitionId: String, text: String, trigger: UNNotificationTrigger?) {
        val content = UNMutableNotificationContent().apply {
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf<Any?, Any>("type" to CHECK_IN_REMINDER_TYPE))
        }
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(requestId(definitionId), content, trigger),
        ) { _ -> }
    }

    private fun requestId(definitionId: String) = "check_in_reminder_$definitionId"
}

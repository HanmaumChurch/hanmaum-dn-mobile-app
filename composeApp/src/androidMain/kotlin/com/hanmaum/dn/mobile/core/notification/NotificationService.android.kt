package com.hanmaum.dn.mobile.core.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.hanmaum.dn.mobile.MainActivity
import com.hanmaum.dn.mobile.core.domain.repository.LocaleRepository
import com.hanmaum.dn.mobile.core.geofence.CheckInReminderReceiver
import com.hanmaum.dn.mobile.core.i18n.appStringsFor
import com.hanmaum.dn.mobile.core.push.PUSH_DATA_PREFIX
import kotlin.time.Instant

private const val CHANNEL_ID = "attendance_channel"
private const val NOTIFICATION_ID = 1001

class AndroidNotificationService(
    private val context: Context,
    private val localeRepository: LocaleRepository,
) : NotificationService {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    init { createChannel() }

    override val showsScheduledRemindersItself = false

    override fun showCheckInReminder(definitionId: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Re-registering an existing channel only renames it, so this follows a language change.
        createChannel()

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(PUSH_DATA_PREFIX + "type", CHECK_IN_REMINDER_TYPE)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, CHECK_IN_REMINDER_TYPE.hashCode(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(definitionId, NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Notification permission can be revoked between the check above and notify().
        }
    }

    override fun scheduleCheckInReminder(definitionId: String, dueAt: Instant, text: String) {
        // Inexact on purpose: a few minutes late is fine and needs no exact-alarm permission.
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, dueAt.toEpochMilliseconds(), alarmIntent(definitionId),
        )
    }

    override fun cancelCheckInReminder(definitionId: String) = alarmManager.cancel(alarmIntent(definitionId))

    // The data URI only tells the alarms of several windows apart; extras do not.
    private fun alarmIntent(definitionId: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, CheckInReminderReceiver::class.java)
            .setData(Uri.fromParts("check-in-reminder", definitionId, null))
            .putExtra(CheckInReminderReceiver.EXTRA_DEFINITION_ID, definitionId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val strings = appStringsFor(localeRepository.getLocale())
            val channel = NotificationChannel(
                CHANNEL_ID, strings.attendanceChannelName, NotificationManager.IMPORTANCE_HIGH
            ).apply { description = strings.attendanceChannelDescription }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}

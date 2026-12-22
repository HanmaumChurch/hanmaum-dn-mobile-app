package com.hanmaum.dn.mobile.features.geofence.data.repository

import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.geofence.domain.model.CheckInReminder
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation
import com.hanmaum.dn.mobile.features.geofence.domain.repository.CheckInReminderStore
import com.russhwolf.settings.Settings
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.time.Instant

class CheckInReminderStoreImpl(private val settings: Settings) : CheckInReminderStore {

    override var monitoredLocation: ChurchLocation?
        get() = read(KEY_LOCATION, StoredLocation.serializer())
            ?.let { ChurchLocation(it.latitude, it.longitude, it.radiusMeters) }
        set(value) = write(
            KEY_LOCATION,
            StoredLocation.serializer(),
            value?.let { StoredLocation(it.latitude, it.longitude, it.radiusMeters) },
        )

    override var definitions: List<AttendanceDefinition>?
        get() = read(KEY_DEFINITIONS, ListSerializer(StoredDefinition.serializer()))
            ?.map { AttendanceDefinition(it.publicId, it.title, it.dayOfWeek, it.windowStart, it.windowEnd) }
        set(value) = write(
            KEY_DEFINITIONS,
            ListSerializer(StoredDefinition.serializer()),
            value?.map { StoredDefinition(it.publicId, it.title, it.dayOfWeek, it.windowStart, it.windowEnd) },
        )

    override var reminders: List<CheckInReminder>
        get() = read(KEY_REMINDERS, ListSerializer(StoredReminder.serializer())).orEmpty()
            .map { CheckInReminder(it.definitionId, it.date, Instant.fromEpochMilliseconds(it.dueAtMillis), it.isShown) }
        set(value) = write(
            KEY_REMINDERS,
            ListSerializer(StoredReminder.serializer()),
            value.map { StoredReminder(it.definitionId, it.date, it.dueAt.toEpochMilliseconds(), it.isShown) },
        )

    /** Unreadable data from another app version counts as absent. */
    private fun <T> read(key: String, serializer: KSerializer<T>): T? =
        settings.getStringOrNull(key)?.let { runCatching { Json.decodeFromString(serializer, it) }.getOrNull() }

    private fun <T> write(key: String, serializer: KSerializer<T>, value: T?) {
        if (value == null) settings.remove(key) else settings.putString(key, Json.encodeToString(serializer, value))
    }

    @Serializable
    private data class StoredLocation(val latitude: Double, val longitude: Double, val radiusMeters: Double)

    @Serializable
    private data class StoredDefinition(
        val publicId: String,
        val title: String,
        val dayOfWeek: String,
        val windowStart: String,
        val windowEnd: String,
    )

    @Serializable
    private data class StoredReminder(
        val definitionId: String,
        val date: String,
        val dueAtMillis: Long,
        val isShown: Boolean,
    )

    private companion object {
        const val KEY_LOCATION = "check_in_reminder_location"
        const val KEY_DEFINITIONS = "check_in_reminder_definitions"
        const val KEY_REMINDERS = "check_in_reminder_reminders"
    }
}

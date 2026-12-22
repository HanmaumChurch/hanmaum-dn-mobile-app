package com.hanmaum.dn.mobile.features.geofence.domain.repository

import com.hanmaum.dn.mobile.features.attendance.domain.model.AttendanceDefinition
import com.hanmaum.dn.mobile.features.geofence.domain.model.CheckInReminder
import com.hanmaum.dn.mobile.features.geofence.domain.model.ChurchLocation

/**
 * What the reminder has to remember across process death. Entering the church usually
 * wakes a process that was not running, possibly without a network connection.
 *
 * Holds the church's own data and the reminders. The member's position is never stored.
 */
interface CheckInReminderStore {
    /** The monitored church location, or null while monitoring is off. */
    var monitoredLocation: ChurchLocation?

    /** The last definitions the server sent, or null if none were ever fetched. */
    var definitions: List<AttendanceDefinition>?

    var reminders: List<CheckInReminder>
}

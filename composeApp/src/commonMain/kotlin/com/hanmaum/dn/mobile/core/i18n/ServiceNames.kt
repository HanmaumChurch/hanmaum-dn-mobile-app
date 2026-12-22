package com.hanmaum.dn.mobile.core.i18n

internal enum class ServiceName { SPECIAL_DAWN, DAWN, WEDNESDAY, SUNDAY }

/** Attendance definitions use free-text church names even when the member uses English. */
internal fun serviceName(title: String, sunday: Boolean): ServiceName? {
    val name = title.filterNot(Char::isWhitespace)
    return when {
        "특새" in name || "특별새벽" in name -> ServiceName.SPECIAL_DAWN
        "새벽" in name -> ServiceName.DAWN
        "수요" in name -> ServiceName.WEDNESDAY
        "주일" in name || sunday && "예배" in name -> ServiceName.SUNDAY
        else -> null
    }
}

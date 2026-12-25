package com.hanmaum.dn.mobile.features.member.domain.repository

/** What this device keeps about the signed-in member besides the session itself. */
interface LocalMemberData {
    fun clear()
}

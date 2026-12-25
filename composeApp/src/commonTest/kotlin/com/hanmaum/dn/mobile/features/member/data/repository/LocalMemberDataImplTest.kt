package com.hanmaum.dn.mobile.features.member.data.repository

import com.hanmaum.dn.mobile.features.profile.domain.PickedProfileImage
import com.hanmaum.dn.mobile.features.profile.domain.ProfileAvatarCache
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePreparation
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePreparer
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalMemberDataImplTest {
    @Test
    fun `clears the member and keeps the device preferences even when one cache fails`() {
        val settings = MapSettings(
            "albums_list" to "x", "album_meta_1" to "x", "attendance_last_check_in" to "x",
            "event_rsvp_handled_1" to true, "theme_mode" to "dark",
        )
        var avatarsCleared = false
        LocalMemberDataImpl(
            settings,
            object : ProfileAvatarCache {
                override fun evict(cacheKey: String) = Unit
                override fun clear() { avatarsCleared = true }
            },
            object : ProfileImagePreparer {
                override suspend fun prepare(picked: PickedProfileImage): ProfileImagePreparation = error("unused")
                override fun purgeStale() = error("disk")
            },
        ).clear()
        assertTrue(avatarsCleared)
        assertEquals(setOf("theme_mode"), settings.keys)
    }
}

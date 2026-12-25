package com.hanmaum.dn.mobile.features.member.data.repository

import com.hanmaum.dn.mobile.core.security.removeMemberData
import com.hanmaum.dn.mobile.features.member.domain.repository.LocalMemberData
import com.hanmaum.dn.mobile.features.profile.domain.ProfileAvatarCache
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePreparer
import com.russhwolf.settings.Settings

class LocalMemberDataImpl(
    private val settings: Settings,
    private val avatarCache: ProfileAvatarCache,
    private val imagePreparer: ProfileImagePreparer,
) : LocalMemberData {
    override fun clear() {
        // One cache that cannot be cleared must not keep the others.
        runCatching { imagePreparer.purgeStale() }
        runCatching { avatarCache.clear() }
        runCatching { settings.removeMemberData() }
    }
}

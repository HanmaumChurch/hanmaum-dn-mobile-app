package com.hanmaum.dn.mobile.features.profile.domain

/** Drops a superseded avatar from the image caches, so a replaced or deleted photo never reappears. */
interface ProfileAvatarCache {
    fun evict(cacheKey: String)

    /** Drops every cached avatar, so a shared device keeps no photo of the member who signed out. */
    fun clear()
}

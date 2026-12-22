package com.hanmaum.dn.mobile.core.domain.repository

/**
 * The session tokens, and nothing else.
 *
 * "Keep me signed in" and "Face ID 로그인" used to live here as well, in
 * parallel to [AuthPreferences] — two stores, two key names, one meaning. The
 * 설정 screen wrote one pair and the login and splash paths read the other, so
 * neither toggle reached the code it was supposed to steer. They now live in
 * [AuthPreferences] only.
 */
interface TokenStorage {
    fun saveAccessToken(token: String)
    fun getAccessToken(): String?
    fun saveRefreshToken(token: String?)
    fun getRefreshToken(): String?
    fun clear()

    /**
     * Swaps in refreshed tokens only if the stored pair is still the one the
     * refresh started from, as a single step with respect to login and logout.
     * Returns false, and writes nothing, when the session changed meanwhile.
     * The default is not atomic; implementations shared across threads override it.
     */
    fun replaceSessionIfUnchanged(
        expectedAccess: String?,
        expectedRefresh: String?,
        access: String,
        refresh: String?,
    ): Boolean {
        if (getAccessToken() != expectedAccess || getRefreshToken() != expectedRefresh) return false
        saveAccessToken(access)
        if (refresh != null) saveRefreshToken(refresh)
        return true
    }
}

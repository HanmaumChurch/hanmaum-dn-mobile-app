package com.hanmaum.dn.mobile.core.push

import com.russhwolf.settings.Settings

interface PushPreferences {
    /** True once the startup permission dialog has been started on this installation. */
    fun isPermissionPromptStarted(): Boolean
    fun markPermissionPromptStarted()
}

class PushPreferencesImpl(private val settings: Settings) : PushPreferences {
    override fun isPermissionPromptStarted(): Boolean = settings.getBoolean(KEY, false)
    override fun markPermissionPromptStarted() = settings.putBoolean(KEY, true)
    private companion object {
        const val KEY = "push_permission_prompt_started"
    }
}

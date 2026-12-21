package com.hanmaum.dn.mobile.core.push

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationPermissionPromptTest {

    @Test
    fun `fresh installation is asked exactly once`() {
        val prompt = NotificationPermissionPrompt(PushPreferencesImpl(MapSettings()))
        assertTrue(prompt.claim())
        assertFalse(prompt.claim())
    }

    @Test
    fun `restart after a dismissed or refused dialog does not ask again`() {
        val settings = MapSettings()
        assertTrue(NotificationPermissionPrompt(PushPreferencesImpl(settings)).claim())
        // A new process: rotation recreation, swipe-away or app restart.
        assertFalse(NotificationPermissionPrompt(PushPreferencesImpl(settings)).claim())
    }

    @Test
    fun `mark is written before the dialog answers`() {
        val preferences = PushPreferencesImpl(MapSettings())
        NotificationPermissionPrompt(preferences).claim()
        assertTrue(preferences.isPermissionPromptStarted())
    }

    @Test
    fun `answers are counted for listeners`() {
        val prompt = NotificationPermissionPrompt(PushPreferencesImpl(MapSettings()))
        prompt.onAnswered()
        assertEquals(1, prompt.answers.value)
    }
}

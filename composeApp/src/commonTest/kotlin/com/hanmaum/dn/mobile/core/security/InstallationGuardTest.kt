package com.hanmaum.dn.mobile.core.security

import com.hanmaum.dn.mobile.core.data.repository.AuthPreferencesImpl
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InstallationGuardTest {

    private val settings = MapSettings()
    private val secureStore = FakeSecureStore()
    private val vault = FakeBiometricVault()
    private val authPreferences = AuthPreferencesImpl(settings)

    private fun guard(
        settings: MapSettings = this.settings,
        secureStore: FakeSecureStore = this.secureStore,
    ) = InstallationGuard(settings, secureStore, vault, AuthPreferencesImpl(settings))

    /** What an installation leaves behind in the stores that outlive it. */
    private suspend fun anArmedInstallation() {
        secureStore.putString("access_token", "a")
        secureStore.putString("refresh_token", "r")
        vault.seal("sealed-refresh", "t", "s", "c")
        authPreferences.setBiometricEnabled(true)
    }

    @Test
    fun aFreshInstallInheritsNothing() = runTest {
        anArmedInstallation()
        // the app was deleted: plain settings went with it, the keychain did not
        val afterReinstall = MapSettings()

        guard(settings = afterReinstall, secureStore = secureStore.survivesUninstall()).enforce()

        assertFalse(AuthPreferencesImpl(afterReinstall).isBiometricEnabled(), "nobody armed this installation")
        assertNull(vault.sealed)
        assertTrue(vault.cleared)
    }

    @Test
    fun legacyUnboundSessionIsClearedOnUpgrade() = runTest {
        // Earlier builds did not bind sessions to an environment. Sign out once
        // on upgrade, including the previously armed Face ID credentials.
        anArmedInstallation()
        settings.putBoolean("token_store_installed", true)

        guard().enforce()

        assertFalse(authPreferences.isBiometricEnabled())
        assertNull(vault.sealed)
        assertNull(secureStore.getString("access_token"))
    }

    @Test
    fun changingEnvironmentClearsSessionAndVault() = runTest {
        InstallationGuard(settings, secureStore, vault, authPreferences, "st").enforce()
        anArmedInstallation()
        InstallationGuard(settings, secureStore, vault, authPreferences, "prod").enforce()
        assertNull(secureStore.getString("access_token"))
        assertNull(secureStore.getString("refresh_token"))
        assertNull(vault.sealed)
        assertFalse(authPreferences.isBiometricEnabled())
    }

    @Test
    fun environmentSwitchClearsServerCachesButPreservesDevicePreferences() {
        val st = InstallationGuard(settings, secureStore, vault, authPreferences, "st")
        st.enforce()
        val cacheKeys = listOf("albums_list", "album_meta_first", "album_meta_second",
            "attendance_last_check_in", "event_rsvp_handled_first", "event_rsvp_handled_second")
        cacheKeys.forEach { settings.putString(it, "cached") }
        settings.putString("theme_mode", "dark")

        st.enforce()
        cacheKeys.forEach { assertTrue(settings.hasKey(it)) }
        InstallationGuard(settings, secureStore, vault, authPreferences, "prod").enforce()

        cacheKeys.forEach { assertFalse(settings.hasKey(it), it) }
        assertEquals("dark", settings.getStringOrNull("theme_mode"))
    }

    @Test
    fun runningTwiceChangesNothingTheSecondTime() = runTest {
        guard().enforce()
        secureStore.putString("access_token", "same-environment-access")
        secureStore.putString("refresh_token", "same-environment-refresh")
        vault.seal("armed-later", "t", "s", "c")
        authPreferences.setBiometricEnabled(true)

        guard().enforce()

        assertTrue(authPreferences.isBiometricEnabled())
        assertEquals("armed-later", vault.sealed)
        assertEquals("same-environment-access", secureStore.getString("access_token"))
        assertEquals("same-environment-refresh", secureStore.getString("refresh_token"))
    }
}

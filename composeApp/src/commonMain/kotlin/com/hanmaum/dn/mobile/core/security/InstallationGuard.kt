package com.hanmaum.dn.mobile.core.security

import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.domain.repository.AuthPreferences
import com.russhwolf.settings.Settings

/**
 * Makes a fresh installation start with nothing.
 *
 * Both secure stores outlive the app on iOS: a Keychain item is not deleted with
 * the app that wrote it. Plain settings are. A missing marker in the plain
 * settings therefore identifies an installation that has never run — and
 * everything the Keychain still holds belongs to one that is gone.
 *
 * Without this, deleting the app and installing it again could leave Face ID
 * armed with a sealed token nobody on this installation ever put there, and the
 * login screen would offer a sign-in the member never set up (#225).
 *
 * Sessions and biometric credentials also belong to one backend/issuer. An
 * upgrade from an unbound session or a change of environment signs out once;
 * subsequent launches in the same environment preserve the session.
 */
class InstallationGuard(
    private val settings: Settings,
    private val secureStore: SecureStore,
    private val vault: BiometricVault,
    private val authPreferences: AuthPreferences,
    private val environment: String = BuildKonfig.BACKEND_URL + "|" + BuildKonfig.KEYCLOAK_URL + "/realms/" + BuildKonfig.KEYCLOAK_REALM,
) {
    fun enforce() {
        if (settings.getBoolean(KEY_INSTALLED, false) && settings.getStringOrNull(KEY_ENVIRONMENT) == environment) return

        secureStore.remove(KEY_ACCESS)
        secureStore.remove(KEY_REFRESH)
        // Prevent TokenStorageImpl from migrating an unbound legacy session back.
        settings.remove(KEY_ACCESS)
        settings.remove(KEY_REFRESH)
        // The sealed token and the switch go together: leaving either behind is
        // what produced a Face ID button on an installation that never armed one.
        vault.clear()
        authPreferences.setBiometricEnabled(false)

        // Cached server data and per-event flags belong to the previous environment.
        settings.removeMemberData()

        settings.putString(KEY_ENVIRONMENT, environment)
        settings.putBoolean(KEY_INSTALLED, true)
    }

    private companion object {
        const val KEY_ENVIRONMENT = "session_environment"
        const val KEY_INSTALLED = "token_store_installed"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
    }
}

/** Drops what was cached for one member; device preferences (language, theme, permissions) stay. */
internal fun Settings.removeMemberData() {
    keys.filter { key ->
        key == "albums_list" || key.startsWith("album_meta_") ||
            key == "attendance_last_check_in" || key.startsWith("event_rsvp_handled_")
    }.forEach(::remove)
}

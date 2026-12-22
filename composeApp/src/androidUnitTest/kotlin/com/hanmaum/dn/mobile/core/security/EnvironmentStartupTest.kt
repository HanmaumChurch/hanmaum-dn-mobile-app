package com.hanmaum.dn.mobile.core.security

import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.domain.repository.AuthPreferences
import com.hanmaum.dn.mobile.core.data.repository.AuthPreferencesImpl
import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.di.initKoin
import com.russhwolf.settings.Settings
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EnvironmentStartupTest {
    @Test
    fun startupWithoutComposeClearsForeignTokensBeforeBackgroundAccess() = runTest {
        val settings = MapSettings()
        val secureStore = FakeSecureStore()
        val vault = FakeBiometricVault()
        val preferences = AuthPreferencesImpl(settings)
        InstallationGuard(settings, secureStore, vault, preferences, "st").enforce()
        secureStore.putString("access_token", "st-access")
        secureStore.putString("refresh_token", "st-refresh")
        settings.putString("attendance_last_check_in", "2026-11-30|st-definition")
        settings.putString("access_token", "legacy-st-access")
        settings.putString("refresh_token", "legacy-st-refresh")
        val application = initKoin {
            modules(module {
                single<Settings> { settings }
                single<SecureStore> { secureStore }
                single<BiometricVault> { vault }
                single<AuthPreferences> { preferences }
            })
        }
        try {
            val tokens = application.koin.get<TokenStorage>()
            assertNull(tokens.getAccessToken())
            assertNull(tokens.getRefreshToken())
            assertNull(settings.getStringOrNull("attendance_last_check_in"))
            assertEquals(BuildKonfig.BACKEND_URL + "|" + BuildKonfig.KEYCLOAK_URL +
                "/realms/" + BuildKonfig.KEYCLOAK_REALM, settings.getStringOrNull("session_environment"))
        } finally {
            stopKoin()
        }
    }
}

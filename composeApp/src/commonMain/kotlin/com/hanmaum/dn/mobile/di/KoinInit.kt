package com.hanmaum.dn.mobile.di

import com.hanmaum.dn.mobile.core.security.InstallationGuard
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(appDeclaration: KoinAppDeclaration = {}) = startKoin {
    modules(appModule, platformModule)
    appDeclaration()
}.also { application ->
    // Application startup also serves background receivers, before Compose exists.
    application.koin.get<InstallationGuard>().enforce()
}

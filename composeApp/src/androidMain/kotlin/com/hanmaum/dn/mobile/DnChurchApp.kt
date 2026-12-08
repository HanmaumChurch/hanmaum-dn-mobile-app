package com.hanmaum.dn.mobile

import android.app.Application
import com.hanmaum.dn.mobile.core.push.ensureAnnouncementChannel
import com.hanmaum.dn.mobile.di.initKoin
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext

class DnChurchApp : Application() {
    override fun onCreate() {
        super.onCreate()

        initKoin {
            androidContext(this@DnChurchApp)
        }

        // Background pushes are rendered by FCM itself into the channel named in the
        // manifest; it has to exist before the first one arrives, whatever screen runs.
        ensureAnnouncementChannel(this, get())
    }
}

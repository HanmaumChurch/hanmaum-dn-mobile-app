package com.hanmaum.dn.mobile

import com.hanmaum.dn.mobile.di.initKoin
import com.hanmaum.dn.mobile.features.geofence.domain.GeofenceCoordinator
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform

fun initKoinIos() {
    initKoin {
        // Hier kommen keine plattformspezifischen Dinge wie androidContext rein
    }
    // iOS starts the app in the background for a region event and delivers it to a location
    // delegate, which has to exist without any screen being composed.
    KoinPlatform.getKoin().get<GeofenceCoordinator>().restore()
}
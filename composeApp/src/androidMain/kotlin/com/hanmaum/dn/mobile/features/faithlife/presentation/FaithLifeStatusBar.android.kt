package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

@Composable
internal actual fun FaithLifeStatusBar(darkSky: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, darkSky) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val previous = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = !darkSky
        onDispose { bars.isAppearanceLightStatusBars = previous }
    }
}

package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIUserInterfaceStyle

@Composable
internal actual fun LightStatusBarIcons() {
    val host = LocalUIViewController.current
    DisposableEffect(host) {
        // SwiftUI owns the status bar. Keep Compose on its existing theme while
        // the enclosing controller uses light icons against the black sky.
        val root = host.view.window?.rootViewController ?: host
        val previousRoot = root.overrideUserInterfaceStyle
        val previousHost = host.overrideUserInterfaceStyle
        if (root !== host) host.overrideUserInterfaceStyle = host.traitCollection.userInterfaceStyle
        root.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleDark
        root.setNeedsStatusBarAppearanceUpdate()
        onDispose {
            root.overrideUserInterfaceStyle = previousRoot
            host.overrideUserInterfaceStyle = previousHost
            root.setNeedsStatusBarAppearanceUpdate()
        }
    }
}

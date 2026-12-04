package com.korgnote.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

@Composable
actual fun HideStatusBar(hidden: Boolean) = Unit

/**
 * iOS draws the status bar after the window's light or dark style, so where the system's own style
 * would give the wrong bar the app sets one on its windows; where it gives the right one the
 * windows are left to the system, and follow it.
 *
 * The style is the one whose status bar reads over what the theme draws under it, which is not
 * always the theme's own: Millennium and Classic, light, are under title bars that are dark, and
 * their clock was black on navy. They take the dark style for its white status bar — and the dark
 * keyboard that comes with it; the app's own colours are the theme's whatever the window's style.
 */
@Composable
actual fun SystemBarIcons(lightStatusIcons: Boolean, lightNavigationIcons: Boolean, windowDark: Boolean?) {
    DisposableEffect(windowDark) {
        val style = when (windowDark) {
            null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            true -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            false -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows }
            .filterIsInstance<UIWindow>()
            .forEach { it.overrideUserInterfaceStyle = style }
        onDispose { }
    }
}

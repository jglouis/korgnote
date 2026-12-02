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
 * iOS draws the status bar after the window's light or dark style, so a theme that is not the
 * system's to decide sets that style on the app's windows; the standard theme, which follows the
 * system, leaves it to the system.
 *
 * The style is the one whose status bar reads over what the theme draws under it, which is not
 * always the theme's own: Millennium and Classic are light, under title bars that are dark, and
 * their clock was black on navy. They take the dark style for its white status bar — and the dark
 * keyboard that comes with it; the app's own colours are the theme's whatever the window's style.
 */
@Composable
actual fun SystemBarIcons(lightStatusIcons: Boolean, lightNavigationIcons: Boolean, fixedDark: Boolean?) {
    DisposableEffect(fixedDark, lightStatusIcons) {
        val style = when {
            fixedDark == null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            lightStatusIcons -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows }
            .filterIsInstance<UIWindow>()
            .forEach { it.overrideUserInterfaceStyle = style }
        onDispose { }
    }
}

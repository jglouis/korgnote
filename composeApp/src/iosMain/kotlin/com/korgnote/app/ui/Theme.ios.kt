package com.korgnote.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import platform.UIKit.UIScreen
import platform.UIKit.UIUserInterfaceStyle

/** No wallpaper colours here: the app keeps its own. */
@Composable
internal actual fun wallpaperColorScheme(dark: Boolean): ColorScheme? = null

internal actual val wallpaperColorsAvailable: Boolean = false

/**
 * The screen's style, which is the system's: Compose reports the window's, and the window's is the
 * app's own wherever [SystemBarIcons] has set one for the status bar's sake.
 *
 * Read again whenever the window's changes, which is at once while the window follows the system.
 * While it does not, nothing tells the app that the system has changed, so it looks: a property
 * read every second, for as long as the app is on screen.
 */
@Composable
internal actual fun systemInDarkTheme(): Boolean {
    val window = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(screenIsDark() ?: window) }
    LaunchedEffect(window) {
        while (true) {
            dark = screenIsDark() ?: window
            delay(SYSTEM_STYLE_CHECK_MS)
        }
    }
    return dark
}

/** Whether the screen's style is the dark one, or null where it does not say. */
private fun screenIsDark(): Boolean? = when (UIScreen.mainScreen.traitCollection.userInterfaceStyle) {
    UIUserInterfaceStyle.UIUserInterfaceStyleDark -> true
    UIUserInterfaceStyle.UIUserInterfaceStyleLight -> false
    else -> null
}

private const val SYSTEM_STYLE_CHECK_MS = 1000L

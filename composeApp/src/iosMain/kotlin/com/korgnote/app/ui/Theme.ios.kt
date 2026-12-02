package com.korgnote.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/** No wallpaper colours here: the app keeps its own. */
@Composable
internal actual fun wallpaperColorScheme(dark: Boolean): ColorScheme? = null

internal actual val wallpaperColorsAvailable: Boolean = false

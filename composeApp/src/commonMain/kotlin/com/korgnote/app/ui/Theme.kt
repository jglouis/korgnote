package com.korgnote.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Whether the app is in the wallpaper's colours, as Settings has it; set from the settings before
 * anything is drawn, and again when Settings saves. Observable, so the app and the widgets change
 * colour as soon as the choice is saved.
 */
object WallpaperColors {
    val on = MutableStateFlow(false)
}

/**
 * The colours the wallpaper gives, light or dark, where the platform has them (Android 12 and on);
 * null elsewhere, and the app keeps its own.
 */
@Composable
internal expect fun wallpaperColorScheme(dark: Boolean): ColorScheme?

/** Whether [wallpaperColorScheme] has colours to give here: what Settings offers the choice on. */
internal expect val wallpaperColorsAvailable: Boolean

/**
 * The app's theme: dark or light as the system is set, for Material's colours and the Org palette
 * ([OrgColors]) alike.
 *
 * Material's colours are the app's own unless [WallpaperColors] is on, and then the wallpaper's. The
 * Org palette stays the same either way: TODO green and DONE grey mean the same thing on every
 * phone, and read on either, whose backgrounds are near white or near black all the same.
 *
 * Org text is highlighted, and cached, outside composition, so when the setting changes while the
 * app is open the content is composed afresh rather than left in the other theme's colours. Android
 * recreates the activity then anyway.
 */
@Composable
fun KorgNoteTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    OrgColors.dark = dark
    val wallpaper by WallpaperColors.on.collectAsState()
    val scheme = (if (wallpaper) wallpaperColorScheme(dark) else null)
        ?: if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = scheme) {
        key(dark) { content() }
    }
}

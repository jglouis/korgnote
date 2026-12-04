package com.korgnote.app.ui

import androidx.compose.runtime.Composable

/**
 * Hides the system status bar while [hidden], for as long as this is in the composition; a swipe
 * from the edge shows it for a moment. Nothing happens where the app has no status bar of its own.
 */
@Composable
expect fun HideStatusBar(hidden: Boolean)

/**
 * Light or dark icons in the system's bars, to read over what the theme draws under them: the
 * status bar's over the top of the screen, the navigation bar's over its foot. [windowDark] is for a
 * platform whose bars can only follow the window's style: the style that gives the status bar asked
 * for, or null where the system's own already does and the window is left to follow it.
 */
@Composable
expect fun SystemBarIcons(lightStatusIcons: Boolean, lightNavigationIcons: Boolean, windowDark: Boolean?)

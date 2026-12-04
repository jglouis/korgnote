package com.korgnote.app.ui

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils

@Composable
internal actual fun wallpaperColorScheme(dark: Boolean): ColorScheme? {
    if (!wallpaperColorsAvailable) return null
    val context = LocalContext.current
    if (rolesLagBehindPalette(context)) return paletteColorScheme(context, dark)
    return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

internal actual val wallpaperColorsAvailable: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The system's own mode is what Compose reports here. */
@Composable
internal actual fun systemInDarkTheme(): Boolean = isSystemInDarkTheme()

/**
 * Whether Android's colour roles (14 and on: `system_primary_light` and the rest, which Compose's
 * dynamic schemes read there) are not the wallpaper's, while its tonal palettes (12 and on:
 * `system_accent1_600` and the rest) are.
 *
 * Samsung's One UI keeps the roles at Android's own blue whatever palette is chosen, and changes
 * only the tonal palettes: the launcher and the widgets, which read those, took the wallpaper's
 * colours and the app did not. Where Android fills in both, as on a Pixel, the primary role is the
 * tonal palette's tone 40, `system_accent1_600`, and the roles are what to read.
 */
private fun rolesLagBehindPalette(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        context.getColor(android.R.color.system_primary_light) != context.getColor(android.R.color.system_accent1_600)

/**
 * The wallpaper's colours from Android's tonal palettes alone, each role at its tone as Material 3
 * sets it out, as Compose does itself before Android 14. A tone Android has no colour for, as the
 * surfaces' 94 or 12, is the palette's own colour at that lightness: a tone is L* in CIELAB.
 */
@RequiresApi(Build.VERSION_CODES.S)
private fun paletteColorScheme(context: Context, dark: Boolean): ColorScheme {
    val primary = TonalPalette.primary(context)
    val secondary = TonalPalette.secondary(context)
    val tertiary = TonalPalette.tertiary(context)
    val neutral = TonalPalette.neutral(context)
    val neutralVariant = TonalPalette.neutralVariant(context)
    return if (dark) {
        darkColorScheme(
            primary = primary.tone(80),
            onPrimary = primary.tone(20),
            primaryContainer = primary.tone(30),
            onPrimaryContainer = primary.tone(90),
            inversePrimary = primary.tone(40),
            secondary = secondary.tone(80),
            onSecondary = secondary.tone(20),
            secondaryContainer = secondary.tone(30),
            onSecondaryContainer = secondary.tone(90),
            tertiary = tertiary.tone(80),
            onTertiary = tertiary.tone(20),
            tertiaryContainer = tertiary.tone(30),
            onTertiaryContainer = tertiary.tone(90),
            background = neutral.tone(6),
            onBackground = neutral.tone(90),
            surface = neutral.tone(6),
            onSurface = neutral.tone(90),
            surfaceVariant = neutralVariant.tone(30),
            onSurfaceVariant = neutralVariant.tone(80),
            surfaceTint = primary.tone(80),
            inverseSurface = neutral.tone(90),
            inverseOnSurface = neutral.tone(20),
            outline = neutralVariant.tone(60),
            outlineVariant = neutralVariant.tone(30),
            scrim = neutral.tone(0),
            surfaceBright = neutral.tone(24),
            surfaceDim = neutral.tone(6),
            surfaceContainer = neutral.tone(12),
            surfaceContainerHigh = neutral.tone(17),
            surfaceContainerHighest = neutral.tone(22),
            surfaceContainerLow = neutral.tone(10),
            surfaceContainerLowest = neutral.tone(4),
        )
    } else {
        lightColorScheme(
            primary = primary.tone(40),
            onPrimary = primary.tone(100),
            primaryContainer = primary.tone(90),
            onPrimaryContainer = primary.tone(10),
            inversePrimary = primary.tone(80),
            secondary = secondary.tone(40),
            onSecondary = secondary.tone(100),
            secondaryContainer = secondary.tone(90),
            onSecondaryContainer = secondary.tone(10),
            tertiary = tertiary.tone(40),
            onTertiary = tertiary.tone(100),
            tertiaryContainer = tertiary.tone(90),
            onTertiaryContainer = tertiary.tone(10),
            background = neutral.tone(98),
            onBackground = neutral.tone(10),
            surface = neutral.tone(98),
            onSurface = neutral.tone(10),
            surfaceVariant = neutralVariant.tone(90),
            onSurfaceVariant = neutralVariant.tone(30),
            surfaceTint = primary.tone(40),
            inverseSurface = neutral.tone(20),
            inverseOnSurface = neutral.tone(95),
            outline = neutralVariant.tone(50),
            outlineVariant = neutralVariant.tone(80),
            scrim = neutral.tone(0),
            surfaceBright = neutral.tone(98),
            surfaceDim = neutral.tone(87),
            surfaceContainer = neutral.tone(94),
            surfaceContainerHigh = neutral.tone(92),
            surfaceContainerHighest = neutral.tone(90),
            surfaceContainerLow = neutral.tone(96),
            surfaceContainerLowest = neutral.tone(100),
        )
    }
}

/**
 * One of Android's tonal palettes: [shades] are its colours from tone 100 to tone 0, as Android
 * names them, `_0` to `_1000`. A tone Android has is read as it is; one it has not is the palette's
 * tone 50 at that lightness.
 */
@RequiresApi(Build.VERSION_CODES.S)
private class TonalPalette(private val context: Context, private val shades: IntArray) {
    fun tone(tone: Int): Color {
        val index = SHADES.indexOf(1000 - tone * 10)
        if (index >= 0) return Color(context.getColor(shades[index]))
        val lab = DoubleArray(3)
        ColorUtils.colorToLAB(context.getColor(shades[SHADES.indexOf(500)]), lab)
        return Color(ColorUtils.LABToColor(tone.toDouble(), lab[1], lab[2]))
    }

    companion object {
        private val SHADES = intArrayOf(0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)

        fun primary(context: Context) = TonalPalette(
            context,
            intArrayOf(
                android.R.color.system_accent1_0,
                android.R.color.system_accent1_10,
                android.R.color.system_accent1_50,
                android.R.color.system_accent1_100,
                android.R.color.system_accent1_200,
                android.R.color.system_accent1_300,
                android.R.color.system_accent1_400,
                android.R.color.system_accent1_500,
                android.R.color.system_accent1_600,
                android.R.color.system_accent1_700,
                android.R.color.system_accent1_800,
                android.R.color.system_accent1_900,
                android.R.color.system_accent1_1000,
            ),
        )
        fun secondary(context: Context) = TonalPalette(
            context,
            intArrayOf(
                android.R.color.system_accent2_0,
                android.R.color.system_accent2_10,
                android.R.color.system_accent2_50,
                android.R.color.system_accent2_100,
                android.R.color.system_accent2_200,
                android.R.color.system_accent2_300,
                android.R.color.system_accent2_400,
                android.R.color.system_accent2_500,
                android.R.color.system_accent2_600,
                android.R.color.system_accent2_700,
                android.R.color.system_accent2_800,
                android.R.color.system_accent2_900,
                android.R.color.system_accent2_1000,
            ),
        )
        fun tertiary(context: Context) = TonalPalette(
            context,
            intArrayOf(
                android.R.color.system_accent3_0,
                android.R.color.system_accent3_10,
                android.R.color.system_accent3_50,
                android.R.color.system_accent3_100,
                android.R.color.system_accent3_200,
                android.R.color.system_accent3_300,
                android.R.color.system_accent3_400,
                android.R.color.system_accent3_500,
                android.R.color.system_accent3_600,
                android.R.color.system_accent3_700,
                android.R.color.system_accent3_800,
                android.R.color.system_accent3_900,
                android.R.color.system_accent3_1000,
            ),
        )
        fun neutral(context: Context) = TonalPalette(
            context,
            intArrayOf(
                android.R.color.system_neutral1_0,
                android.R.color.system_neutral1_10,
                android.R.color.system_neutral1_50,
                android.R.color.system_neutral1_100,
                android.R.color.system_neutral1_200,
                android.R.color.system_neutral1_300,
                android.R.color.system_neutral1_400,
                android.R.color.system_neutral1_500,
                android.R.color.system_neutral1_600,
                android.R.color.system_neutral1_700,
                android.R.color.system_neutral1_800,
                android.R.color.system_neutral1_900,
                android.R.color.system_neutral1_1000,
            ),
        )
        fun neutralVariant(context: Context) = TonalPalette(
            context,
            intArrayOf(
                android.R.color.system_neutral2_0,
                android.R.color.system_neutral2_10,
                android.R.color.system_neutral2_50,
                android.R.color.system_neutral2_100,
                android.R.color.system_neutral2_200,
                android.R.color.system_neutral2_300,
                android.R.color.system_neutral2_400,
                android.R.color.system_neutral2_500,
                android.R.color.system_neutral2_600,
                android.R.color.system_neutral2_700,
                android.R.color.system_neutral2_800,
                android.R.color.system_neutral2_900,
                android.R.color.system_neutral2_1000,
            ),
        )
    }
}

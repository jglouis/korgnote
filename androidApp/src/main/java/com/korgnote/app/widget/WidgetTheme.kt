package com.korgnote.app.widget

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.color.colorProviders
import com.korgnote.app.ui.WallpaperColors

/**
 * The widgets' colours: the app's own, as the app is, or the wallpaper's when Settings says so and
 * Android has them (12 and on). Follows the setting while a widget is on screen: saving it in
 * Settings redraws the widgets in the other colours.
 */
@Composable
fun WidgetTheme(content: @Composable () -> Unit) {
    val wallpaper by WallpaperColors.on.collectAsState()
    // Glance's own colours are the wallpaper's where Android has them.
    if (wallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme(content = content)
    else GlanceTheme(colors = AppWidgetColors, content = content)
}

/** The app's light and dark colours, as [com.korgnote.app.ui.KorgNoteTheme] has them, for each role a widget may use. */
private val AppWidgetColors: ColorProviders = run {
    val light = lightColorScheme()
    val dark = darkColorScheme()
    fun role(of: ColorScheme.() -> Color) = ColorProvider(day = light.of(), night = dark.of())
    colorProviders(
        primary = role { primary },
        onPrimary = role { onPrimary },
        primaryContainer = role { primaryContainer },
        onPrimaryContainer = role { onPrimaryContainer },
        secondary = role { secondary },
        onSecondary = role { onSecondary },
        secondaryContainer = role { secondaryContainer },
        onSecondaryContainer = role { onSecondaryContainer },
        tertiary = role { tertiary },
        onTertiary = role { onTertiary },
        tertiaryContainer = role { tertiaryContainer },
        onTertiaryContainer = role { onTertiaryContainer },
        error = role { error },
        errorContainer = role { errorContainer },
        onError = role { onError },
        onErrorContainer = role { onErrorContainer },
        background = role { background },
        onBackground = role { onBackground },
        surface = role { surface },
        onSurface = role { onSurface },
        surfaceVariant = role { surfaceVariant },
        onSurfaceVariant = role { onSurfaceVariant },
        outline = role { outline },
        inverseOnSurface = role { inverseOnSurface },
        inverseSurface = role { inverseSurface },
        inversePrimary = role { inversePrimary },
        // The card a widget is drawn on: Settings' cards, a step off the page.
        widgetBackground = role { surfaceContainer },
    )
}

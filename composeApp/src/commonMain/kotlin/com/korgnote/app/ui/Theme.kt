package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korgnote.app.data.SettingsRepository
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.jetbrains_mono_bold
import korgnote.composeapp.generated.resources.jetbrains_mono_italic
import korgnote.composeapp.generated.resources.jetbrains_mono_regular
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.Font
import org.koin.mp.KoinPlatform

/**
 * Whether the app takes its colours from the wallpaper, as Settings has it — all of them for the
 * standard theme, the accent for the others; set from the
 * settings before anything is drawn, and again when Settings saves. Observable, so the app and the
 * widgets change colour as soon as the choice is saved.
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

/**
 * Whether the system itself is in its dark mode. Not what the window is: where the app sets its
 * windows' style for the status bar's sake, that would say what the app had just set.
 */
@Composable
internal expect fun systemInDarkTheme(): Boolean

/** Whether [wallpaperColorScheme] has colours to give here: what Settings offers the choice on. */
internal expect val wallpaperColorsAvailable: Boolean

/**
 * Whether the app is light or dark: as the system is, or one of the two whatever the system says.
 * Chosen in Settings and kept per device, for every theme alike.
 */
enum class ThemeMode {
    System, Light, Dark;

    /** Whether this is dark, on a system that [systemDark] says is. */
    fun dark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }

    companion object {
        /**
         * The mode stored as [name]. With none stored, [theme]'s own: the app had no such choice
         * once, and each theme but the standard one was drawn one way, so whoever chose one then
         * keeps the look they chose until they say otherwise.
         */
        fun stored(name: String?, theme: AppTheme): ThemeMode = entries.firstOrNull { it.name == name } ?: theme.designed
    }
}

/**
 * The looks the app can take, chosen in Settings and kept per device. Each has a light and a dark
 * side ([ThemeMode]); [designed] is the one its design was first drawn in.
 */
enum class AppTheme(val designed: ThemeMode) {
    /** Material's own colours. */
    Standard(ThemeMode.System),

    /** Green on black in a monospaced font, as in a terminal; ink on paper when light. */
    Terminal(ThemeMode.Dark),

    /** Frosted panels floating over soft colour; smoked ones over deep colour when dark. */
    Glass(ThemeMode.Light),

    /** Title bars and a taskbar over task panes, after desktops around the year 2000: blue, or the wallpaper's accent. */
    Millennium(ThemeMode.Light),

    /** Grey bevelled windows and buttons, after desktops of the 90s; charcoal ones when dark. */
    Classic(ThemeMode.Light);

    /**
     * Whether the system's status bar icons go light, over a dark bar at the top: the desktop
     * themes' title bars are dark in either mode.
     */
    fun lightStatusIcons(dark: Boolean): Boolean = this == Millennium || this == Classic || dark

    /** The same for the navigation bar's, over the foot of the screen: Millennium's taskbar is dark in either mode. */
    fun lightNavigationIcons(dark: Boolean): Boolean = this == Millennium || dark

    companion object {
        /** The theme stored as [name], or [Standard] for none or one this version does not know. */
        fun named(name: String?): AppTheme = entries.firstOrNull { it.name == name } ?: Standard
    }
}

/**
 * The theme in use and its mode, read once from the settings and changed when Settings saves
 * others. Observable: [KorgNoteTheme] follows them, so a new choice shows at once.
 */
object AppThemes {
    private val settings get() = KoinPlatform.getKoinOrNull()?.getOrNull<SettingsRepository>()
    private val state by lazy { mutableStateOf(AppTheme.named(settings?.getTheme())) }
    private val modeState by lazy { mutableStateOf(ThemeMode.stored(settings?.getThemeMode(), AppTheme.named(settings?.getTheme()))) }

    var chosen: AppTheme
        get() = state.value
        set(value) {
            state.value = value
        }

    var mode: ThemeMode
        get() = modeState.value
        set(value) {
            modeState.value = value
        }
}

/** The theme being drawn, for the parts of the app whose look is more than colour and type. */
val LocalAppTheme = staticCompositionLocalOf { AppTheme.Standard }

/**
 * Fonts the highlighting needs outside composition, where it is built and cached; set with
 * [OrgColors] by [KorgNoteTheme].
 */
object ThemeFonts {
    /** The theme's font for code, verbatim text and tables. */
    var monospace: FontFamily = FontFamily.Monospace
        internal set
}

/**
 * The app's theme: [theme]'s colours, type and shapes for Material and the Org palette ([OrgColors])
 * alike, light or [dark] as Settings has it ([AppThemes.mode]), which may be as the system is.
 *
 * The standard theme's Material colours are the app's own unless [WallpaperColors] is on, and then
 * the wallpaper's; the other themes then take the wallpaper's accent, and keep the rest of their
 * design. The Org palette stays the same either way: TODO green and DONE grey mean the same
 * thing on every phone, and read on either, whose backgrounds are near white or near black all the
 * same.
 *
 * Org text is highlighted, and cached, outside composition, so when the theme or the mode
 * changes while the app is open the content is composed afresh rather than left in the other
 * theme's colours. Android recreates the activity for the system's mode anyway.
 */
@Composable
fun KorgNoteTheme(
    theme: AppTheme = AppThemes.chosen,
    dark: Boolean = AppThemes.mode.dark(systemInDarkTheme()),
    content: @Composable () -> Unit,
) {
    val mono = if (theme == AppTheme.Terminal) jetBrainsMono() else FontFamily.Monospace
    // What the screens remember across being composed afresh, below: where a note is scrolled to,
    // the calendar's filter, the tab. Without it a new theme put the open note back at its top.
    val remembered = rememberSaveableStateHolder()
    OrgColors.dark = dark
    OrgColors.palette = orgPaletteOf(theme, dark)
    ThemeFonts.monospace = mono
    val lightStatusIcons = theme.lightStatusIcons(dark)
    SystemBarIcons(
        lightStatusIcons = lightStatusIcons,
        lightNavigationIcons = theme.lightNavigationIcons(dark),
        // Left to the system where that gives the same bar, so that it still follows the system.
        windowDark = lightStatusIcons.takeIf { it != systemInDarkTheme() },
    )
    val wallpaper by WallpaperColors.on.collectAsState()
    // The wallpaper's colours: all of them for the standard theme, the accent alone for the others.
    val wallpaperScheme = if (wallpaper) wallpaperColorScheme(dark) else null
    val accent = wallpaperScheme?.takeIf { theme != AppTheme.Standard }
    // What white is written on, bars and what is chosen: the wallpaper's deep tone, which a dark
    // scheme keeps as its inverse.
    val deep = accent?.let { if (dark) it.inversePrimary else it.primary }
    ClassicColors.wallpaper = deep.takeIf { theme == AppTheme.Classic }
    MillenniumColors.wallpaper = deep.takeIf { theme == AppTheme.Millennium }
    GlassColors.wallpaperGlows = accent?.takeIf { theme == AppTheme.Glass }?.let {
        if (dark) {
            listOf(it.primaryContainer, it.tertiaryContainer, it.secondaryContainer, it.inversePrimary.mixed(Color.Black, 0.3f))
        } else {
            listOf(it.inversePrimary, it.tertiary.mixed(Color.White, 0.55f), it.secondary.mixed(Color.White, 0.5f), it.primary.mixed(Color.White, 0.6f))
        }
    }
    MaterialTheme(
        colorScheme = when {
            theme == AppTheme.Standard -> wallpaperScheme ?: colorSchemeOf(theme, dark)
            accent != null -> colorSchemeOf(theme, dark).accented(theme, dark, accent)
            else -> colorSchemeOf(theme, dark)
        },
        shapes = shapesOf(theme),
        typography = typographyOf(theme, mono),
    ) {
        // The text's colour too, for whatever is drawn on no container that could say it: glass
        // has none under it, and the text there was Compose's black whatever the ground.
        CompositionLocalProvider(LocalAppTheme provides theme, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            // The font too: on the web it arrives after the first frame, and what was laid out
            // before it — a table's cells, the editor's lines — holds the one that stood in for it.
            val look = listOf(theme, dark, accent?.primary, mono)
            var drawn by remember { mutableStateOf(look) }
            if (drawn == look) {
                remembered.SaveableStateProvider("content") { content() }
            } else {
                // A frame with nothing in it: the content leaves, which is when what it remembers
                // is kept, and comes back in the new look with it. Composed afresh in place, it
                // would start before the old had been kept, with nothing.
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                SideEffect { drawn = look }
            }
        }
    }
}

/** The same family while its fonts are the same, so that it can tell when one has loaded. */
@Composable
private fun jetBrainsMono(): FontFamily {
    val regular = Font(Res.font.jetbrains_mono_regular, FontWeight.Normal)
    val bold = Font(Res.font.jetbrains_mono_bold, FontWeight.Bold)
    val italic = Font(Res.font.jetbrains_mono_italic, FontWeight.Normal, FontStyle.Italic)
    return remember(regular, bold, italic) { FontFamily(regular, bold, italic) }
}

private fun colorSchemeOf(theme: AppTheme, dark: Boolean): ColorScheme = when (theme) {
    AppTheme.Standard -> if (dark) darkColorScheme() else lightColorScheme()
    AppTheme.Terminal -> if (dark) darkColorScheme(
        primary = Color(0xFF7EE787),
        onPrimary = Color(0xFF0B0D0B),
        primaryContainer = Color(0xFF1D3A22),
        onPrimaryContainer = Color(0xFF7EE787),
        inversePrimary = Color(0xFF2E7D32),
        secondary = Color(0xFFFFD580),
        onSecondary = Color(0xFF0B0D0B),
        secondaryContainer = Color(0xFF3A3220),
        onSecondaryContainer = Color(0xFFFFD580),
        tertiary = Color(0xFFD2A8FF),
        onTertiary = Color(0xFF0B0D0B),
        tertiaryContainer = Color(0xFF2F2340),
        onTertiaryContainer = Color(0xFFD2A8FF),
        background = Color(0xFF0B0D0B),
        onBackground = Color(0xFFCFD8CC),
        surface = Color(0xFF0B0D0B),
        onSurface = Color(0xFFCFD8CC),
        surfaceVariant = Color(0xFF1A201A),
        onSurfaceVariant = Color(0xFF8A978A),
        surfaceTint = Color(0xFF7EE787),
        inverseSurface = Color(0xFFCFD8CC),
        inverseOnSurface = Color(0xFF0B0D0B),
        error = Color(0xFFFF7B72),
        onError = Color(0xFF0B0D0B),
        errorContainer = Color(0xFF3D1614),
        onErrorContainer = Color(0xFFFFB4AB),
        outline = Color(0xFF8A978A),
        outlineVariant = Color(0xFF263026),
        scrim = Color.Black,
        surfaceBright = Color(0xFF242C24),
        surfaceDim = Color(0xFF0B0D0B),
        surfaceContainerLowest = Color(0xFF080A08),
        surfaceContainerLow = Color(0xFF101310),
        surfaceContainer = Color(0xFF121612),
        surfaceContainerHigh = Color(0xFF182018),
        surfaceContainerHighest = Color(0xFF1E271E),
    ) else lightColorScheme(
        primary = Color(0xFF17752F),
        onPrimary = Color(0xFFF6F7F1),
        primaryContainer = Color(0xFFCFE8D2),
        onPrimaryContainer = Color(0xFF0F5A23),
        inversePrimary = Color(0xFF7EE787),
        secondary = Color(0xFF855600),
        onSecondary = Color(0xFFF6F7F1),
        secondaryContainer = Color(0xFFF0E3C4),
        onSecondaryContainer = Color(0xFF5E3C00),
        tertiary = Color(0xFF7641D3),
        onTertiary = Color(0xFFF6F7F1),
        tertiaryContainer = Color(0xFFE6DBFA),
        onTertiaryContainer = Color(0xFF4F2A99),
        background = Color(0xFFF6F7F1),
        onBackground = Color(0xFF1F261F),
        surface = Color(0xFFF6F7F1),
        onSurface = Color(0xFF1F261F),
        surfaceVariant = Color(0xFFE3E7DC),
        onSurfaceVariant = Color(0xFF586358),
        surfaceTint = Color(0xFF17752F),
        inverseSurface = Color(0xFF1F261F),
        inverseOnSurface = Color(0xFFF6F7F1),
        error = Color(0xFFC21F2A),
        onError = Color(0xFFF6F7F1),
        errorContainer = Color(0xFFFBDAD8),
        onErrorContainer = Color(0xFF8A1620),
        outline = Color(0xFF586358),
        outlineVariant = Color(0xFFC5CDBE),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFDDE2D5),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF1F3EA),
        surfaceContainer = Color(0xFFEAEDE3),
        surfaceContainerHigh = Color(0xFFE3E7DC),
        surfaceContainerHighest = Color(0xFFDDE2D5),
    )
    AppTheme.Glass -> if (!dark) lightColorScheme(
        primary = Color(0xFF0A5AD6),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF0A4FBD),
        inversePrimary = Color(0xFF9CC8FF),
        secondary = Color(0xFF45465A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE3E5F0),
        onSecondaryContainer = Color(0xFF1C1C1E),
        tertiary = Color(0xFF6A4BC4),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE9E0FF),
        onTertiaryContainer = Color(0xFF3B2585),
        background = Color(0xFFEEF1F8),
        onBackground = Color(0xFF1C1C1E),
        surface = Color(0xFFF7F8FC),
        onSurface = Color(0xFF1C1C1E),
        surfaceVariant = Color(0xFFE6E9F2),
        onSurfaceVariant = Color(0xFF45465A),
        surfaceTint = Color(0xFF0A5AD6),
        inverseSurface = Color(0xFF2C2D33),
        inverseOnSurface = Color(0xFFF2F3F8),
        error = Color(0xFFC0261B),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFFA01D14),
        outline = Color(0xFF66677A),
        outlineVariant = Color(0xFFD3D7E3),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFDDE1EB),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF4F6FB),
        surfaceContainer = Color(0xFFEFF2F8),
        surfaceContainerHigh = Color(0xFFE9ECF4),
        surfaceContainerHighest = Color(0xFFE3E7F0),
    ) else darkColorScheme(
        primary = Color(0xFF93BFFF),
        onPrimary = Color(0xFF0A2A5E),
        primaryContainer = Color(0xFF1F3F7A),
        onPrimaryContainer = Color(0xFFBCD6FF),
        inversePrimary = Color(0xFF2A6AD8),
        secondary = Color(0xFFB7BACB),
        onSecondary = Color(0xFF1C1C1E),
        secondaryContainer = Color(0xFF34374A),
        onSecondaryContainer = Color(0xFFF2F3F8),
        tertiary = Color(0xFFC4AEFF),
        onTertiary = Color(0xFF2A1866),
        tertiaryContainer = Color(0xFF3D2B80),
        onTertiaryContainer = Color(0xFFE0D2FF),
        background = Color(0xFF0D0F17),
        onBackground = Color(0xFFF2F3F8),
        surface = Color(0xFF14161F),
        onSurface = Color(0xFFF2F3F8),
        surfaceVariant = Color(0xFF2A2D3C),
        onSurfaceVariant = Color(0xFFB7BACB),
        surfaceTint = Color(0xFF93BFFF),
        inverseSurface = Color(0xFFE6E8F0),
        inverseOnSurface = Color(0xFF1C1C1E),
        error = Color(0xFFFF9D93),
        onError = Color(0xFF5A0D07),
        errorContainer = Color(0xFF6E1A13),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF8D91A6),
        outlineVariant = Color(0xFF3A3D4E),
        scrim = Color.Black,
        surfaceBright = Color(0xFF34374A),
        surfaceDim = Color(0xFF0D0F17),
        surfaceContainerLowest = Color(0xFF0A0B11),
        surfaceContainerLow = Color(0xFF181A24),
        surfaceContainer = Color(0xFF1D1F2A),
        surfaceContainerHigh = Color(0xFF242735),
        surfaceContainerHighest = Color(0xFF2C2F3F),
    )
    AppTheme.Millennium -> if (!dark) lightColorScheme(
        primary = Color(0xFF215DC6),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF0B3FBF),
        inversePrimary = Color(0xFF9DBBF2),
        secondary = Color(0xFFB45300),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE2C2),
        onSecondaryContainer = Color(0xFF7A2E00),
        tertiary = Color(0xFF2F7A1D),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD5F2C8),
        onTertiaryContainer = Color(0xFF1C4E10),
        background = Color(0xFFECE9D8),
        onBackground = Color.Black,
        surface = Color.White,
        onSurface = Color.Black,
        surfaceVariant = Color(0xFFECE9D8),
        onSurfaceVariant = Color(0xFF444444),
        surfaceTint = Color(0xFF215DC6),
        inverseSurface = Color(0xFF2B2B2B),
        inverseOnSurface = Color(0xFFFFFFE1),
        error = Color(0xFFC3330D),
        onError = Color.White,
        errorContainer = Color(0xFFFFD9D6),
        onErrorContainer = Color(0xFFA30000),
        outline = Color(0xFF5A5A5A),
        outlineVariant = Color(0xFFC5C2B2),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFE3E0CF),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFBFAF4),
        surfaceContainer = Color(0xFFF4F2E8),
        surfaceContainerHigh = Color(0xFFECE9D8),
        surfaceContainerHighest = Color(0xFFE3E0CF),
    ) else darkColorScheme(
        primary = Color(0xFF8FB4FF),
        onPrimary = Color(0xFF062A6E),
        primaryContainer = Color(0xFF1B3566),
        onPrimaryContainer = Color(0xFFB3CCFF),
        inversePrimary = Color(0xFF215DC6),
        secondary = Color(0xFFFFA24D),
        onSecondary = Color(0xFF4A2200),
        secondaryContainer = Color(0xFF4D2D12),
        onSecondaryContainer = Color(0xFFFFC79E),
        tertiary = Color(0xFF7FD46A),
        onTertiary = Color(0xFF0F3A05),
        tertiaryContainer = Color(0xFF1F4A14),
        onTertiaryContainer = Color(0xFFBFF0B0),
        background = Color(0xFF2E2D29),
        onBackground = Color(0xFFECE9DF),
        surface = Color(0xFF1B1C20),
        onSurface = Color(0xFFECE9DF),
        surfaceVariant = Color(0xFF2E2D29),
        onSurfaceVariant = Color(0xFFBDB9AD),
        surfaceTint = Color(0xFF8FB4FF),
        inverseSurface = Color(0xFFECE9DF),
        inverseOnSurface = Color(0xFF2B2B2B),
        error = Color(0xFFFF8A80),
        onError = Color(0xFF5A0A00),
        errorContainer = Color(0xFF55201C),
        onErrorContainer = Color(0xFFFFB4AB),
        outline = Color(0xFFA39F93),
        outlineVariant = Color(0xFF4A4941),
        scrim = Color.Black,
        surfaceBright = Color(0xFF3A3934),
        surfaceDim = Color(0xFF141518),
        surfaceContainerLowest = Color(0xFF141518),
        surfaceContainerLow = Color(0xFF222226),
        surfaceContainer = Color(0xFF28282A),
        surfaceContainerHigh = Color(0xFF2E2D29),
        surfaceContainerHighest = Color(0xFF3A3934),
    )
    AppTheme.Classic -> if (!dark) lightColorScheme(
        primary = Color(0xFF000080),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFC6CCEA),
        onPrimaryContainer = Color(0xFF000080),
        inversePrimary = Color(0xFF8C9BE6),
        secondary = Color(0xFF006A6A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDFDFDF),
        onSecondaryContainer = Color.Black,
        tertiary = Color(0xFF800080),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEBD3EB),
        onTertiaryContainer = Color(0xFF550055),
        background = Color(0xFFC0C0C0),
        onBackground = Color.Black,
        surface = Color.White,
        onSurface = Color.Black,
        surfaceVariant = Color(0xFFDFDFDF),
        onSurfaceVariant = Color(0xFF404040),
        surfaceTint = Color(0xFF000080),
        inverseSurface = Color.Black,
        inverseOnSurface = Color(0xFFFFFFE1),
        error = Color(0xFFA00000),
        onError = Color.White,
        errorContainer = Color(0xFFFFFFE1),
        onErrorContainer = Color(0xFFA00000),
        outline = Color(0xFF555555),
        outlineVariant = Color(0xFFC0C0C0),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFC0C0C0),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF4F4F4),
        surfaceContainer = Color(0xFFDFDFDF),
        surfaceContainerHigh = Color(0xFFC0C0C0),
        surfaceContainerHighest = Color(0xFFC0C0C0),
    ) else darkColorScheme(
        primary = Color(0xFF9AA8FF),
        onPrimary = Color(0xFF000050),
        primaryContainer = Color(0xFF26308A),
        onPrimaryContainer = Color(0xFFDDE1FF),
        inversePrimary = Color(0xFF000080),
        secondary = Color(0xFF5CC8C8),
        onSecondary = Color(0xFF003737),
        secondaryContainer = Color(0xFF565656),
        onSecondaryContainer = Color(0xFFE4E4E4),
        tertiary = Color(0xFFE69AE6),
        onTertiary = Color(0xFF4A004A),
        tertiaryContainer = Color(0xFF5A2A5A),
        onTertiaryContainer = Color(0xFFF5D5F5),
        background = Color(0xFF3C3C3C),
        onBackground = Color(0xFFE4E4E4),
        surface = Color(0xFF121212),
        onSurface = Color(0xFFE4E4E4),
        surfaceVariant = Color(0xFF2E2E2E),
        onSurfaceVariant = Color(0xFFB4B4B4),
        surfaceTint = Color(0xFF9AA8FF),
        inverseSurface = Color(0xFFFFFFE1),
        inverseOnSurface = Color.Black,
        error = Color(0xFFFF7B7B),
        onError = Color(0xFF4A0000),
        errorContainer = Color(0xFF3A3612),
        onErrorContainer = Color(0xFFFF7B7B),
        outline = Color(0xFF9A9A9A),
        outlineVariant = Color(0xFF3C3C3C),
        scrim = Color.Black,
        surfaceBright = Color(0xFF4A4A4A),
        surfaceDim = Color(0xFF3C3C3C),
        surfaceContainerLowest = Color(0xFF121212),
        surfaceContainerLow = Color(0xFF1C1C1C),
        surfaceContainer = Color(0xFF2E2E2E),
        surfaceContainerHigh = Color(0xFF3C3C3C),
        surfaceContainerHighest = Color(0xFF3C3C3C),
    )
}

/**
 * These colours with the accent the wallpaper gives ([wallpaper], light or [dark] as the theme is)
 * in place of the design's: what marks the chosen, the prompt, the bars. The backgrounds, the text
 * and the Org palette stay the design's, so the theme is still itself, and still reads.
 */
private fun ColorScheme.accented(theme: AppTheme, dark: Boolean, wallpaper: ColorScheme): ColorScheme = when {
    theme == AppTheme.Standard -> this
    // On a dark ground the wallpaper's light tone, on a light one its deep tone: the wallpaper's
    // scheme has each where the theme's own has it, under the design's own text on the accent.
    dark || theme == AppTheme.Terminal -> copy(
        primary = wallpaper.primary,
        primaryContainer = wallpaper.primaryContainer,
        onPrimaryContainer = if (dark && theme == AppTheme.Terminal) wallpaper.primary else wallpaper.onPrimaryContainer,
        inversePrimary = wallpaper.inversePrimary,
        surfaceTint = wallpaper.primary,
    )
    theme == AppTheme.Glass || theme == AppTheme.Millennium -> copy(
        primary = wallpaper.primary,
        primaryContainer = wallpaper.primaryContainer,
        onPrimaryContainer = wallpaper.primary.mixed(Color.Black, 0.2f),
        inversePrimary = wallpaper.inversePrimary,
        surfaceTint = wallpaper.primary,
    )
    // As dark as the navy it stands in for, so white still reads on it.
    else -> wallpaper.primary.mixed(Color.Black, 0.3f).let { accent ->
        copy(primary = accent, primaryContainer = wallpaper.primaryContainer, onPrimaryContainer = accent, surfaceTint = accent)
    }
}

private fun orgPaletteOf(theme: AppTheme, dark: Boolean): OrgPalette = when (theme) {
    AppTheme.Standard -> if (dark) OrgPalette.Dark else OrgPalette.Light
    // The GitHub dark tokens are the terminal's already; the rest after its design.
    AppTheme.Terminal -> if (dark) OrgPalette.Dark.copy(
        todo = Color(0xFFFFA657),
        done = Color(0xFF8A978A),
        planning = Color(0xFF8A978A),
        keyword = Color(0xFF8A978A),
        checkbox = Color(0xFF79C0FF),
        stars = Color(0xFF5F6F5F),
        tag = Color(0xFFD2A8FF),
        priority = Color(0xFFFF7B72),
        statistics = Color(0xFF8A978A),
        link = Color(0xFF79C0FF),
        timestamp = Color(0xFFA5D6FF),
        code = Color(0xFFF2CC60),
        verbatim = Color(0xFFA5E075),
        markup = Color(0xFF5F6F5F),
        bullet = Color(0xFF7EE787),
        descriptionTerm = Color(0xFFCFD8CC),
        blockDelimiter = Color(0xFF8A978A),
        blockBackground = Color(0xFF121612),
        drawer = Color(0xFF8A978A),
        comment = Color(0xFF8A978A),
        table = Color(0xFFCFD8CC),
        tableRule = Color(0xFF5F6F5F),
        footnote = Color(0xFFD2A8FF),
        horizontalRule = Color(0xFF5F6F5F),
        codeString = Color(0xFFA5E075),
        codeComment = Color(0xFF8A978A),
        codeTag = Color(0xFF7EE787),
    ) else OrgPalette.Light.copy(
        todo = Color(0xFFA84300),
        done = Color(0xFF586358),
        planning = Color(0xFF586358),
        keyword = Color(0xFF586358),
        checkbox = Color(0xFF0860C7),
        stars = Color(0xFF8C968C),
        tag = Color(0xFF7641D3),
        priority = Color(0xFFC21F2A),
        statistics = Color(0xFF586358),
        link = Color(0xFF0860C7),
        timestamp = Color(0xFF0550AE),
        code = Color(0xFF855600),
        verbatim = Color(0xFF116329),
        markup = Color(0xFF8C968C),
        bullet = Color(0xFF17752F),
        descriptionTerm = Color(0xFF1F261F),
        blockDelimiter = Color(0xFF586358),
        blockBackground = Color(0xFFEAEDE3),
        drawer = Color(0xFF586358),
        comment = Color(0xFF586358),
        table = Color(0xFF1F261F),
        tableRule = Color(0xFF8C968C),
        footnote = Color(0xFF7641D3),
        horizontalRule = Color(0xFF8C968C),
        codeString = Color(0xFF116329),
        codeComment = Color(0xFF586358),
        codeTag = Color(0xFF17752F),
    )
    AppTheme.Glass -> if (!dark) OrgPalette.Light.copy(
        todo = Color(0xFFB4410A),
        checkbox = Color(0xFF0A5AD6),
        stars = Color(0xFF8E97AD),
        tag = Color(0xFF6A4BC4),
        link = Color(0xFF0A5AD6),
        timestamp = Color(0xFF00796B),
        markup = Color(0xFF8E97AD),
        // The editor's blocks: tinted, on the pane's light, where the caret and the selection
        // read. The dark block of the design is the reading view's ([blockLook]).
        blockBackground = Color(0x141C1C1E),
        blockDelimiter = Color(0xFF9A9BAA),
        tableRule = Color(0xFF8E97AD),
        horizontalRule = Color(0xFF8E97AD),
        codeKeyword = Color(0xFFE0A8FF),
        codeType = Color(0xFF8CC4FF),
        codeBuiltin = Color(0xFF8CC4FF),
        codeFunction = Color(0xFF8CC4FF),
        codeVariable = Color(0xFFE8E8EE),
        codeConstant = Color(0xFFFFB38A),
        codeString = Color(0xFF9FE0B0),
        codeComment = Color(0xFF9A9BAA),
        codeTag = Color(0xFF9FE0B0),
    ) else OrgPalette.Dark.copy(
        todo = Color(0xFFFFA06A),
        checkbox = Color(0xFF93BFFF),
        stars = Color(0xFF6F7389),
        tag = Color(0xFFC4AEFF),
        link = Color(0xFF93BFFF),
        timestamp = Color(0xFF5FD0C0),
        markup = Color(0xFF6F7389),
        blockBackground = Color(0x14FFFFFF),
        blockDelimiter = Color(0xFF8D91A6),
        tableRule = Color(0xFF6F7389),
        horizontalRule = Color(0xFF6F7389),
        codeKeyword = Color(0xFFE0A8FF),
        codeType = Color(0xFF8CC4FF),
        codeBuiltin = Color(0xFF8CC4FF),
        codeFunction = Color(0xFF8CC4FF),
        codeVariable = Color(0xFFE8E8EE),
        codeConstant = Color(0xFFFFB38A),
        codeString = Color(0xFF9FE0B0),
        codeComment = Color(0xFF9A9BAA),
        codeTag = Color(0xFF9FE0B0),
    )
    AppTheme.Millennium -> if (!dark) OrgPalette.Light.copy(
        todo = Color(0xFFA33A00),
        priority = Color(0xFFC3330D),
        checkbox = Color(0xFF0B3FBF),
        tag = Color(0xFF6B2FA0),
        link = Color(0xFF0B3FBF),
        timestamp = Color(0xFF0B3FBF),
        blockBackground = Color(0xFFF4F2E8),
        codeKeyword = Color(0xFF0000FF),
        codeType = Color(0xFF267F99),
        codeBuiltin = Color(0xFF267F99),
        codeFunction = Color(0xFF795E26),
        codeVariable = Color(0xFF001080),
        codeConstant = Color(0xFF098658),
        codeString = Color(0xFFA31515),
        codeComment = Color(0xFF008000),
        codeTag = Color(0xFF800000),
    ) else OrgPalette.Dark.copy(
        todo = Color(0xFFFF9D5C),
        priority = Color(0xFFFF8A80),
        checkbox = Color(0xFF8FB4FF),
        tag = Color(0xFFCBA6F2),
        link = Color(0xFF8FB4FF),
        timestamp = Color(0xFF8FB4FF),
        blockBackground = Color(0xFF28282A),
        codeKeyword = Color(0xFF6CB0FF),
        codeType = Color(0xFF4EC9B0),
        codeBuiltin = Color(0xFF4EC9B0),
        codeFunction = Color(0xFFDCDCAA),
        codeVariable = Color(0xFF9CDCFE),
        codeConstant = Color(0xFFB5CEA8),
        codeString = Color(0xFFE09A84),
        codeComment = Color(0xFF6A9955),
        codeTag = Color(0xFFD7BA7D),
    )
    AppTheme.Classic -> if (!dark) OrgPalette.Light.copy(
        todo = Color(0xFFA00000),
        done = Color(0xFF6E6E6E),
        planning = Color(0xFF404040),
        keyword = Color(0xFF606060),
        checkbox = Color(0xFF000080),
        stars = Color(0xFF808080),
        tag = Color(0xFF800080),
        priority = Color(0xFFA00000),
        statistics = Color(0xFF404040),
        link = Color(0xFF0000EE),
        timestamp = Color(0xFF0000EE),
        code = Color(0xFF800000),
        verbatim = Color(0xFF000080),
        markup = Color(0xFF808080),
        bullet = Color(0xFF000080),
        descriptionTerm = Color.Black,
        blockDelimiter = Color(0xFF808080),
        // The editor's blocks: on the window's grey, where a navy caret reads. The console
        // window, black, is the reading view's ([blockLook]).
        blockBackground = Color(0xFFE4E4E4),
        drawer = Color(0xFF606060),
        comment = Color(0xFF007F00),
        table = Color.Black,
        tableRule = Color(0xFF808080),
        footnote = Color(0xFF800080),
        horizontalRule = Color(0xFF808080),
        codeKeyword = Color(0xFFFF55FF),
        codeType = Color(0xFF55FFFF),
        codeBuiltin = Color(0xFF55FFFF),
        codeFunction = Color(0xFF55FFFF),
        codeVariable = Color.White,
        codeConstant = Color(0xFFFFFF55),
        codeString = Color(0xFF55FF55),
        codeComment = Color(0xFF808080),
        codeTag = Color(0xFFFFFF55),
    ) else OrgPalette.Dark.copy(
        todo = Color(0xFFFF7B7B),
        done = Color(0xFF8A8A8A),
        planning = Color(0xFFB4B4B4),
        keyword = Color(0xFF9A9A9A),
        checkbox = Color(0xFF9AA8FF),
        stars = Color(0xFF707070),
        tag = Color(0xFFE69AE6),
        priority = Color(0xFFFF7B7B),
        statistics = Color(0xFFB4B4B4),
        link = Color(0xFF8AB4FF),
        timestamp = Color(0xFF8AB4FF),
        code = Color(0xFFFF9A9A),
        verbatim = Color(0xFF9AA8FF),
        markup = Color(0xFF707070),
        bullet = Color(0xFF9AA8FF),
        descriptionTerm = Color(0xFFE4E4E4),
        blockDelimiter = Color(0xFF808080),
        blockBackground = Color(0xFF2A2A2A),
        drawer = Color(0xFF9A9A9A),
        comment = Color(0xFF55CC55),
        table = Color(0xFFE4E4E4),
        tableRule = Color(0xFF6A6A6A),
        footnote = Color(0xFFE69AE6),
        horizontalRule = Color(0xFF6A6A6A),
        codeKeyword = Color(0xFFFF55FF),
        codeType = Color(0xFF55FFFF),
        codeBuiltin = Color(0xFF55FFFF),
        codeFunction = Color(0xFF55FFFF),
        codeVariable = Color.White,
        codeConstant = Color(0xFFFFFF55),
        codeString = Color(0xFF55FF55),
        codeComment = Color(0xFF808080),
        codeTag = Color(0xFFFFFF55),
    )
}

private fun shapesOf(theme: AppTheme): Shapes = when (theme) {
    AppTheme.Standard -> Shapes()
    // Square, as a terminal's cells and a 90s window's edges are.
    AppTheme.Terminal, AppTheme.Classic -> RoundedCornerShape(0.dp).let { square ->
        Shapes(extraSmall = square, small = square, medium = square, large = square, extraLarge = square)
    }
    AppTheme.Glass -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    AppTheme.Millennium -> Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(3.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(6.dp),
        extraLarge = RoundedCornerShape(8.dp),
    )
}

private fun typographyOf(theme: AppTheme, mono: FontFamily): Typography = when (theme) {
    AppTheme.Standard -> Typography()
    // The designs' text is set solid: none of Material's tracking, which widens every word.
    AppTheme.Glass -> Typography().restyled(FontFamily.Default, 1f)
    // A monospaced font is wide: a little smaller, so a line holds about as much. 13 px in the design.
    AppTheme.Terminal -> Typography().restyled(mono, 0.93f)
    // Desktop type of the time was small and plain: 12 px in the designs, where Material's body is 14.
    AppTheme.Millennium, AppTheme.Classic -> Typography().restyled(FontFamily.SansSerif, 0.88f)
}

private fun Typography.restyled(family: FontFamily, scale: Float): Typography {
    fun TextStyle.restyled() = copy(fontFamily = family, fontSize = fontSize * scale, lineHeight = lineHeight * scale, letterSpacing = 0.sp)
    return Typography(
        displayLarge = displayLarge.restyled(),
        displayMedium = displayMedium.restyled(),
        displaySmall = displaySmall.restyled(),
        headlineLarge = headlineLarge.restyled(),
        headlineMedium = headlineMedium.restyled(),
        headlineSmall = headlineSmall.restyled(),
        titleLarge = titleLarge.restyled(),
        titleMedium = titleMedium.restyled(),
        titleSmall = titleSmall.restyled(),
        bodyLarge = bodyLarge.restyled(),
        bodyMedium = bodyMedium.restyled(),
        bodySmall = bodySmall.restyled(),
        labelLarge = labelLarge.restyled(),
        labelMedium = labelMedium.restyled(),
        labelSmall = labelSmall.restyled(),
    )
}

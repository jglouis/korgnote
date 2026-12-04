package com.korgnote.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.theme_classic
import korgnote.composeapp.generated.resources.theme_classic_hint
import korgnote.composeapp.generated.resources.theme_glass
import korgnote.composeapp.generated.resources.theme_glass_hint
import korgnote.composeapp.generated.resources.theme_millennium
import korgnote.composeapp.generated.resources.theme_millennium_hint
import korgnote.composeapp.generated.resources.theme_mode_dark
import korgnote.composeapp.generated.resources.theme_mode_light
import korgnote.composeapp.generated.resources.theme_mode_system
import korgnote.composeapp.generated.resources.theme_mode_title
import korgnote.composeapp.generated.resources.theme_standard
import korgnote.composeapp.generated.resources.theme_standard_hint
import korgnote.composeapp.generated.resources.theme_terminal
import korgnote.composeapp.generated.resources.theme_terminal_hint
import org.jetbrains.compose.resources.stringResource

/**
 * Whether the app is light, dark or as the system is, for every theme alike. [chosen] is the form's
 * copy, saved with the rest of Settings; the app changes once it is.
 */
@Composable
fun ThemeModeSettings(chosen: ThemeMode, onChange: (ThemeMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.theme_mode_title), style = MaterialTheme.typography.titleSmall)
        ThemedModeTabs(
            labels = ThemeMode.entries.map { stringResource(it.label()) },
            selected = ThemeMode.entries.indexOf(chosen),
            onSelect = { onChange(ThemeMode.entries[it]) },
        )
    }
}

private fun ThemeMode.label() = when (this) {
    ThemeMode.System -> Res.string.theme_mode_system
    ThemeMode.Light -> Res.string.theme_mode_light
    ThemeMode.Dark -> Res.string.theme_mode_dark
}

/**
 * The themes to choose from, each with a small picture of itself, its name and what it looks like.
 * [chosen] is the form's copy, saved with the rest of Settings; the theme changes once it is. The
 * pictures are light or dark as [mode], the form's too, would have them.
 */
@Composable
fun ThemeSettings(chosen: AppTheme, mode: ThemeMode, onChange: (AppTheme) -> Unit) {
    val dark = mode.dark(systemInDarkTheme())
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AppTheme.entries.forEach { theme ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = theme == chosen, role = Role.RadioButton, onClick = { onChange(theme) })
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemePicture(theme, dark)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(theme.label()), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(theme.hint()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ThemedRadioButton(selected = theme == chosen, onClick = null)
            }
        }
    }
}

private fun AppTheme.label() = when (this) {
    AppTheme.Standard -> Res.string.theme_standard
    AppTheme.Terminal -> Res.string.theme_terminal
    AppTheme.Glass -> Res.string.theme_glass
    AppTheme.Millennium -> Res.string.theme_millennium
    AppTheme.Classic -> Res.string.theme_classic
}

private fun AppTheme.hint() = when (this) {
    AppTheme.Standard -> Res.string.theme_standard_hint
    AppTheme.Terminal -> Res.string.theme_terminal_hint
    AppTheme.Glass -> Res.string.theme_glass_hint
    AppTheme.Millennium -> Res.string.theme_millennium_hint
    AppTheme.Classic -> Res.string.theme_classic_hint
}

/**
 * A window the size of a thumbnail in [theme]'s colours, light or [dark]: its bar, its background
 * and two lines of text. Drawn from fixed colours, not the theme in use, so every theme shows as
 * itself.
 */
@Composable
private fun ThemePicture(theme: AppTheme, dark: Boolean) {
    Box(
        Modifier
            .size(width = 56.dp, height = 42.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .drawBehind { drawPicture(theme, dark) },
    )
}

private fun DrawScope.drawPicture(theme: AppTheme, dark: Boolean) {
    val bar = size.height * 0.26f
    val unit = size.width / 14f
    fun lines(color: Color, top: Float) {
        drawRect(color, Offset(unit * 2, top), Size(unit * 8, unit * 0.9f))
        drawRect(color.copy(alpha = color.alpha * 0.6f), Offset(unit * 2, top + unit * 2), Size(unit * 6, unit * 0.9f))
    }
    when (theme) {
        AppTheme.Standard -> {
            drawRect(if (dark) Color(0xFF141218) else Color(0xFFFEF7FF))
            drawRect(if (dark) Color(0xFF211F26) else Color(0xFFF3EDF7), size = Size(size.width, bar))
            drawRect(if (dark) Color(0xFFD0BCFF) else Color(0xFF6750A4), Offset(unit * 2, bar + unit * 2), Size(unit * 4, unit * 0.9f))
            lines(if (dark) Color(0xFFE6E0E9) else Color(0xFF1D1B20), bar + unit * 4)
        }
        AppTheme.Terminal -> {
            drawRect(if (dark) Color(0xFF0B0D0B) else Color(0xFFF6F7F1))
            drawRect(if (dark) Color(0xFF121612) else Color(0xFFEAEDE3), size = Size(size.width, bar))
            drawRect(if (dark) Color(0xFF7EE787) else Color(0xFF17752F), Offset(unit, bar / 2 - unit * 0.45f), Size(unit * 5, unit * 0.9f))
            lines(if (dark) Color(0xFFCFD8CC) else Color(0xFF1F261F), bar + unit * 2)
        }
        AppTheme.Glass -> {
            drawRect(
                Brush.linearGradient(
                    if (dark) listOf(Color(0xFF1B458A), Color(0xFF42298A), Color(0xFF7A3B1F))
                    else listOf(Color(0xFF9CC8FF), Color(0xFFCDB2FF), Color(0xFFFFBE98)),
                ),
            )
            val pane = if (dark) Color(0xFF282C3C) else Color.White
            drawRoundRect(pane.copy(alpha = 0.6f), Offset(unit, unit), Size(size.width - 2 * unit, bar), CornerRadius(bar / 2))
            drawRoundRect(
                pane.copy(alpha = if (dark) 0.6f else 0.5f),
                Offset(unit, bar + 2 * unit),
                Size(size.width - 2 * unit, size.height - bar - 3 * unit),
                CornerRadius(unit * 1.5f),
            )
            lines(if (dark) Color(0xFFF2F3F8) else Color(0xFF1C1C1E), bar + unit * 4)
        }
        AppTheme.Millennium -> {
            drawRect(if (dark) Color(0xFF2E2D29) else Color(0xFFECE9D8))
            drawRect(
                Brush.verticalGradient(
                    if (dark) listOf(Color(0xFF3D7FE0), Color(0xFF0A379E), Color(0xFF061F66))
                    else listOf(Color(0xFF0997FF), Color(0xFF0050EE), Color(0xFF003DD7)),
                    endY = bar,
                ),
                size = Size(size.width, bar),
            )
            drawRect(if (dark) Color(0xFF1B1C20) else Color.White, Offset(unit, bar + unit), Size(size.width - 2 * unit, size.height - bar - 2 * unit))
            lines(if (dark) Color(0xFFECE9DF) else Color.Black, bar + unit * 3)
        }
        AppTheme.Classic -> {
            drawRect(if (dark) Color(0xFF3C3C3C) else Color(0xFFC0C0C0))
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF000080), Color(0xFF1084D0))), size = Size(size.width, bar))
            val well = Offset(unit, bar + unit)
            val wellSize = Size(size.width - 2 * unit, size.height - bar - 2 * unit)
            val shadow = if (dark) Color(0xFF1E1E1E) else Color(0xFF808080)
            drawRect(if (dark) Color(0xFF121212) else Color.White, well, wellSize)
            drawRect(shadow, well, Size(wellSize.width, 1.dp.toPx()))
            drawRect(shadow, well, Size(1.dp.toPx(), wellSize.height))
            lines(if (dark) Color(0xFFE4E4E4) else Color.Black, bar + unit * 3)
        }
    }
}

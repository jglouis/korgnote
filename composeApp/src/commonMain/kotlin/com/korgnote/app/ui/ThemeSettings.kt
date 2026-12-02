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
import androidx.compose.material3.RadioButton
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
import korgnote.composeapp.generated.resources.theme_standard
import korgnote.composeapp.generated.resources.theme_standard_hint
import korgnote.composeapp.generated.resources.theme_terminal
import korgnote.composeapp.generated.resources.theme_terminal_hint
import org.jetbrains.compose.resources.stringResource

/**
 * The themes to choose from, each with a small picture of itself, its name and what it looks like.
 * [chosen] is the form's copy, saved with the rest of Settings; the theme changes once it is.
 */
@Composable
fun ThemeSettings(chosen: AppTheme, onChange: (AppTheme) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AppTheme.entries.forEach { theme ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = theme == chosen, role = Role.RadioButton, onClick = { onChange(theme) })
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemePicture(theme)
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
 * A window the size of a thumbnail in [theme]'s colours: its bar, its background and two lines of
 * text. Drawn from fixed colours, not the theme in use, so every theme shows as itself.
 */
@Composable
private fun ThemePicture(theme: AppTheme) {
    Box(
        Modifier
            .size(width = 56.dp, height = 42.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .drawBehind { drawPicture(theme) },
    )
}

private fun DrawScope.drawPicture(theme: AppTheme) {
    val bar = size.height * 0.26f
    val unit = size.width / 14f
    fun lines(color: Color, top: Float) {
        drawRect(color, Offset(unit * 2, top), Size(unit * 8, unit * 0.9f))
        drawRect(color.copy(alpha = color.alpha * 0.6f), Offset(unit * 2, top + unit * 2), Size(unit * 6, unit * 0.9f))
    }
    when (theme) {
        AppTheme.Standard -> {
            // Light on one side, dark on the other: it follows the system.
            val half = size.width / 2
            drawRect(Color(0xFFFEF7FF), size = Size(half, size.height))
            drawRect(Color(0xFF141218), Offset(half, 0f), Size(half, size.height))
            drawRect(Color(0xFFF3EDF7), size = Size(half, bar))
            drawRect(Color(0xFF211F26), Offset(half, 0f), Size(half, bar))
            drawRect(Color(0xFF6750A4), Offset(unit * 2, bar + unit * 2), Size(unit * 4, unit * 0.9f))
            drawRect(Color(0xFFD0BCFF), Offset(half + unit, bar + unit * 2), Size(unit * 4, unit * 0.9f))
        }
        AppTheme.Terminal -> {
            drawRect(Color(0xFF0B0D0B))
            drawRect(Color(0xFF121612), size = Size(size.width, bar))
            drawRect(Color(0xFF7EE787), Offset(unit, bar / 2 - unit * 0.45f), Size(unit * 5, unit * 0.9f))
            lines(Color(0xFFCFD8CC), bar + unit * 2)
        }
        AppTheme.Glass -> {
            drawRect(Brush.linearGradient(listOf(Color(0xFF9CC8FF), Color(0xFFCDB2FF), Color(0xFFFFBE98))))
            drawRoundRect(
                Color.White.copy(alpha = 0.6f),
                Offset(unit, unit),
                Size(size.width - 2 * unit, bar),
                CornerRadius(bar / 2),
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.5f),
                Offset(unit, bar + 2 * unit),
                Size(size.width - 2 * unit, size.height - bar - 3 * unit),
                CornerRadius(unit * 1.5f),
            )
            lines(Color(0xFF1C1C1E), bar + unit * 4)
        }
        AppTheme.Millennium -> {
            drawRect(Color(0xFFECE9D8))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0997FF), Color(0xFF0050EE), Color(0xFF003DD7)), endY = bar), size = Size(size.width, bar))
            drawRect(Color.White, Offset(unit, bar + unit), Size(size.width - 2 * unit, size.height - bar - 2 * unit))
            lines(Color.Black, bar + unit * 3)
        }
        AppTheme.Classic -> {
            drawRect(Color(0xFFC0C0C0))
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF000080), Color(0xFF1084D0))), size = Size(size.width, bar))
            val well = Offset(unit, bar + unit)
            val wellSize = Size(size.width - 2 * unit, size.height - bar - 2 * unit)
            drawRect(Color.White, well, wellSize)
            drawRect(Color(0xFF808080), well, Size(wellSize.width, 1.dp.toPx()))
            drawRect(Color(0xFF808080), well, Size(1.dp.toPx(), wellSize.height))
            lines(Color.Black, bar + unit * 3)
        }
    }
}

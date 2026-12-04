package com.korgnote.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A menu that pops up — a heading's actions, a keyword to choose, what to do with a clock — in the
 * theme's own look: Material's for the standard theme, and for the others a terminal's ruled box, a
 * pane of glass, a window's white menu, a grey bevelled one. What it holds and does is the same.
 */
@Composable
fun ThemedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    when (LocalAppTheme.current) {
        AppTheme.Standard -> DropdownMenu(expanded, onDismissRequest, modifier, content = content)
        AppTheme.Terminal -> DropdownMenu(
            expanded, onDismissRequest, modifier,
            shape = RoundedCornerShape(0.dp),
            containerColor = colors.surfaceContainer,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, colors.primary),
            content = content,
        )
        AppTheme.Glass -> DropdownMenu(
            expanded, onDismissRequest, modifier,
            shape = RoundedCornerShape(20.dp),
            // Nearly opaque: there is nothing here to blur what is behind, and a menu has to read.
            containerColor = GlassColors.menu,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, GlassColors.edge),
            content = content,
        )
        AppTheme.Millennium -> DropdownMenu(
            expanded, onDismissRequest, modifier,
            shape = RoundedCornerShape(0.dp),
            containerColor = MillenniumColors.well,
            tonalElevation = 0.dp,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, MillenniumColors.menuEdge),
            content = content,
        )
        AppTheme.Classic -> DropdownMenu(
            expanded, onDismissRequest, modifier.bevel(Bevel.Raised),
            shape = RoundedCornerShape(0.dp),
            containerColor = ClassicColors.face,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            content = content,
        )
    }
}

/** An item of a [ThemedDropdownMenu], written in the theme's colours. */
@Composable
fun ThemedDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        colors = when (theme) {
            AppTheme.Standard -> MenuDefaults.itemColors()
            // The prompt's green for what an item is marked with; its words in the text's colour.
            AppTheme.Terminal -> MenuDefaults.itemColors(textColor = colors.onSurface, leadingIconColor = colors.primary, trailingIconColor = colors.primary)
            AppTheme.Glass -> MenuDefaults.itemColors(textColor = colors.onSurface, leadingIconColor = colors.primary, trailingIconColor = colors.onSurfaceVariant)
            AppTheme.Millennium -> MillenniumColors.ink.let { MenuDefaults.itemColors(textColor = it, leadingIconColor = it, trailingIconColor = it) }
            AppTheme.Classic -> ClassicColors.ink.let { MenuDefaults.itemColors(textColor = it, leadingIconColor = it, trailingIconColor = it) }
        },
    )
}

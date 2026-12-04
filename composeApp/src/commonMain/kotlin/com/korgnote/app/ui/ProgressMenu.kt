package com.korgnote.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.korgnote.common.org.edit.CookieStyle
import com.korgnote.common.org.edit.Progress
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.editor_progress_current
import korgnote.composeapp.generated.resources.editor_progress_fraction
import korgnote.composeapp.generated.resources.editor_progress_none
import korgnote.composeapp.generated.resources.editor_progress_percent
import org.jetbrains.compose.resources.stringResource

/**
 * A heading's statistics cookie, from its long-press menu: how far along it is as `[2/5]` or as
 * `[40%]`, each drawn as the heading will show it with what is under it counted now, then none. The
 * cookie it has is ticked.
 */
@Composable
internal fun ProgressMenu(
    expanded: Boolean,
    current: CookieStyle?,
    progress: Progress,
    onPick: (style: CookieStyle?) -> Unit,
    onDismiss: () -> Unit,
) {
    @Composable
    fun Item(style: CookieStyle?, content: @Composable () -> Unit) = ThemedDropdownMenuItem(
        text = content,
        trailingIcon = if (style == current) {
            { Icon(Icons.Filled.Check, contentDescription = stringResource(Res.string.editor_progress_current)) }
        } else null,
        onClick = { onPick(style) },
    )

    @Composable
    fun Choice(style: CookieStyle, label: String) = Item(style) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProgressPill(progress, percent = style == CookieStyle.Percent)
            Text(label)
        }
    }

    ThemedDropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Choice(CookieStyle.Fraction, stringResource(Res.string.editor_progress_fraction))
        Choice(CookieStyle.Percent, stringResource(Res.string.editor_progress_percent))
        HorizontalDivider()
        Item(null) { Text(stringResource(Res.string.editor_progress_none)) }
    }
}

// Previews

@Composable
private fun ProgressMenuPreview(dark: Boolean) = PreviewTheme(dark) {
    // The menu drops from a small anchor under the heading, as it does from what was tapped.
    Box(Modifier.fillMaxWidth().height(260.dp).padding(16.dp)) {
        Column {
            Text("Rebuild the compost bay", style = MaterialTheme.typography.titleMedium)
            Box {
                ProgressMenu(expanded = true, current = CookieStyle.Fraction, progress = Progress(2, 3), onPick = {}, onDismiss = {})
            }
        }
    }
}

@Preview(name = "Light")
@Composable
private fun ProgressMenuLightPreview() = ProgressMenuPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun ProgressMenuDarkPreview() = ProgressMenuPreview(dark = true)

@Preview
@Composable
private fun ProgressMenuThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { ProgressMenuPreview(dark = false) }

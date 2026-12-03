package com.korgnote.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.korgnote.app.viewmodel.pinLabels
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.notes_pinned
import korgnote.composeapp.generated.resources.notes_unpin
import org.jetbrains.compose.resources.stringResource

/**
 * The pinned notes, one row each, for the top of the drawer: a tap opens the note, a long-press
 * offers to unpin it. Draws nothing at all when nothing is pinned, so the drawer is as it was until
 * the reader asks for this.
 */
@Composable
fun PinnedNotes(
    paths: List<String>,
    onOpen: (path: String) -> Unit,
    onUnpin: (path: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (paths.isEmpty()) return
    Column(modifier = modifier) {
        paths.zip(pinLabels(paths)).forEach { (path, label) ->
            PinnedNoteRow(path, label, onOpen, onUnpin)
        }
        DrawerDivider()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedNoteRow(
    path: String,
    label: String,
    onOpen: (String) -> Unit,
    onUnpin: (String) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawerRow()
                .combinedClickable(
                    onClick = { onOpen(path) },
                    onLongClickLabel = stringResource(Res.string.notes_unpin),
                    onLongClick = { menuOpen = true },
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerMarkIcon(DrawerMark.Pin, contentDescription = stringResource(Res.string.notes_pinned))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        ThemedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            ThemedDropdownMenuItem(
                text = { Text(stringResource(Res.string.notes_unpin)) },
                onClick = { menuOpen = false; onUnpin(path) },
            )
        }
    }
}

// Previews

@Composable
private fun PinnedNotesPreview(dark: Boolean) = PreviewTheme(dark) {
    PinnedNotes(
        paths = listOf("inbox.org", "projects/garden.org", "work/ideas.org", "home/ideas.org"),
        onOpen = {},
        onUnpin = {},
        modifier = Modifier.padding(8.dp),
    )
}

@Preview(name = "Light")
@Composable
private fun PinnedNotesLightPreview() = PinnedNotesPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun PinnedNotesDarkPreview() = PinnedNotesPreview(dark = true)

@Preview
@Composable
private fun PinnedNotesThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { PinnedNotesPreview(dark = false) }

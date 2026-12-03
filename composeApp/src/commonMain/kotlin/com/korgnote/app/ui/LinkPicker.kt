package com.korgnote.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.korgnote.common.org.link.LinkTarget
import com.korgnote.common.org.link.matching
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.notes_heading
import korgnote.composeapp.generated.resources.notes_link_nothing_matches
import korgnote.composeapp.generated.resources.notes_link_query_placeholder
import korgnote.composeapp.generated.resources.notes_link_to
import korgnote.composeapp.generated.resources.notes_link_to_target
import korgnote.composeapp.generated.resources.notes_link_web_or_file
import korgnote.composeapp.generated.resources.notes_note
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * Finds where a link goes, among every note and every heading in them, as org-roam's node finder
 * does: the words typed match the note's title, its path and the headings above, in any order.
 *
 * Picking one writes an `id:` link, giving the heading an `:ID:` first when it has none. A web
 * address or a file goes through the link form instead, which [onTypeLink] opens; null where the
 * picker was opened from that form.
 */
@Composable
fun LinkPickerDialog(
    targets: List<LinkTarget>,
    currentPath: String,
    onPick: (LinkTarget) -> Unit,
    onTypeLink: (() -> Unit)?,
    onDismiss: () -> Unit,
    /** What the picker is for; "Link to" when null. */
    title: String? = null,
    /** Offers a new note named after what was typed, as the first row: where it is picked to go. */
    onNew: ((String) -> Unit)? = null,
    /** That row's words, for what was typed. */
    newLabel: @Composable (String) -> String = { it },
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(targets, query) { targets.matching(query, currentPath) }
    val focus = rememberAutoFocus()

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title ?: stringResource(Res.string.notes_link_to)) },
        text = {
            Column {
                ThemedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.notes_link_query_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                if (onNew != null && query.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onNew(query.trim()) }.padding(top = 12.dp, bottom = 4.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(newLabel(query.trim()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (shown.isEmpty() && onNew == null) {
                    Text(
                        stringResource(Res.string.notes_link_nothing_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                // Short enough that the buttons stay above a phone's keyboard, which the dialog makes room for.
                LazyColumn(Modifier.heightIn(max = 240.dp).padding(top = 8.dp)) {
                    items(shown, key = { "${it.path}#${it.offset}" }) { target ->
                        LinkTargetRow(target, onClick = { onPick(target) })
                    }
                }
            }
        },
        confirmButton = {
            if (onTypeLink != null) ThemedTextButton(onClick = onTypeLink) { Text(stringResource(Res.string.notes_link_web_or_file)) }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

@Composable
private fun LinkTargetRow(target: LinkTarget, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clickable(onClickLabel = stringResource(Res.string.notes_link_to_target, target.title), onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Icon(
            if (target.isNote) Icons.Outlined.Description else Icons.AutoMirrored.Filled.Notes,
            contentDescription = stringResource(if (target.isNote) Res.string.notes_note else Res.string.notes_heading),
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.padding(start = 12.dp)) {
            Text(
                target.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (target.isNote) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                target.where,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Previews

private val PreviewTargets = listOf(
    LinkTarget("garden.org", "Allotment", emptyList(), "Allotment", offset = null, id = "a1"),
    LinkTarget("garden.org", "Allotment", emptyList(), "Rebuild the compost bay", offset = 210, id = null),
    LinkTarget("garden.org", "Allotment", listOf("Rebuild the compost bay"), "Collect pallets", offset = 340, id = "b2"),
    LinkTarget("reading.org", "Reading list", emptyList(), "Reading list", offset = null, id = null),
)

@Composable
private fun LinkPickerDialogPreview(dark: Boolean) = PreviewTheme(dark) {
    LinkPickerDialog(targets = PreviewTargets, currentPath = "journal.org", onPick = {}, onTypeLink = {}, onDismiss = {})
}

@Preview(name = "Light")
@Composable
private fun LinkPickerDialogLightPreview() = LinkPickerDialogPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun LinkPickerDialogDarkPreview() = LinkPickerDialogPreview(dark = true)

@Preview
@Composable
private fun LinkPickerDialogThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { LinkPickerDialogPreview(dark = false) }

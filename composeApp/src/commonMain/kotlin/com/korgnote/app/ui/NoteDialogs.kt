package com.korgnote.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.korgnote.common.fs.NotePaths
import com.korgnote.common.org.agenda.parseOrgTimestamp
import com.korgnote.common.org.complete.orgStamp
import com.korgnote.common.org.complete.restamp
import com.korgnote.common.org.edit.FileKeywords
import com.korgnote.common.org.template.parseTypedTags
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.author
import korgnote.composeapp.generated.resources.delete
import korgnote.composeapp.generated.resources.notes_create
import korgnote.composeapp.generated.resources.notes_date
import korgnote.composeapp.generated.resources.notes_delete_anyway
import korgnote.composeapp.generated.resources.notes_delete_explained
import korgnote.composeapp.generated.resources.notes_delete_no_copy
import korgnote.composeapp.generated.resources.notes_delete_title
import korgnote.composeapp.generated.resources.notes_delete_unsynced
import korgnote.composeapp.generated.resources.notes_details
import korgnote.composeapp.generated.resources.notes_me
import korgnote.composeapp.generated.resources.notes_new_note
import korgnote.composeapp.generated.resources.notes_path
import korgnote.composeapp.generated.resources.notes_path_hint
import korgnote.composeapp.generated.resources.notes_pick_date
import korgnote.composeapp.generated.resources.notes_rename_or_move
import korgnote.composeapp.generated.resources.notes_tags
import korgnote.composeapp.generated.resources.notes_tags_placeholder
import korgnote.composeapp.generated.resources.notes_type_title
import korgnote.composeapp.generated.resources.rename
import korgnote.composeapp.generated.resources.save
import korgnote.composeapp.generated.resources.title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for a title and shows the file it will make, so the name on disk is never a surprise.
 * [pathFor] is the view model's own rule, so what is shown is what is created. Tags go into the
 * note's `#+filetags:`, see [TagsField].
 */
@Composable
fun NewNoteDialog(
    pathFor: (title: String) -> String?,
    onCreate: (title: String, tags: List<String>) -> Unit,
    onDismiss: () -> Unit,
    /** Tags used across the notes, most used first. */
    knownTags: List<String> = emptyList(),
    /** Why the last attempt was refused, shown in the dialog rather than behind it. */
    error: String? = null,
) {
    var title by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf(TextFieldValue("")) }
    val path = pathFor(title)
    val focus = rememberAutoFocus()

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notes_new_note)) },
        text = {
            Column {
                ThemedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.title)) },
                    singleLine = true,
                    modifier = Modifier.focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                TagsField(tagsText, knownTags) { tagsText = it }
                Spacer(Modifier.height(8.dp))
                Text(
                    path ?: stringResource(Res.string.notes_type_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                RefusalText(error)
            }
        },
        confirmButton = {
            ThemedTextButton(enabled = path != null, onClick = { onCreate(title, parseTypedTags(tagsText.text)) }) {
                Text(stringResource(Res.string.notes_create))
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

/**
 * Tags typed in one field, separated by spaces. The ones the notes already use are offered as chips
 * for the word being typed — or, before anything is typed, the most used — so a tag is picked rather
 * than spelt again a little differently.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsField(value: TextFieldValue, knownTags: List<String>, onValueChange: (TextFieldValue) -> Unit) {
    val typedTags = parseTypedTags(value.text)
    // The word the caret is on is still being typed: it narrows the suggestions, and is not yet
    // one of the tags already chosen.
    val partial = value.text.takeLastWhile { it !in " ,:\t" }
    val chosen = if (partial.isEmpty()) typedTags else typedTags.dropLast(1)
    val suggestions = knownTags
        .filter { it !in chosen && it.startsWith(partial, ignoreCase = true) && !it.equals(partial, ignoreCase = true) }
        .take(8)

    ThemedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(Res.string.notes_tags)) },
        placeholder = { Text(stringResource(Res.string.notes_tags_placeholder)) },
        singleLine = true,
        // Tags are names: a keyboard that capitalises or corrects them makes new, different ones.
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
    )
    if (suggestions.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            suggestions.forEach { tag ->
                TagSuggestionChip(tag) {
                    val text = (chosen + tag).joinToString(" ") + " "
                    onValueChange(TextFieldValue(text, TextRange(text.length)))
                }
            }
        }
    }
}

/**
 * The open note's title, author, date and tags, as a form: what its `#+` lines say, without having
 * to edit them as text. [initial] is what the note says now; the date has a picker, and the author
 * can be filled in from Settings with a tap.
 */
@Composable
fun NoteDetailsDialog(
    initial: FileKeywords,
    knownTags: List<String>,
    /** The author Settings names, offered when the note has none. */
    defaultAuthor: String,
    today: LocalDate,
    onSave: (FileKeywords) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial.title) }
    var author by remember { mutableStateOf(initial.author) }
    var date by remember { mutableStateOf(initial.date) }
    var tagsText by remember {
        val text = initial.tags.joinToString(" ").let { if (it.isEmpty()) it else "$it " }
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    var pickingDate by remember { mutableStateOf(false) }

    if (pickingDate) {
        val stamp = parseOrgTimestamp(date)
        OrgDatePickerDialog(
            initialDate = stamp?.start ?: today,
            initialTime = stamp?.startTime,
            initialEndTime = stamp?.endTime,
            onPick = { picked, time, end ->
                // Inactive, as org-roam dates a note, unless the note had it otherwise.
                date = restamp(date.ifBlank { picked.orgStamp(active = false) }, picked, time, end)
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notes_details)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ThemedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.title)) },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                ThemedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(stringResource(Res.string.author)) },
                    singleLine = true,
                    trailingIcon = if (author.isBlank() && defaultAuthor.isNotBlank()) {
                        { ThemedTextButton(onClick = { author = defaultAuthor }) { Text(stringResource(Res.string.notes_me)) } }
                    } else null,
                )
                Spacer(Modifier.height(8.dp))
                ThemedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(stringResource(Res.string.notes_date)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { pickingDate = true }) {
                            Icon(Icons.Filled.Event, contentDescription = stringResource(Res.string.notes_pick_date))
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                TagsField(tagsText, knownTags) { tagsText = it }
            }
        },
        confirmButton = {
            ThemedTextButton(onClick = {
                onSave(FileKeywords(title, author, date, parseTypedTags(tagsText.text)))
            }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

/**
 * Asks for a new path for [path]. A rename and a move are the same thing here: the field holds the
 * whole path, with the name selected, so typing replaces the name and editing the start moves it.
 */
@Composable
fun RenameNoteDialog(
    path: String,
    onRename: (newPath: String) -> Unit,
    onDismiss: () -> Unit,
    error: String? = null,
) {
    val folder = NotePaths.folderOf(path)
    val nameStart = if (folder.isEmpty()) 0 else folder.length + 1
    var value by remember {
        mutableStateOf(TextFieldValue(path, TextRange(nameStart, path.removeSuffix(".org").length)))
    }
    val target = NotePaths.normalize(value.text)
    val focus = rememberAutoFocus()

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notes_rename_or_move)) },
        text = {
            Column {
                ThemedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(stringResource(Res.string.notes_path)) },
                    singleLine = true,
                    isError = target == null,
                    modifier = Modifier.focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    target ?: stringResource(Res.string.notes_path_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (target == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                )
                RefusalText(error)
            }
        },
        confirmButton = {
            ThemedTextButton(enabled = target != null && target != path, onClick = { onRename(value.text) }) {
                Text(stringResource(Res.string.rename))
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

/**
 * Confirms a delete. When the note holds edits the server has not seen, it says so: those exist
 * nowhere else, and deleting the note deletes them. The server's own copy goes to its trash.
 */
@Composable
fun DeleteNoteDialog(
    path: String,
    hasUnsyncedChanges: Boolean,
    /** Only the KorgNote server has a trash; a folder or a WebDAV server just deletes. */
    keepsACopy: Boolean,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notes_delete_title, path)) },
        text = {
            Column {
                if (hasUnsyncedChanges) {
                    Text(
                        stringResource(Res.string.notes_delete_unsynced),
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    stringResource(if (keepsACopy) Res.string.notes_delete_explained else Res.string.notes_delete_no_copy),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            ThemedTextButton(onClick = onDelete) {
                Text(
                    stringResource(if (hasUnsyncedChanges) Res.string.notes_delete_anyway else Res.string.delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

@Composable
private fun RefusalText(error: String?) {
    if (error == null) return
    Spacer(Modifier.height(8.dp))
    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

// Previews

private val previewKnownTags = listOf("work", "home", "reading", "travel", "ideas")

// The tags field as the new-note and details dialogs show it: the dialogs' own windows are not drawn here.

@Composable
private fun TagsFieldPreview(dark: Boolean) = PreviewTheme(dark) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        TagsField(TextFieldValue(""), previewKnownTags) {}
    }
}

@Preview(name = "Light")
@Composable
private fun TagsFieldLightPreview() = TagsFieldPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun TagsFieldDarkPreview() = TagsFieldPreview(dark = true)

@Preview
@Composable
private fun TagsFieldThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { TagsFieldPreview(dark = false) }

@Composable
private fun TagsFieldTypingPreview(dark: Boolean) = PreviewTheme(dark) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        TagsField(TextFieldValue("work r", TextRange(6)), previewKnownTags) {}
    }
}

@Preview(name = "Light")
@Composable
private fun TagsFieldTypingLightPreview() = TagsFieldTypingPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun TagsFieldTypingDarkPreview() = TagsFieldTypingPreview(dark = true)

@Preview
@Composable
private fun TagsFieldTypingThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { TagsFieldTypingPreview(dark = false) }

@Composable
private fun NewNoteDialogPreview(dark: Boolean) = PreviewTheme(dark) {
    NewNoteDialog(
        pathFor = { title -> title.takeIf { it.isNotBlank() }?.let { "notes/$it.org" } },
        onCreate = { _, _ -> },
        onDismiss = {},
        knownTags = previewKnownTags,
    )
}

@Preview(name = "Light")
@Composable
private fun NewNoteDialogLightPreview() = NewNoteDialogPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun NewNoteDialogDarkPreview() = NewNoteDialogPreview(dark = true)

@Preview
@Composable
private fun NewNoteDialogThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { NewNoteDialogPreview(dark = false) }

@Composable
private fun NoteDetailsDialogPreview(dark: Boolean) = PreviewTheme(dark) {
    NoteDetailsDialog(
        initial = FileKeywords(title = "Trip to Lisbon", date = "[2025-09-12 Fri]", tags = listOf("travel")),
        knownTags = previewKnownTags,
        defaultAuthor = "Alex",
        today = LocalDate(2025, 9, 15),
        onSave = {},
        onDismiss = {},
    )
}

@Preview(name = "Light")
@Composable
private fun NoteDetailsDialogLightPreview() = NoteDetailsDialogPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun NoteDetailsDialogDarkPreview() = NoteDetailsDialogPreview(dark = true)

@Preview
@Composable
private fun NoteDetailsDialogThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { NoteDetailsDialogPreview(dark = false) }

@Composable
private fun RenameNoteDialogPreview(dark: Boolean) = PreviewTheme(dark) {
    RenameNoteDialog(path = "projects/garden.org", onRename = {}, onDismiss = {})
}

@Preview(name = "Light")
@Composable
private fun RenameNoteDialogLightPreview() = RenameNoteDialogPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun RenameNoteDialogDarkPreview() = RenameNoteDialogPreview(dark = true)

@Preview
@Composable
private fun RenameNoteDialogThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { RenameNoteDialogPreview(dark = false) }

/** With edits the server has not seen yet, which is when it warns. */
@Composable
private fun DeleteNoteDialogPreview(dark: Boolean) = PreviewTheme(dark) {
    DeleteNoteDialog(
        path = "projects/garden.org",
        hasUnsyncedChanges = true,
        keepsACopy = true,
        onDelete = {},
        onDismiss = {},
    )
}

@Preview(name = "Light")
@Composable
private fun DeleteNoteDialogLightPreview() = DeleteNoteDialogPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun DeleteNoteDialogDarkPreview() = DeleteNoteDialogPreview(dark = true)

@Preview
@Composable
private fun DeleteNoteDialogThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { DeleteNoteDialogPreview(dark = false) }

package com.korgnote.app

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.korgnote.app.ui.*
import kotlinx.coroutines.launch
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.app_files
import korgnote.composeapp.generated.resources.app_filter_files
import korgnote.composeapp.generated.resources.app_filter_files_hint
import korgnote.composeapp.generated.resources.app_new_note
import korgnote.composeapp.generated.resources.app_todays_daily
import korgnote.composeapp.generated.resources.notes_saved_searches
import org.jetbrains.compose.resources.stringResource

/** The drawer, which belongs to the tab whose button opens it: the note's lists the files, the search's its saved searches. */
@Composable
internal fun NotesAppState.NotesDrawerSheet() {
    val focusManager = LocalFocusManager.current
    if (selectedScreen == BottomItem.SEARCH) {
        ThemedDrawerSheet(title = stringResource(Res.string.notes_saved_searches)) {
            SavedSearchList(
                searches = vm.savedSearches.all,
                onRun = { search ->
                    // The results are to be read, not typed over.
                    focusManager.clearFocus()
                    vm.search.run(search.query)
                    scope.launch { drawerState.close() }
                },
                onRename = { dialog = NoteDialog.NamingSearch(it, renaming = true) },
                onRemove = { vm.savedSearches.remove(it.query) },
            )
        }
    } else {
        ThemedDrawerSheet(
            title = stringResource(Res.string.app_files),
            // What the drawer does besides opening notes, each a button that says what it does:
            // three bare icons in a row were not obvious, and more were coming.
            actions = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (LocalAppTheme.current == AppTheme.Standard) 0.dp else 8.dp),
                    modifier = Modifier.padding(bottom = if (LocalAppTheme.current == AppTheme.Standard) 4.dp else 10.dp),
                ) {
                    DrawerAction(Icons.AutoMirrored.Filled.NoteAdd, stringResource(Res.string.app_new_note)) { dialog = NoteDialog.NewNote }
                    DrawerAction(Icons.Filled.Today, stringResource(Res.string.app_todays_daily)) { openToday() }
                }
            },
        ) {
            DrawerTitle(
                stringResource(Res.string.app_files),
                command = "ls ~/",
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
            // Above the filter, so it never scrolls away or filters out.
            PinnedNotes(
                paths = vm.pins.shown,
                onOpen = { path ->
                    scope.launch {
                        vm.onFileSelected(path)
                        selectedScreen = BottomItem.FILE
                        drawerState.close()
                    }
                },
                onUnpin = { vm.pins.toggle(it) },
            )
            Spacer(Modifier.height(8.dp))
            ThemedTextField(
                value = vm.search.filterQuery,
                onValueChange = { vm.search.onFilterQueryChanged(it) },
                label = { Text(stringResource(Res.string.app_filter_files)) },
                placeholder = { Text(stringResource(Res.string.app_filter_files_hint)) },
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            FileTree(
                root = vm.search.filteredTree,
                // While filtering, open the folders holding a match, closed or not:
                // a hidden match looks like a filter that does not work.
                expandAll = vm.search.filterQuery.isNotBlank(),
                onFileSelected = { name ->
                    // The filter had the keyboard open; the note is to be read.
                    focusManager.clearFocus()
                    scope.launch {
                        vm.onFileSelected(name)
                        drawerState.close()
                    }
                },
                onRenameFile = { dialog = NoteDialog.RenamingNote(it) },
                conflicts = vm.library.conflicts,
                pinned = vm.pins.shown.toSet(),
                onTogglePin = { vm.pins.toggle(it) },
                onDeleteFile = { path ->
                    scope.launch { dialog = NoteDialog.DeletingNote(path, vm.noteFiles.hasUnsyncedChanges(path)) }
                },
                modifier = Modifier.weight(1f).drawerWell()
            )
        }
    }
}

// Previews

// The drawer's actions; the drawer itself needs the app's view model.

@Composable
private fun DrawerActionsPreview(dark: Boolean) = PreviewTheme(dark) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        DrawerAction(Icons.AutoMirrored.Filled.NoteAdd, stringResource(Res.string.app_new_note)) {}
        DrawerAction(Icons.Filled.Today, stringResource(Res.string.app_todays_daily)) {}
    }
}

@Preview(name = "Light")
@Composable
private fun DrawerActionsLightPreview() = DrawerActionsPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun DrawerActionsDarkPreview() = DrawerActionsPreview(dark = true)

@Preview
@Composable
private fun DrawerActionsThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { DrawerActionsPreview(dark = false) }

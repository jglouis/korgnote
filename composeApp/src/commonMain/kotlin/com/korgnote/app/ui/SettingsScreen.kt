package com.korgnote.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.first
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.korgnote.app.data.DevicePairing
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.NoteTemplateSettings
import com.korgnote.app.data.NotesSource
import com.korgnote.app.data.PairingLinks
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.data.canPair
import com.korgnote.app.data.usesLocalServer
import com.korgnote.app.files.notesFolderLabel
import com.korgnote.common.org.LogKind
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.author
import korgnote.composeapp.generated.resources.ok
import korgnote.composeapp.generated.resources.save
import korgnote.composeapp.generated.resources.saved
import korgnote.composeapp.generated.resources.settings
import korgnote.composeapp.generated.resources.settings_allow_notifications
import korgnote.composeapp.generated.resources.settings_appearance
import korgnote.composeapp.generated.resources.settings_appearance_subtitle
import korgnote.composeapp.generated.resources.settings_at_time
import korgnote.composeapp.generated.resources.settings_change_notes_source
import korgnote.composeapp.generated.resources.settings_dailies_folder
import korgnote.composeapp.generated.resources.settings_digest
import korgnote.composeapp.generated.resources.settings_digest_at
import korgnote.composeapp.generated.resources.settings_error_daily_folder
import korgnote.composeapp.generated.resources.settings_error_fill_column
import korgnote.composeapp.generated.resources.settings_error_folder
import korgnote.composeapp.generated.resources.settings_error_minutes
import korgnote.composeapp.generated.resources.settings_error_todo_keywords
import korgnote.composeapp.generated.resources.settings_error_warning_days
import korgnote.composeapp.generated.resources.settings_extra_header
import korgnote.composeapp.generated.resources.settings_file_links
import korgnote.composeapp.generated.resources.settings_file_links_subtitle
import korgnote.composeapp.generated.resources.settings_header_note
import korgnote.composeapp.generated.resources.settings_host
import korgnote.composeapp.generated.resources.settings_local_server
import korgnote.composeapp.generated.resources.settings_local_server_this_page
import korgnote.composeapp.generated.resources.settings_local_server_when_unpaired
import korgnote.composeapp.generated.resources.settings_minutes_before
import korgnote.composeapp.generated.resources.settings_new_notes
import korgnote.composeapp.generated.resources.settings_new_notes_folder
import korgnote.composeapp.generated.resources.settings_new_notes_subtitle
import korgnote.composeapp.generated.resources.settings_notes
import korgnote.composeapp.generated.resources.settings_notes_in_folder
import korgnote.composeapp.generated.resources.settings_notes_on_server
import korgnote.composeapp.generated.resources.settings_notes_on_webdav
import korgnote.composeapp.generated.resources.settings_notes_on_webdav_account
import korgnote.composeapp.generated.resources.settings_notifications_blocked
import korgnote.composeapp.generated.resources.settings_org
import korgnote.composeapp.generated.resources.settings_org_about
import korgnote.composeapp.generated.resources.settings_org_as_in_emacs
import korgnote.composeapp.generated.resources.settings_org_auto_fill
import korgnote.composeapp.generated.resources.settings_org_auto_fill_hint
import korgnote.composeapp.generated.resources.settings_org_fill_column
import korgnote.composeapp.generated.resources.settings_org_fill_column_hint
import korgnote.composeapp.generated.resources.settings_org_changed
import korgnote.composeapp.generated.resources.settings_org_log_done
import korgnote.composeapp.generated.resources.settings_org_log_done_hint
import korgnote.composeapp.generated.resources.settings_org_log_done_note
import korgnote.composeapp.generated.resources.settings_org_log_done_nothing
import korgnote.composeapp.generated.resources.settings_org_log_done_time
import korgnote.composeapp.generated.resources.settings_org_log_into_drawer
import korgnote.composeapp.generated.resources.settings_org_log_into_drawer_hint
import korgnote.composeapp.generated.resources.settings_org_skip_prewarning
import korgnote.composeapp.generated.resources.settings_org_skip_prewarning_hint
import korgnote.composeapp.generated.resources.settings_org_subtitle
import korgnote.composeapp.generated.resources.settings_org_todo_keywords
import korgnote.composeapp.generated.resources.settings_org_todo_keywords_hint
import korgnote.composeapp.generated.resources.settings_org_variable
import korgnote.composeapp.generated.resources.settings_org_warning_days
import korgnote.composeapp.generated.resources.settings_org_warning_days_hint
import korgnote.composeapp.generated.resources.settings_port
import korgnote.composeapp.generated.resources.settings_remind_before
import korgnote.composeapp.generated.resources.settings_reminders
import korgnote.composeapp.generated.resources.settings_reminders_subtitle
import korgnote.composeapp.generated.resources.settings_server
import korgnote.composeapp.generated.resources.settings_server_subtitle
import korgnote.composeapp.generated.resources.settings_tag_colours
import korgnote.composeapp.generated.resources.settings_tag_colours_subtitle
import korgnote.composeapp.generated.resources.settings_tour
import korgnote.composeapp.generated.resources.settings_tour_open
import korgnote.composeapp.generated.resources.settings_tour_subtitle
import korgnote.composeapp.generated.resources.settings_wallpaper_colours
import korgnote.composeapp.generated.resources.settings_wallpaper_colours_hint
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The app's settings, in sections, saved together. The save button shows only once something has
 * changed, and stays at the bottom of the screen however far down the change was.
 *
 * Scrolls itself, so that the button can stay put: the screen hosting it must not scroll.
 */
@Composable
fun SettingsScreen(
    repo: SettingsRepository,
    modifier: Modifier = Modifier,
    serverStatus: @Composable () -> Unit = {},
    /** The same state written out, with when the notes last synced, under the server's title. */
    syncStatus: @Composable () -> Unit = {},
    onSaved: (() -> Unit)? = null,
    /** Tags used across the notes, most used first: the ones a colour can be chosen for. */
    knownTags: List<String> = emptyList(),
    /** Pairs this device with a computer; null where nothing can, as in tests. */
    pairing: DevicePairing? = null,
    /** Where the notes are: pairing is only for the server. */
    notesSource: NotesSource = NotesSource.Server,
    /** Opens the welcome screens again, to keep the notes elsewhere; null where there is no choice. */
    onChangeNotesSource: (() -> Unit)? = null,
    /** Notifications were allowed from here, so the reminders already planned can be shown. */
    onNotificationsAllowed: () -> Unit = {},
    /** Opens the tour note, adding it to the notes when it is not there; null to leave it out. */
    onTour: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(SettingsForm()) }
    // What the form held when loaded or last saved; null until loaded.
    var stored by remember { mutableStateOf<SettingsForm?>(null) }
    val changed = stored != null && form != stored
    var error by remember { mutableStateOf<StringResource?>(null) }
    var saving by remember { mutableStateOf(false) }
    // Kept through the screen being drawn afresh, which saving another theme does.
    var saved by rememberSaveable { mutableStateOf(false) }
    // "Saved" shows briefly in place of the button.
    LaunchedEffect(saved) {
        if (saved) {
            delay(1200.milliseconds)
            saved = false
        }
    }

    LaunchedEffect(Unit) {
        form = SettingsForm.load(repo)
        stored = form
    }

    fun save() {
        val toSave = form
        error = toSave.validate()
        if (error != null) return
        scope.launch {
            saving = true
            try {
                toSave.save(repo)
                stored = toSave
                saved = true
                onSaved?.invoke()
                // Last: the screen is drawn afresh in the new theme, this form with it.
                AppThemes.chosen = toSave.theme
            } finally {
                saving = false
            }
        }
    }

    val scroll = rememberScrollState()
    val viewport = remember(scroll) { SettingsViewport(scroll) }
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalSettingsViewport provides viewport) {
        Column(
            Modifier
                .fillMaxSize()
                // Before the scroll, so these are the window the sections scroll through.
                .onPlaced { viewport.coordinates = it }
                .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // A column of cards reads badly when stretched across a desktop window.
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(Res.string.settings),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )

                // The server's settings and pairing are only for the server; a folder or a WebDAV
                // server shows its state beside where the notes are.
                val onServer = notesSource == NotesSource.Server
                if (onChangeNotesSource != null) NotesSourceSection(repo, notesSource, onChangeNotesSource, serverStatus, syncStatus)
                if (onServer) ServerSection(form, { form = it }, repo, pairing, serverStatus, syncStatus, onPaired = { onSaved?.invoke() })
                RemindersSection(form, error, { form = it }, onNotificationsAllowed)
                NewNotesSection(form, error) { form = it }
                OrgSection(form, error) { form = it }
                AppearanceSection(form) { form = it }

                SettingsSection(
                    icon = Icons.Filled.Palette,
                    title = stringResource(Res.string.settings_tag_colours),
                    subtitle = stringResource(Res.string.settings_tag_colours_subtitle),
                ) {
                    TagColorSettings(knownTags, form.tagColors) { form = form.copy(tagColors = it) }
                }

                SettingsSection(
                    icon = Icons.Filled.Link,
                    title = stringResource(Res.string.settings_file_links),
                    subtitle = stringResource(Res.string.settings_file_links_subtitle),
                ) {
                    FileLinkSettings(form.fileLinks) { form = form.copy(fileLinks = it) }
                }

                if (onTour != null) {
                    SettingsSection(
                        icon = Icons.Filled.TouchApp,
                        title = stringResource(Res.string.settings_tour),
                        subtitle = stringResource(Res.string.settings_tour_subtitle),
                    ) {
                        ThemedOutlinedButton(onClick = onTour) { Text(stringResource(Res.string.settings_tour_open)) }
                    }
                }
                // Room to scroll the last field out from under the button.
                Spacer(Modifier.height(80.dp))
            }
        }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            error?.let {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            AnimatedVisibility(visible = changed || saved, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                // The theme's own button where it has one: Material's floats on a rounded tile of its own.
                if (LocalAppTheme.current != AppTheme.Standard) ChromeButton(
                    onClick = { if (!saving) save() },
                    modifier = Modifier.height(48.dp),
                    prominent = true,
                    contentPadding = PaddingValues(horizontal = 18.dp),
                ) {
                    Icon(if (saved) Icons.Filled.Check else Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (saved) Res.string.saved else Res.string.save), fontWeight = FontWeight.Bold)
                } else ExtendedFloatingActionButton(
                    onClick = { if (!saving) save() },
                    icon = { Icon(if (saved) Icons.Filled.Check else Icons.Filled.Save, contentDescription = null) },
                    text = { Text(stringResource(if (saved) Res.string.saved else Res.string.save)) },
                )
            }
        }
    }
}

/** Where the notes are kept, with the way to keep them elsewhere. A folder or a WebDAV server shows its state here. */
@Composable
private fun NotesSourceSection(
    repo: SettingsRepository,
    notesSource: NotesSource,
    onChangeNotesSource: () -> Unit,
    serverStatus: @Composable () -> Unit,
    syncStatus: @Composable () -> Unit,
) {
    // Changing the account goes through the welcome screens, which compose all this afresh.
    val webDavAccount = remember(repo, notesSource) { if (notesSource == NotesSource.WebDav) repo.getWebDavAccount() else null }
    SettingsSection(
        icon = if (notesSource is NotesSource.Folder) Icons.Filled.Folder else Icons.Filled.Sync,
        title = stringResource(Res.string.settings_notes),
        subtitle = when (notesSource) {
            is NotesSource.Folder -> stringResource(Res.string.settings_notes_in_folder, notesFolderLabel(notesSource.location))
            NotesSource.Server -> stringResource(Res.string.settings_notes_on_server)
            NotesSource.WebDav -> webDavAccount
                ?.let { stringResource(Res.string.settings_notes_on_webdav_account, it.url, it.username) }
                ?: stringResource(Res.string.settings_notes_on_webdav)
        },
        trailing = { if (notesSource != NotesSource.Server) serverStatus() },
    ) {
        if (notesSource == NotesSource.WebDav) syncStatus()
        ThemedOutlinedButton(onClick = onChangeNotesSource) { Text(stringResource(Res.string.settings_change_notes_source)) }
    }
}

/**
 * Whether the server can be reached, and what conflicts syncing left, next to its settings: there is
 * no bar above them. Where there is nothing to set, it is still somewhere to see the server's state.
 */
@Composable
private fun ServerSection(
    form: SettingsForm,
    onChange: (SettingsForm) -> Unit,
    repo: SettingsRepository,
    pairing: DevicePairing?,
    serverStatus: @Composable () -> Unit,
    syncStatus: @Composable () -> Unit,
    onPaired: () -> Unit,
) {
    SettingsSection(
        icon = Icons.Filled.Computer,
        title = stringResource(Res.string.settings_server),
        subtitle = stringResource(Res.string.settings_server_subtitle),
        trailing = serverStatus,
    ) {
        syncStatus()
        if (canPair) {
            val incomingLink by PairingLinks.pending.collectAsState()
            PairingSettings(
                repo,
                pairing,
                onChanged = onPaired,
                incomingLink = incomingLink,
                onIncomingLinkUsed = { PairingLinks.pending.value = null },
            )
        }
        // Only where there is a computer of this device's own to run a server: not on a phone.
        if (usesLocalServer) {
            if (canPair) SectionDivider()
            Text(stringResource(Res.string.settings_local_server), style = MaterialTheme.typography.titleSmall)
            Hint(
                stringResource(
                    if (canPair) Res.string.settings_local_server_when_unpaired else Res.string.settings_local_server_this_page,
                ),
            )
            ThemedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = form.host,
                onValueChange = { onChange(form.copy(host = it)) },
                label = { Text(stringResource(Res.string.settings_host)) },
                singleLine = true,
            )
            ThemedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = form.portText,
                onValueChange = { onChange(form.copy(portText = it.filter { ch -> ch.isDigit() })) },
                label = { Text(stringResource(Res.string.settings_port)) },
                singleLine = true,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemindersSection(
    form: SettingsForm,
    error: StringResource?,
    onChange: (SettingsForm) -> Unit,
    onNotificationsAllowed: () -> Unit,
) {
    // Turned down on the welcome screens, or never asked: this is where to change one's mind.
    val notifications = rememberNotificationPermission()
    val blocked = notifications != null && !notifications.granted && (form.remindersOn || form.digestOn)
    // Folded like the others, but not over a warning that reminders cannot be shown.
    var folded by foldedUnless(error, Res.string.settings_error_minutes)
    LaunchedEffect(blocked) { if (blocked) folded = false }
    var pickingDigestTime by remember { mutableStateOf(false) }
    if (pickingDigestTime) {
        val state = rememberTimePickerState(initialHour = form.digestTime.hour, initialMinute = form.digestTime.minute, is24Hour = true)
        ThemedAlertDialog(
            onDismissRequest = { pickingDigestTime = false },
            title = { Text(stringResource(Res.string.settings_digest_at)) },
            text = { DialogCentered { TimePicker(state = state) } },
            confirmButton = {
                ThemedTextButton(onClick = {
                    onChange(form.copy(digestTime = LocalTime(state.hour, state.minute)))
                    pickingDigestTime = false
                }) { Text(stringResource(Res.string.ok)) }
            },
            dismissButton = { CancelButton(onClick = { pickingDigestTime = false }) },
        )
    }
    SettingsSection(
        icon = Icons.Filled.Notifications,
        title = stringResource(Res.string.settings_reminders),
        subtitle = stringResource(Res.string.settings_reminders_subtitle),
        folded = folded,
        onFold = { folded = !folded },
    ) {
        if (blocked && notifications != null) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(Res.string.settings_notifications_blocked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    ThemedOutlinedButton(onClick = { notifications.request { granted -> if (granted) onNotificationsAllowed() } }) {
                        Text(stringResource(Res.string.settings_allow_notifications))
                    }
                }
            }
        }
        SwitchRow(stringResource(Res.string.settings_remind_before), form.remindersOn) { onChange(form.copy(remindersOn = it)) }
        if (form.remindersOn) {
            ThemedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = form.leadText,
                onValueChange = { onChange(form.copy(leadText = it.filter { ch -> ch.isDigit() }.take(4))) },
                label = { Text(stringResource(Res.string.settings_minutes_before)) },
                singleLine = true,
            )
        }
        SwitchRow(stringResource(Res.string.settings_digest), form.digestOn) { onChange(form.copy(digestOn = it)) }
        if (form.digestOn) {
            ThemedOutlinedButton(onClick = { pickingDigestTime = true }) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(stringResource(Res.string.settings_at_time, form.digestTime.hhmm()))
            }
        }
    }
}

/**
 * The app's theme, and whether its colours are its own or the wallpaper's — all of them for the
 * standard theme, the accent for the others: that only where Android has wallpaper colours to give.
 */
@Composable
private fun AppearanceSection(form: SettingsForm, onChange: (SettingsForm) -> Unit) {
    var folded by foldedUnless(null)
    SettingsSection(
        icon = Icons.Filled.Brush,
        title = stringResource(Res.string.settings_appearance),
        subtitle = stringResource(Res.string.settings_appearance_subtitle),
        folded = folded,
        onFold = { folded = !folded },
    ) {
        ThemeSettings(form.theme) { onChange(form.copy(theme = it)) }
        if (!wallpaperColorsAvailable) return@SettingsSection
        var explained by remember { mutableStateOf(false) }
        val title = stringResource(Res.string.settings_wallpaper_colours)
        SectionDivider()
        ExplainedOption(
            title = title,
            variable = null,
            hint = stringResource(Res.string.settings_wallpaper_colours_hint),
            open = explained,
            onInfo = { explained = !explained },
            switch = {
                ThemedSwitch(
                    checked = form.wallpaperColors,
                    onCheckedChange = { onChange(form.copy(wallpaperColors = it)) },
                    modifier = Modifier.semantics { contentDescription = title },
                )
            },
        )
    }
}

@Composable
private fun NewNotesSection(form: SettingsForm, error: StringResource?, onChange: (SettingsForm) -> Unit) {
    var folded by foldedUnless(error, Res.string.settings_error_folder, Res.string.settings_error_daily_folder)
    SettingsSection(
        icon = Icons.Filled.EditNote,
        title = stringResource(Res.string.settings_new_notes),
        subtitle = stringResource(Res.string.settings_new_notes_subtitle),
        folded = folded,
        onFold = { folded = !folded },
    ) {
        ThemedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = form.newNotesFolder,
            onValueChange = { onChange(form.copy(newNotesFolder = it)) },
            label = { Text(stringResource(Res.string.settings_new_notes_folder)) },
            placeholder = { Text("inbox") },
            singleLine = true,
        )
        ThemedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = form.dailyFolder,
            onValueChange = { onChange(form.copy(dailyFolder = it)) },
            label = { Text(stringResource(Res.string.settings_dailies_folder)) },
            placeholder = { Text(NoteTemplateSettings.DEFAULT_DAILY_FOLDER) },
            singleLine = true,
        )
        ThemedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = form.author,
            onValueChange = { onChange(form.copy(author = it)) },
            label = { Text(stringResource(Res.string.author)) },
            singleLine = true,
        )
        ThemedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = form.extraHeader,
            onValueChange = { onChange(form.copy(extraHeader = it)) },
            label = { Text(stringResource(Res.string.settings_extra_header)) },
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = ThemeFonts.monospace),
            minLines = 2,
        )
        Hint(stringResource(Res.string.settings_header_note))
    }
}

/**
 * What Emacs holds in its own configuration and no note can say for itself: see
 * [com.korgnote.common.org.OrgSettings].
 *
 * The options are of different kinds — some text, a choice, a number, a switch — so each is laid out
 * the same way to read as one list: its name on a line with its information button, what sets it
 * under that, and a rule before the next. The Org variable it stands for and what gives way to what
 * are behind the button, for whoever wants them.
 */
@Composable
private fun OrgSection(form: SettingsForm, error: StringResource?, onChange: (SettingsForm) -> Unit) {
    // Folded, since most never change these: those who do know Emacs and come looking for them.
    var folded by foldedUnless(
        error,
        Res.string.settings_error_todo_keywords,
        Res.string.settings_error_warning_days,
        Res.string.settings_error_fill_column,
    )
    val changed = form.orgOptionsChanged
    SettingsSection(
        icon = Icons.Filled.Tune,
        title = stringResource(Res.string.settings_org),
        subtitle = when {
            !folded -> stringResource(Res.string.settings_org_subtitle)
            changed == 0 -> stringResource(Res.string.settings_org_as_in_emacs)
            else -> pluralStringResource(Res.plurals.settings_org_changed, changed, changed)
        },
        folded = folded,
        onFold = { folded = !folded },
    ) {
        // Which option's explanation is open: one at a time, so the section stays short.
        var explained by remember { mutableStateOf<String?>(null) }

        @Composable
        fun option(
            variable: String,
            title: StringResource,
            hint: StringResource,
            /** On the title's line, for a setting that is no more than on or off. */
            switch: (@Composable () -> Unit)? = null,
            control: @Composable (title: String) -> Unit = {},
        ) = ExplainedOption(
            title = stringResource(title),
            variable = variable,
            hint = stringResource(hint),
            open = explained == variable,
            onInfo = { explained = variable.takeUnless { explained == it } },
            switch = switch,
            control = control,
        )

        SectionDivider()
        option("org-todo-keywords", Res.string.settings_org_todo_keywords, Res.string.settings_org_todo_keywords_hint) { title ->
            ThemedTextField(
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
                value = form.todoKeywords,
                onValueChange = { onChange(form.copy(todoKeywords = it)) },
                placeholder = { Text("TODO | DONE", fontFamily = ThemeFonts.monospace) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = ThemeFonts.monospace),
            )
        }

        SectionDivider()
        option("org-log-done", Res.string.settings_org_log_done, Res.string.settings_org_log_done_hint) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val choices = listOf(
                    null to Res.string.settings_org_log_done_nothing,
                    LogKind.Time to Res.string.settings_org_log_done_time,
                    LogKind.Note to Res.string.settings_org_log_done_note,
                )
                choices.forEachIndexed { i, (kind, label) ->
                    SegmentedButton(
                        selected = form.logDone == kind,
                        onClick = { onChange(form.copy(logDone = kind)) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = choices.size, baseShape = segmentBaseShape()),
                    ) { Text(stringResource(label)) }
                }
            }
        }

        SectionDivider()
        option("org-deadline-warning-days", Res.string.settings_org_warning_days, Res.string.settings_org_warning_days_hint) { title ->
            ThemedTextField(
                modifier = Modifier.width(120.dp).semantics { contentDescription = title },
                value = form.warningDaysText,
                onValueChange = { onChange(form.copy(warningDaysText = it.filter { ch -> ch.isDigit() }.take(3))) },
                singleLine = true,
            )
        }

        SectionDivider()
        val skipTitle = stringResource(Res.string.settings_org_skip_prewarning)
        option(
            "org-agenda-skip-deadline-prewarning-if-scheduled",
            Res.string.settings_org_skip_prewarning,
            Res.string.settings_org_skip_prewarning_hint,
            switch = {
                ThemedSwitch(
                    checked = form.skipDeadlinePrewarningIfScheduled,
                    onCheckedChange = { onChange(form.copy(skipDeadlinePrewarningIfScheduled = it)) },
                    modifier = Modifier.semantics { contentDescription = skipTitle },
                )
            },
        )

        SectionDivider()
        val drawerTitle = stringResource(Res.string.settings_org_log_into_drawer)
        option(
            "org-log-into-drawer",
            Res.string.settings_org_log_into_drawer,
            Res.string.settings_org_log_into_drawer_hint,
            switch = {
                ThemedSwitch(
                    checked = form.logIntoDrawer,
                    onCheckedChange = { onChange(form.copy(logIntoDrawer = it)) },
                    modifier = Modifier.semantics { contentDescription = drawerTitle },
                )
            },
        )

        SectionDivider()
        val fillTitle = stringResource(Res.string.settings_org_auto_fill)
        option(
            "auto-fill-mode",
            Res.string.settings_org_auto_fill,
            Res.string.settings_org_auto_fill_hint,
            switch = {
                ThemedSwitch(
                    checked = form.autoFill,
                    onCheckedChange = { onChange(form.copy(autoFill = it)) },
                    modifier = Modifier.semantics { contentDescription = fillTitle },
                )
            },
        )
        // The width only means something while filling is on.
        if (form.autoFill) {
            option("fill-column", Res.string.settings_org_fill_column, Res.string.settings_org_fill_column_hint) { title ->
                ThemedTextField(
                    modifier = Modifier.width(120.dp).semantics { contentDescription = title },
                    value = form.fillColumnText,
                    onValueChange = { onChange(form.copy(fillColumnText = it.filter { ch -> ch.isDigit() }.take(3))) },
                    singleLine = true,
                )
            }
        }
    }
}

/**
 * An option whose explanation would crowd the section, laid out as every other such: [title] with
 * its information button at the line's end, the explanation when [open], then [control]. A [switch]
 * sits on the title's line, before the button. An Org option names its Emacs [variable] too.
 */
@Composable
private fun ExplainedOption(
    title: String,
    variable: String?,
    hint: String,
    open: Boolean,
    onInfo: () -> Unit,
    switch: (@Composable () -> Unit)?,
    control: @Composable (title: String) -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.titleSmall)
            switch?.invoke()
            IconButton(onClick = onInfo) {
                Icon(
                    if (open) Icons.Filled.Info else Icons.Outlined.Info,
                    contentDescription = stringResource(Res.string.settings_org_about, title),
                    tint = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OptionExplanation(open, variable, hint)
        control(title)
    }
}

/**
 * What an option does, shown when asked. For an Org option, first the Emacs [variable], set apart as
 * code since it is a name to look up or to type.
 */
@Composable
private fun OptionExplanation(open: Boolean, variable: String?, text: String) {
    AnimatedVisibility(visible = open) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (variable != null) OrgVariable(variable)
                Hint(text)
            }
        }
    }
}

/** An Org option's Emacs variable, under "In Emacs:". */
@Composable
private fun OrgVariable(variable: String) {
    Text(
        stringResource(Res.string.settings_org_variable),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.extraSmall) {
        Text(
            variable,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = ThemeFonts.monospace),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Whether a section that can fold is folded: so it starts, and so it stays until its header is
 * tapped, except that a mistake in one of its fields, one of [opensOn], opens it beside the field.
 */
@Composable
private fun foldedUnless(error: StringResource?, vararg opensOn: StringResource): MutableState<Boolean> {
    val folded = rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(error) { if (error != null && error in opensOn) folded.value = false }
    return folded
}

/**
 * One section of Settings: a card with an icon, a title and what the section is for, then its
 * fields. [trailing] sits at the title's end, for a state such as the server's.
 */
@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
    /** Null for a section always open; else whether it is folded down to its header, which [onFold] toggles. */
    folded: Boolean? = null,
    onFold: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalAppTheme.current
    val viewport = LocalSettingsViewport.current
    val placed = remember { SectionPlacement() }
    val shown = remember { MutableTransitionState(folded != true) }
    shown.targetState = folded != true
    // Opened by a tap, not by a mistake in a field: brought into view once it has finished opening,
    // when its height is what it will be.
    LaunchedEffect(folded) {
        if (folded != false || !placed.opening) return@LaunchedEffect
        placed.opening = false
        snapshotFlow { shown.isIdle }.first { it }
        withFrameNanos {}
        placed.coordinates?.let { viewport?.reveal(it) }
    }
    Column(
        Modifier.fillMaxWidth()
            .onPlaced { placed.coordinates = it }
            .testTag("$SETTINGS_SECTION_TAG$title")
            .themedPanel(theme, MaterialTheme.colorScheme, MaterialTheme.shapes.large),
    ) {
        val header = Modifier.fillMaxWidth().themedPanelHeader(theme)
        val fold = { placed.opening = folded == true; onFold() }
        Row(
            (if (folded == null) header else header.clickable(onClickLabel = title, role = Role.Button, onClick = fold))
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (folded == true) 16.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The icon on a disc of the accent, where the theme has round things; bare otherwise.
            if (theme == AppTheme.Standard || theme == AppTheme.Glass) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            } else {
                Icon(icon, contentDescription = null, tint = panelTitleColor())
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = panelTitleColor(),
                    fontWeight = if (theme == AppTheme.Standard || theme == AppTheme.Glass) null else FontWeight.Bold,
                )
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            trailing()
            if (folded != null) {
                Icon(
                    if (folded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(visibleState = shown) {
            // Held off the header where it is a band of colour: a button at the top touched it.
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = if (theme.hasPanelBand) 12.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

/**
 * The scrolling window Settings' sections sit in, for one that is opened to bring itself into view:
 * [coordinates] are the window's, not the scrolled content's.
 */
private class SettingsViewport(val scroll: ScrollState) {
    var coordinates: LayoutCoordinates? = null

    /**
     * Scrolls, smoothly, so that [section] is on screen as best it can be: all of it when it fits,
     * by as little as shows its bottom (or its top, if that is above); its header at the top when it
     * is taller than the window. Nothing when it is all on screen already.
     */
    suspend fun reveal(section: LayoutCoordinates) {
        val window = coordinates?.takeIf { it.isAttached } ?: return
        if (!section.isAttached) return
        val top = window.localPositionOf(section, Offset.Zero).y
        val height = section.size.height
        val bottom = top + height
        val windowHeight = window.size.height
        val by = when {
            top >= 0f && bottom <= windowHeight -> return
            height > windowHeight || top < 0f -> top
            else -> bottom - windowHeight
        }
        scroll.animateScrollBy(by, tween(REVEAL_MILLIS, easing = FastOutSlowInEasing))
    }
}

/** Where a section is, and whether a tap has just asked it to open. */
private class SectionPlacement {
    var coordinates: LayoutCoordinates? = null
    var opening = false
}

/** A section's tag, before its title: for tests to find all of it. */
internal const val SETTINGS_SECTION_TAG = "settings-section:"

private val LocalSettingsViewport = staticCompositionLocalOf<SettingsViewport?> { null }

/** How long bringing an opened section into view takes. */
private const val REVEAL_MILLIS = 350

/** A setting turned on and off: the whole row toggles it, not only the switch. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 16.dp), style = MaterialTheme.typography.bodyLarge)
        ThemedSwitch(checked = checked, onCheckedChange = null)
    }
}

/** A line under a setting saying more about it. */
@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SectionDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

// Previews

private val previewKnownTags = listOf("work", "home", "errand", "reading", "garden", "travel", "health", "ideas")

/** Notes on the server, which last synced a few minutes ago. */
@Composable
private fun SettingsScreenServerPreview(dark: Boolean) = PreviewTheme(dark) {
    val repo = remember { InMemorySettingsRepository(initialHost = "notes.example.com").apply { setNewNotesFolder("inbox") } }
    val lastSynced = remember { Clock.System.now() - 5.minutes }
    SettingsScreen(
        repo = repo,
        serverStatus = { ServerStatusIcon(unreachable = null, syncing = false, lastSynced = lastSynced, onRetry = {}) },
        syncStatus = { SyncStatusText(unreachable = null, syncing = false, lastSynced = lastSynced) },
        knownTags = previewKnownTags,
        notesSource = NotesSource.Server,
        onChangeNotesSource = {},
        onTour = {},
    )
}

@Preview(name = "Light")
@Composable
private fun SettingsScreenServerLightPreview() = SettingsScreenServerPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun SettingsScreenServerDarkPreview() = SettingsScreenServerPreview(dark = true)

@Preview
@Composable
private fun SettingsScreenServerThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { SettingsScreenServerPreview(dark = false) }

/** Notes in a folder another app syncs: no server section. */
@Composable
private fun SettingsScreenFolderPreview(dark: Boolean) = PreviewTheme(dark) {
    val repo = remember { InMemorySettingsRepository(initialNotesSource = NotesSource.Folder("/home/me/Notes")) }
    SettingsScreen(
        repo = repo,
        knownTags = previewKnownTags,
        notesSource = NotesSource.Folder("/home/me/Notes"),
        onChangeNotesSource = {},
    )
}

@Preview(name = "Light")
@Composable
private fun SettingsScreenFolderLightPreview() = SettingsScreenFolderPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun SettingsScreenFolderDarkPreview() = SettingsScreenFolderPreview(dark = true)

@Preview
@Composable
private fun SettingsScreenFolderThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { SettingsScreenFolderPreview(dark = false) }

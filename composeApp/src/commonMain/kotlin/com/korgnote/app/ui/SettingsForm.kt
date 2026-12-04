package com.korgnote.app.ui

import com.korgnote.app.data.NoteTemplateSettings
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.data.usesLocalServer
import com.korgnote.app.files.FileLinkMapping
import com.korgnote.app.notifications.ReminderSettings
import com.korgnote.common.fs.NotePaths
import com.korgnote.common.org.LogKind
import com.korgnote.common.org.MAX_DEADLINE_WARNING_DAYS
import com.korgnote.common.org.MAX_FILL_COLUMN
import com.korgnote.common.org.MIN_FILL_COLUMN
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSettings
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.settings_error_daily_folder
import korgnote.composeapp.generated.resources.settings_error_fill_column
import korgnote.composeapp.generated.resources.settings_error_folder
import korgnote.composeapp.generated.resources.settings_error_host_port
import korgnote.composeapp.generated.resources.settings_error_minutes
import korgnote.composeapp.generated.resources.settings_error_todo_keywords
import korgnote.composeapp.generated.resources.settings_error_warning_days
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource

/** What Settings holds, as it was typed: tidied only when it is saved. */
internal data class SettingsForm(
    val host: String = "",
    val portText: String = "",
    val remindersOn: Boolean = true,
    val leadText: String = "",
    val digestOn: Boolean = false,
    val digestTime: LocalTime = ReminderSettings().digestTime,
    val newNotesFolder: String = "",
    val fileLinks: List<FileLinkMapping> = emptyList(),
    val author: String = "",
    val dailyFolder: String = "",
    val extraHeader: String = "",
    val tagColors: Map<String, Int> = emptyMap(),
    val todoKeywords: String = "",
    val logDone: LogKind? = null,
    val warningDaysText: String = "",
    val skipDeadlinePrewarningIfScheduled: Boolean = false,
    val logIntoDrawer: Boolean = false,
    val autoFill: Boolean = false,
    val fillColumnText: String = "",
    val wallpaperColors: Boolean = false,
    val theme: AppTheme = AppTheme.Standard,
    val themeMode: ThemeMode = ThemeMode.System,
) {
    private val port: Int? get() = portText.toIntOrNull()
    private val lead: Int? get() = leadText.toIntOrNull()
    private val folder: String get() = newNotesFolder.trim().trim('/')
    private val daily: String get() = dailyFolder.trim().trim('/')
    private val warningDays: Int? get() = warningDaysText.toIntOrNull()
    private val fillColumn: Int? get() = fillColumnText.toIntOrNull()

    /**
     * How many of the Org options differ from what Org ships, as typed: what the folded Org section
     * says of itself, so that a changed one is not forgotten behind the fold.
     */
    val orgOptionsChanged: Int
        get() {
            val org = OrgSettings()
            return listOf(
                todoKeywords.isNotBlank(),
                logDone != org.logDone,
                warningDays != org.deadlineWarningDays,
                skipDeadlinePrewarningIfScheduled != org.skipDeadlinePrewarningIfScheduled,
                logIntoDrawer != org.logIntoDrawer,
                autoFill != org.autoFill,
                // Only once filling is on: off, the width is not used, nor shown.
                autoFill && fillColumn != org.fillColumn,
            ).count { it }
        }

    /** What is the first thing wrong with it, in the order of the form; null when it can be saved. */
    fun validate(): StringResource? {
        val port = port
        val lead = lead
        return when {
            usesLocalServer && (host.isBlank() || port == null || port !in 1..65535) -> Res.string.settings_error_host_port
            remindersOn && (lead == null || lead !in 0..1440) -> Res.string.settings_error_minutes
            // Checked as a note path would be, so a bad folder is refused here and not by the server.
            folder.isNotEmpty() && NotePaths.normalize("$folder/x.org") == null -> Res.string.settings_error_folder
            daily.isNotEmpty() && NotePaths.normalize("$daily/x.org") == null -> Res.string.settings_error_daily_folder
            !OrgSettings.areTodoKeywords(todoKeywords) -> Res.string.settings_error_todo_keywords
            warningDays.let { it == null || it !in 0..MAX_DEADLINE_WARNING_DAYS } -> Res.string.settings_error_warning_days
            autoFill && fillColumn.let { it == null || it !in MIN_FILL_COLUMN..MAX_FILL_COLUMN } -> Res.string.settings_error_fill_column
            else -> fileLinkMappingsError(fileLinks)
        }
    }

    /** Writes it to [repo], tidied. For a form [validate] has nothing to say about. */
    fun save(repo: SettingsRepository) {
        val port = port
        if (usesLocalServer && port != null) {
            repo.setServerHost(host.trim())
            repo.setServerPort(port)
        }
        val current = repo.getReminderSettings()
        repo.setReminderSettings(
            ReminderSettings(
                enabled = remindersOn,
                leadMinutes = lead ?: current.leadMinutes,
                digestEnabled = digestOn,
                digestTime = digestTime,
            ),
        )
        repo.setNewNotesFolder(folder)
        repo.setNoteTemplate(NoteTemplateSettings(author.trim(), daily, extraHeader.trimEnd()))
        repo.setTagColors(tagColors)
        TagColors.chosen = tagColors
        val org = OrgSettings(
            todoKeywords = todoKeywords,
            logDone = logDone,
            deadlineWarningDays = warningDays ?: repo.getOrgSettings().deadlineWarningDays,
            skipDeadlinePrewarningIfScheduled = skipDeadlinePrewarningIfScheduled,
            logIntoDrawer = logIntoDrawer,
            autoFill = autoFill,
            // Off, a width left half typed is not worth refusing: the one kept stays.
            fillColumn = fillColumn?.takeIf { it in MIN_FILL_COLUMN..MAX_FILL_COLUMN } ?: repo.getOrgSettings().fillColumn,
        ).tidied()
        repo.setOrgSettings(org)
        // In force from here on; what is already on screen is the caller's to bring up to date.
        OrgDefaults.settings = org
        repo.setWallpaperColors(wallpaperColors)
        // Kept here; put in force by the screen, last, since that draws it afresh.
        repo.setTheme(theme.takeUnless { it == AppTheme.Standard }?.name)
        // By name always, the system's too: once chosen here it is no longer the theme's to say.
        repo.setThemeMode(themeMode.name)
        WallpaperColors.on.value = wallpaperColors
        repo.setFileLinkMappings(
            fileLinks.filter { it.from.isNotBlank() }.map { FileLinkMapping(it.from.trim(), it.to.trim()) },
        )
    }

    companion object {
        fun load(repo: SettingsRepository): SettingsForm {
            val reminders = repo.getReminderSettings()
            val template = repo.getNoteTemplate()
            val org = repo.getOrgSettings()
            return SettingsForm(
                host = repo.getServerHost(),
                portText = repo.getServerPort().toString(),
                remindersOn = reminders.enabled,
                leadText = reminders.leadMinutes.toString(),
                digestOn = reminders.digestEnabled,
                digestTime = reminders.digestTime,
                newNotesFolder = repo.getNewNotesFolder(),
                fileLinks = repo.getFileLinkMappings(),
                author = template.author,
                dailyFolder = template.dailyFolder,
                extraHeader = template.extraHeader,
                tagColors = repo.getTagColors(),
                todoKeywords = org.todoKeywords,
                logDone = org.logDone,
                warningDaysText = org.deadlineWarningDays.toString(),
                skipDeadlinePrewarningIfScheduled = org.skipDeadlinePrewarningIfScheduled,
                logIntoDrawer = org.logIntoDrawer,
                autoFill = org.autoFill,
                fillColumnText = org.fillColumn.toString(),
                wallpaperColors = repo.getWallpaperColors(),
                theme = AppTheme.named(repo.getTheme()),
                themeMode = ThemeMode.stored(repo.getThemeMode(), AppTheme.named(repo.getTheme())),
            )
        }
    }
}

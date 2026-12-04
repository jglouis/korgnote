package com.korgnote.app.data

import com.korgnote.app.files.FileLinkMapping
import com.korgnote.app.notifications.ReminderSettings
import com.korgnote.common.org.OrgSettings

interface SettingsRepository {
    fun getServerHost(): String
    fun getServerPort(): Int

    fun setServerHost(host: String)
    fun setServerPort(port: Int)

    /**
     * The computer this device is paired with, or null. While paired, the app reaches the server
     * there, over TLS; [getServerHost] and [getServerPort] name the server on this computer
     * itself, which is what the desktop app and the web client use.
     */
    fun getPairedServer(): PairedServer?

    fun setPairedServer(server: PairedServer?)

    /**
     * Whether this device is paired with a server that cannot be read back, as when the keyring
     * its token is sealed with will not open. [getPairedServer] is null then, but the device is not
     * unpaired: it syncs with nothing until it is paired again, rather than with whatever answers
     * on this computer in its place.
     */
    fun isPairingUnreadable(): Boolean = false

    /**
     * Where the notes are: the server's replica, or a folder of the user's. Null until chosen; see
     * [chosenNotesSource], which is what to read.
     */
    fun getNotesSource(): NotesSource?

    fun setNotesSource(source: NotesSource)

    /**
     * The WebDAV folder the notes sync with when they are kept there (experimental); null until one
     * is set up. Where WebDAV is not offered there is never one, which is what the defaults say.
     */
    fun getWebDavAccount(): WebDavAccount? = null

    fun setWebDavAccount(account: WebDavAccount?) {}

    /** Reminder lead time and daily digest (T18). */
    fun getReminderSettings(): ReminderSettings

    fun setReminderSettings(settings: ReminderSettings)

    /**
     * Where a new note goes (T20), relative to the notes directory; empty for its top. A capture
     * inbox: the folder a note typed in a hurry lands in, to be filed properly later.
     */
    fun getNewNotesFolder(): String

    fun setNewNotesFolder(folder: String)

    /**
     * Notes pinned for quick access, as paths in the order they are shown. Kept per device: what a
     * phone needs at hand is not what a desktop does.
     */
    fun getPinnedNotes(): List<String>

    fun setPinnedNotes(paths: List<String>)

    /** Searches kept by name to run again, in the order they are listed. Kept per device, like the pins. */
    fun getSavedSearches(): List<SavedSearch>

    fun setSavedSearches(searches: List<SavedSearch>)

    /**
     * Where the folders file links name are on this device, as [FileLinkMapping]s. Kept per device,
     * like the pins: `~/Sync` is one place on the laptop the notes were written on, another on a phone.
     */
    fun getFileLinkMappings(): List<FileLinkMapping>

    fun setFileLinkMappings(mappings: List<FileLinkMapping>)

    /** The author, daily folder and extra header new notes and dailies are written with. */
    fun getNoteTemplate(): NoteTemplateSettings

    fun setNoteTemplate(settings: NoteTemplateSettings)

    /**
     * Colours chosen for tags, as `RRGGBB` by tag. Kept per device, like the pins; a tag with none
     * gets one from its name, which is the same everywhere without being kept at all.
     */
    fun getTagColors(): Map<String, Int>

    fun setTagColors(colors: Map<String, Int>)

    /**
     * Where each recently read note was left, most recently read first, so a note opens again where
     * it was left and the first of them is the one the app opens on. Kept per device, like the pins.
     */
    fun getReadingPlaces(): List<ReadingPlace>

    fun setReadingPlaces(places: List<ReadingPlace>)

    /**
     * What Emacs would hold in its own configuration, and no note can say for itself: the default
     * TODO keywords, what done records, and how deadlines are warned of. Kept per device, as an
     * Emacs configuration is per computer. Whoever sets them also puts them in force: see
     * [com.korgnote.common.org.OrgDefaults].
     */
    fun getOrgSettings(): OrgSettings

    fun setOrgSettings(settings: OrgSettings)

    /** The tab, and the calendar's view, the app was last left on, to open on again. */
    fun getLastScreen(): LastScreen

    fun setLastScreen(screen: LastScreen)

    /**
     * Whether the app takes its colours from the wallpaper, where Android makes them (12 and on),
     * rather than its own. Off unless chosen: the app's own colours are what it looks like. Kept per
     * device, as the wallpaper is.
     */
    fun getWallpaperColors(): Boolean = false

    fun setWallpaperColors(on: Boolean) {}

    /** The app's theme, by name; null for the standard one. Kept per device, like the tag colours. */
    fun getTheme(): String? = null

    fun setTheme(name: String?) {}

    /**
     * Whether the app is light, dark or as the system is, by name; null where none was ever chosen,
     * which is for the theme to say. Kept per device, with the theme.
     */
    fun getThemeMode(): String? = null

    fun setThemeMode(name: String?) {}
}

/** Pinned notes as one stored string, a path per line: a note path never holds a line break. */
internal fun encodePinnedNotes(paths: List<String>): String = paths.joinToString("\n")

internal fun decodePinnedNotes(stored: String?): List<String> =
    stored.orEmpty().split('\n').filter { it.isNotBlank() }


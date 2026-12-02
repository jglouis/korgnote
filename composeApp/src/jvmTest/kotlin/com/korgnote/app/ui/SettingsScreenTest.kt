package com.korgnote.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.NoteTemplateSettings
import com.korgnote.app.data.NotesSource
import com.korgnote.app.data.WebDavAccount
import com.korgnote.app.files.FileLinkMapping
import com.korgnote.app.notifications.ReminderSettings
import com.korgnote.common.org.LogKind
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSettings
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The form behind Settings: what it opens on, when it offers to save, what it refuses and what it writes. */
@OptIn(ExperimentalTestApi::class)
class SettingsScreenTest {
    private val repo = InMemorySettingsRepository(initialHost = "box.local", initialPort = 8123).apply {
        setReminderSettings(ReminderSettings(enabled = true, leadMinutes = 15, digestEnabled = false, digestTime = LocalTime(7, 45)))
        setNewNotesFolder("inbox")
        setNoteTemplate(NoteTemplateSettings(author = "Ada", dailyFolder = "days", extraHeader = "#+TODO: A | B"))
    }
    private var saves = 0

    @AfterTest
    fun forgetTheColours() {
        TagColors.chosen = emptyMap()
        OrgDefaults.settings = OrgSettings()
    }

    /**
     * Settings as the app shows it, with Reminders, New notes and Appearance opened unless [folded]:
     * they start folded, and most tests are about what is in them.
     */
    private fun ComposeUiTest.show(
        source: NotesSource = NotesSource.Server,
        onChangeSource: (() -> Unit)? = null,
        folded: Boolean = false,
    ) {
        setContent {
            MaterialTheme {
                SettingsScreen(
                    repo = repo,
                    onSaved = { saves++ },
                    notesSource = source,
                    onChangeNotesSource = onChangeSource,
                )
            }
        }
        if (!folded) {
            waitForIdle()
            for (section in listOf("Reminders", "New notes", "Appearance")) {
                onNodeWithText(section).performScrollTo().performClick()
                waitForIdle()
            }
        }
    }

    @Test
    fun remindersNewNotesAndAppearanceStartFolded() = runComposeUiTest {
        show(folded = true)
        waitForIdle()
        field(minutesLabel).assertDoesNotExist()
        field(notesFolderLabel).assertDoesNotExist()
        onNodeWithText("Terminal").assertDoesNotExist()

        onNodeWithText("New notes").performScrollTo().performClick()
        waitForIdle()
        field(notesFolderLabel).assertExists()
    }

    /** A mistake in a folded section is shown with it open, where the field is. */
    @Test
    fun aRefusedFieldOpensItsSection() = runComposeUiTest {
        show()
        waitForIdle()
        field(minutesLabel).performScrollTo().performTextReplacement("")
        onNodeWithText("Reminders").performScrollTo().performClick()
        waitForIdle()
        field(minutesLabel).assertDoesNotExist()
        save()
        waitForIdle()
        field(minutesLabel).assertExists()
    }

    private fun ComposeUiTest.field(label: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasText(label, substring = true))

    private val hostLabel = "Host (usually localhost)"
    private val minutesLabel = "Minutes before"
    private val notesFolderLabel = "Folder for new notes (empty for the top)"
    private val dailiesLabel = "Folder for dailies (empty for the top)"
    private val headerLabel = "Extra header lines, such as #+TODO:"

    private fun ComposeUiTest.save() {
        onNodeWithText("Save", useUnmergedTree = true).performClick()
        waitForIdle()
    }

    @Test
    fun itOpensOnWhatIsSavedAndOffersNoSave() = runComposeUiTest {
        show()
        waitForIdle()

        field(hostLabel).assertTextContains("box.local")
        field("Port").assertTextContains("8123")
        field(minutesLabel).assertTextContains("15")
        field(notesFolderLabel).assertTextContains("inbox")
        field(dailiesLabel).assertTextContains("days")
        field("Author").assertTextContains("Ada")
        field(headerLabel).assertTextContains("#+TODO: A | B")
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aChangeOffersSaveAndUndoingItTakesTheOfferAway() = runComposeUiTest {
        show()
        waitForIdle()

        field("Author").performTextReplacement("Grace")
        onNodeWithText("Save", useUnmergedTree = true).assertExists()

        field("Author").performTextReplacement("Ada")
        waitForIdle()
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun savingWritesEverythingTidiedAndSaysSo() = runComposeUiTest {
        show()
        waitForIdle()

        field(hostLabel).performTextReplacement("  other.local ")
        field("Port").performTextReplacement("9000")
        field(minutesLabel).performTextReplacement("30")
        field(notesFolderLabel).performTextReplacement(" /notes/inbox/ ")
        field(dailiesLabel).performTextReplacement(" /journal/ ")
        field("Author").performTextReplacement("  Grace ")
        field(headerLabel).performTextReplacement("#+TODO: X | Y\n\n")
        save()

        assertEquals("other.local", repo.getServerHost())
        assertEquals(9000, repo.getServerPort())
        assertEquals(ReminderSettings(true, 30, false, LocalTime(7, 45)), repo.getReminderSettings())
        assertEquals("notes/inbox", repo.getNewNotesFolder())
        assertEquals(NoteTemplateSettings("Grace", "journal", "#+TODO: X | Y"), repo.getNoteTemplate())
        assertEquals(1, saves)
        // Nothing to save any more, though what was typed stays as it was typed.
        field(hostLabel).assertTextContains("  other.local ")
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()
    }

    // --- Org defaults ---

    private val keywordsLabel = "Default TODO keywords"

    /** An Org option's field: its name is on the line above it, so it is found by what it is called. */
    private fun ComposeUiTest.orgField(name: String): SemanticsNodeInteraction = onNode(hasSetTextAction() and hasContentDescription(name))
    private val warningLabel = "Days of warning before a deadline"
    private val skipLabel = "No deadline warning for a scheduled entry"
    private val drawerLabel = "Log state changes in a :LOGBOOK: drawer"

    /** Opens the Org section, folded until asked for. */
    private fun ComposeUiTest.openOrg() {
        onNodeWithText("Org Mode settings").performScrollTo().performClick()
        waitForIdle()
    }

    @Test
    fun theOrgSectionStartsFoldedAndSaysItIsAsInEmacs() = runComposeUiTest {
        show()
        waitForIdle()
        onNodeWithText("As in Emacs. Tap to change.").assertExists()
        orgField(keywordsLabel).assertDoesNotExist()

        openOrg()
        orgField(keywordsLabel).assertExists()
        onNodeWithText("As in Emacs. Tap to change.").assertDoesNotExist()

        // Folded again, a change made is not hidden: the header counts it.
        onNodeWithContentDescription(drawerLabel).performScrollTo().performClick()
        openOrg()
        onNodeWithText("1 option changed from Emacs’s default").assertExists()
    }

    @Test
    fun theOrgSectionCountsWhatIsSavedOffOrgsOwn() = runComposeUiTest {
        repo.setOrgSettings(OrgSettings(logDone = LogKind.Time, logIntoDrawer = true))
        show()
        waitForIdle()
        onNodeWithText("2 options changed from Emacs’s defaults").assertExists()
    }

    /** A mistake in a folded Org option is shown with the section open, where the field is. */
    @Test
    fun aRefusedOrgOptionOpensTheSection() = runComposeUiTest {
        repo.setOrgSettings(OrgSettings(deadlineWarningDays = 7))
        show()
        waitForIdle()
        openOrg()
        orgField(warningLabel).performScrollTo().performTextReplacement("")
        openOrg()
        orgField(warningLabel).assertDoesNotExist()
        save()
        waitForIdle()
        orgField(warningLabel).assertExists()
    }

    @Test
    fun logIntoDrawerIsSavedAndPutInForce() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()
        onNodeWithContentDescription(drawerLabel).performScrollTo().performClick()
        save()
        assertEquals(OrgSettings(logIntoDrawer = true), repo.getOrgSettings())
        assertEquals(OrgSettings(logIntoDrawer = true), OrgDefaults.settings)
    }

    /** The width shows only once filling is on, and is checked then. */
    @Test
    fun autoFillIsSavedWithItsWidth() = runComposeUiTest {
        val fillLabel = "Fill what you write"
        val widthLabel = "Width to fill to, in characters"
        show()
        waitForIdle()
        openOrg()
        orgField(widthLabel).assertDoesNotExist()
        onNodeWithContentDescription(fillLabel).performScrollTo().performClick()
        orgField(widthLabel).performScrollTo().assertTextContains("70")

        orgField(widthLabel).performTextReplacement("5")
        save()
        waitForIdle()
        onNodeWithText("Please enter a width to fill to (20-200).").assertExists()
        assertEquals(OrgSettings(), repo.getOrgSettings())

        orgField(widthLabel).performScrollTo().performTextReplacement("72")
        save()
        assertEquals(OrgSettings(autoFill = true, fillColumn = 72), repo.getOrgSettings())
        assertEquals(OrgSettings(autoFill = true, fillColumn = 72), OrgDefaults.settings)
    }

    @Test
    fun theOrgDefaultsOpenOnWhatOrgShips() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()
        orgField(keywordsLabel).assertTextContains("")
        orgField(warningLabel).assertTextContains("14")
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()
    }

    /** What a setting stands for in Emacs is there for whoever asks, and out of the way otherwise. */
    @Test
    fun anOrgSettingExplainsItselfOnlyWhenAsked() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()
        onNodeWithText("org-log-done").assertDoesNotExist()
        onNodeWithText("org-deadline-warning-days").assertDoesNotExist()

        onNodeWithContentDescription("About: When an entry is done, record").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("org-log-done").assertExists()
        onNodeWithText("A note with #+STARTUP: logdone, lognotedone or nologdone keeps its own.").assertExists()

        // Another one takes its place; the same one again closes it.
        onNodeWithContentDescription("About: $warningLabel").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("org-log-done").assertDoesNotExist()
        onNodeWithText("org-deadline-warning-days").assertExists()
        onNodeWithContentDescription("About: $warningLabel").performClick()
        waitForIdle()
        onNodeWithText("org-deadline-warning-days").assertDoesNotExist()

        // Asking is not changing: there is nothing to save, and the switch beside its button is as it was.
        onNodeWithContentDescription("About: $skipLabel").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("org-agenda-skip-deadline-prewarning-if-scheduled").assertExists()
        onNodeWithText("Save", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun theOrgDefaultsOpenOnWhatIsSaved() = runComposeUiTest {
        repo.setOrgSettings(OrgSettings("TODO NEXT | DONE", LogKind.Time, 7, true))
        show()
        waitForIdle()
        openOrg()
        orgField(keywordsLabel).assertTextContains("TODO NEXT | DONE")
        orgField(warningLabel).assertTextContains("7")
    }

    @Test
    fun savingTheOrgDefaultsKeepsThemAndPutsThemInForce() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()

        orgField(keywordsLabel).performScrollTo().performTextReplacement("#+TODO: TODO NEXT | DONE\n")
        onNodeWithText("The time").performScrollTo().performClick()
        orgField(warningLabel).performScrollTo().performTextReplacement("5")
        onNodeWithContentDescription(skipLabel).performScrollTo().performClick()
        save()

        val kept = OrgSettings("TODO NEXT | DONE", LogKind.Time, 5, true)
        assertEquals(kept, repo.getOrgSettings())
        assertEquals(kept, OrgDefaults.settings)
        assertEquals(1, saves)
    }

    @Test
    fun keywordsOrgWouldNotReadAreRefused() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()
        orgField(keywordsLabel).performScrollTo().performTextReplacement("todo | done")
        save()
        assertRefused("Please write the TODO keywords as after #+TODO:, in capitals, such as TODO NEXT | DONE.")
        assertEquals(OrgSettings(), repo.getOrgSettings())
        assertEquals(OrgSettings(), OrgDefaults.settings)
    }

    @Test
    fun warningDaysOutOfRangeAreRefused() = runComposeUiTest {
        show()
        waitForIdle()
        openOrg()
        orgField(warningLabel).performScrollTo().performTextReplacement("400")
        save()
        assertRefused("Please enter how many days of warning (0-365).")
        orgField(warningLabel).performTextReplacement("")
        save()
        assertRefused("Please enter how many days of warning (0-365).")
    }

    private fun ComposeUiTest.assertRefused(message: String) {
        onNodeWithText(message).assertExists()
        assertEquals(0, saves)
        assertEquals("box.local", repo.getServerHost())
        assertEquals("inbox", repo.getNewNotesFolder())
    }

    @Test
    fun aBlankHostIsRefused() = runComposeUiTest {
        show()
        waitForIdle()
        field(hostLabel).performTextReplacement("  ")
        field(notesFolderLabel).performTextReplacement("elsewhere")
        save()
        assertRefused("Please enter a valid host and port (1-65535).")
    }

    @Test
    fun aPortOutOfRangeIsRefused() = runComposeUiTest {
        show()
        waitForIdle()
        field("Port").performTextReplacement("70000")
        save()
        assertRefused("Please enter a valid host and port (1-65535).")
    }

    @Test
    fun minutesOutOfRangeAreRefused() = runComposeUiTest {
        show()
        waitForIdle()
        field(minutesLabel).performTextReplacement("1441")
        save()
        assertRefused("Please enter how many minutes before (0-1440).")
    }

    @Test
    fun aFolderOutsideTheNotesIsRefused() = runComposeUiTest {
        show()
        waitForIdle()
        field(notesFolderLabel).performTextReplacement("../outside")
        save()
        assertRefused("Please enter a folder inside the notes, like inbox or notes/inbox.")
    }

    @Test
    fun aDailiesFolderOutsideTheNotesIsRefused() = runComposeUiTest {
        show()
        waitForIdle()
        field(dailiesLabel).performTextReplacement("../outside")
        save()
        assertRefused("Please enter a folder inside the notes for dailies, like daily.")
    }

    @Test
    fun aFileLinkFolderWrittenWronglyIsRefused() = runComposeUiTest {
        repo.setFileLinkMappings(listOf(FileLinkMapping("Sync", "/data/sync")))
        show()
        waitForIdle()
        field("Author").performTextReplacement("Grace")
        save()
        assertRefused("Please write each folder in links as the links do, starting with ~ or /.")
    }

    /** One thing at a time, in the order of the form. */
    @Test
    fun theFirstThingWrongIsTheOneSaid() = runComposeUiTest {
        show()
        waitForIdle()
        field("Port").performTextReplacement("0")
        field(minutesLabel).performTextReplacement("1441")
        save()
        onNodeWithText("Please enter a valid host and port (1-65535).").assertExists()
        onNodeWithText("Please enter how many minutes before (0-1440).").assertDoesNotExist()
    }

    @Test
    fun whatWasRefusedStopsBeingSaidOnceRight() = runComposeUiTest {
        show()
        waitForIdle()
        field("Port").performTextReplacement("70000")
        save()
        field("Port").performTextReplacement("7000")
        save()
        onNodeWithText("Please enter a valid host and port (1-65535).").assertDoesNotExist()
        assertEquals(7000, repo.getServerPort())
    }

    @Test
    fun minutesAreNotAskedOfRemindersTurnedOff() = runComposeUiTest {
        show()
        waitForIdle()
        field(minutesLabel).performTextReplacement("")
        onNodeWithText("Remind me before timed entries").performScrollTo().performClick()
        waitForIdle()
        onAllNodesWithText(minutesLabel).assertCountEquals(0)
        save()

        // The minutes it had, kept for when they are turned back on.
        assertEquals(ReminderSettings(false, 15, false, LocalTime(7, 45)), repo.getReminderSettings())
    }

    @Test
    fun thePortAndTheMinutesTakeOnlyDigits() = runComposeUiTest {
        show()
        waitForIdle()
        field("Port").performTextReplacement("80a81")
        field("Port").assertTextContains("8081")
        field(minutesLabel).performTextReplacement("1x23456")
        field(minutesLabel).assertTextContains("1234")
    }

    @Test
    fun theDigestsTimeShowsWithItAndIsPickedInADialog() = runComposeUiTest {
        show()
        waitForIdle()
        onNodeWithText("At 07:45").assertDoesNotExist()

        onNodeWithText("Morning digest of the day's agenda").performScrollTo().performClick()
        onNodeWithText("At 07:45").performScrollTo().performClick()
        onNodeWithText("Morning digest at").assertExists()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Morning digest at").assertDoesNotExist()
        onNodeWithText("At 07:45").performScrollTo().performClick()
        onNodeWithText("OK").performClick()
        onNodeWithText("Morning digest at").assertDoesNotExist()
        save()

        assertEquals(ReminderSettings(true, 15, true, LocalTime(7, 45)), repo.getReminderSettings())
    }

    @Test
    fun tagColoursTakeEffectOnceSaved() = runComposeUiTest {
        repo.setTagColors(mapOf("work" to 0xC62828))
        show()
        waitForIdle()
        assertEquals(emptyMap(), TagColors.chosen)

        field("Author").performTextReplacement("Grace")
        save()

        assertEquals(mapOf("work" to 0xC62828), TagColors.chosen)
    }

    @Test
    fun blankFileLinksAreLeftOutAndTheRestTrimmed() = runComposeUiTest {
        repo.setFileLinkMappings(listOf(FileLinkMapping(" ~/Sync ", " /data/sync "), FileLinkMapping("", "")))
        show()
        waitForIdle()
        field("Author").performTextReplacement("Grace")
        save()

        assertEquals(listOf(FileLinkMapping("~/Sync", "/data/sync")), repo.getFileLinkMappings())
    }

    @Test
    fun onTheServerItsSectionShowsAndWhereTheNotesAreOnlyWhenOffered() = runComposeUiTest {
        show()
        waitForIdle()
        onNodeWithText("Host (usually localhost)", substring = true).assertExists()
        onNodeWithText("Change where notes are").assertDoesNotExist()
    }

    @Test
    fun whereTheNotesAreCanBeChangedWhenOffered() = runComposeUiTest {
        var changing = 0
        show(onChangeSource = { changing++ })
        onNodeWithText("Synced with the KorgNote server on your computer.").assertExists()
        onNodeWithText("Change where notes are").performScrollTo().performClick()
        assertEquals(1, changing)
    }

    @Test
    fun inAFolderTheServersSectionGoes() = runComposeUiTest {
        show(source = NotesSource.Folder("/some/where"), onChangeSource = {})
        onNodeWithText("In the folder", substring = true).assertExists()
        onNodeWithText("Host (usually localhost)", substring = true).assertDoesNotExist()
    }

    @Test
    fun onWebDavItSaysWhichFolderAndAs() = runComposeUiTest {
        repo.setWebDavAccount(WebDavAccount("https://cloud.example/notes", "ada", "secret"))
        show(source = NotesSource.WebDav, onChangeSource = {})
        onNodeWithText("Synced with the WebDAV folder https://cloud.example/notes, as ada. Experimental.").assertExists()
        onNodeWithText("Host (usually localhost)", substring = true).assertDoesNotExist()
    }

    @Test
    fun onWebDavWithNoAccountItSaysSoPlainly() = runComposeUiTest {
        show(source = NotesSource.WebDav, onChangeSource = {})
        onNodeWithText("Synced with a WebDAV server. Experimental.").assertExists()
    }
}

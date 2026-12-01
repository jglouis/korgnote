package com.korgnote.app.viewmodel

import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.decodeOrgSettings
import com.korgnote.app.data.encodeOrgSettings
import com.korgnote.common.org.LogKind
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSettings
import com.korgnote.common.org.agenda.AgendaKind
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The Org settings saved while the notes are on screen: what is shown follows, without the app being
 * opened again and without any note changing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OrgSettingsChangeTest {
    private val plain = "plain.org"
    private val own = "own.org"
    private val today = LocalDate(2026, 11, 2)
    private val files = mutableMapOf(
        plain to "* NEXT Tax return\nSCHEDULED: <2026-11-04 Wed> DEADLINE: <2026-11-10 Tue>\n* TODO Other\nDEADLINE: <2026-11-10 Tue>\n",
        own to "#+TODO: TODO | DONE\n* NEXT A word here\nSCHEDULED: <2026-11-05 Thu>\n",
    )
    private lateinit var repository: FakeSyncApi

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeSyncApi(files)
    }

    @AfterTest
    fun tearDown() {
        OrgDefaults.settings = OrgSettings()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): NotesViewModel {
        val store = DocumentStore(InMemoryReplicaStorage())
        return NotesViewModel(
            SyncEngine(store, repository), store,
            today = { today },
            now = { LocalDateTime(2026, 11, 2, 9, 30) },
            background = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private fun NotesViewModel.keywordOf(title: String) = agenda.index.entries.first { it.title == title }.todo

    @Test
    fun otherDefaultKeywordsHaveTheNotesReadAgain() = runTest {
        val viewModel = viewModel()
        viewModel.server.load()
        viewModel.onFileSelected(plain)
        advanceUntilIdle()
        assertEquals(setOf("NEXT Tax return", "Other", "NEXT A word here"), viewModel.agenda.index.entries.map { it.title }.toSet())
        assertEquals(listOf("Other"), viewModel.agenda.index.todos.map { it.title })

        OrgDefaults.settings = OrgSettings(todoKeywords = "TODO NEXT | DONE")
        viewModel.orgSettingsChanged()
        advanceUntilIdle()

        assertEquals("NEXT", viewModel.keywordOf("Tax return"))
        assertEquals(listOf("Tax return", "Other"), viewModel.agenda.index.todos.map { it.title })
        assertEquals(setOf("TODO", "NEXT"), viewModel.todoKeywords.todo, "the open note, which declares none")
        assertEquals(setOf("TODO", "NEXT"), viewModel.stateNotes.keywordsOf(plain).todo)
        // A note with keywords of its own reads as it did.
        assertNull(viewModel.keywordOf("NEXT A word here"))
        assertEquals(setOf("TODO"), viewModel.stateNotes.keywordsOf(own).todo)
        assertEquals(files, repository.files, "nothing was written")
    }

    @Test
    fun theKeywordOfANoteThatDeclaresNoneCanBeSetToADefaultOne() = runTest {
        OrgDefaults.settings = OrgSettings(todoKeywords = "TODO NEXT | DONE", logDone = LogKind.Time)
        val viewModel = viewModel()
        viewModel.server.load()
        viewModel.onFileSelected(own)
        advanceUntilIdle()

        val text = repository.files.getValue(plain)
        viewModel.stateNotes.setTodo(plain, text.indexOf("* NEXT Tax return"), "DONE")
        advanceUntilIdle()

        assertEquals(
            "* DONE Tax return\nCLOSED: [2026-11-02 Mon 09:30] SCHEDULED: <2026-11-04 Wed> DEADLINE: <2026-11-10 Tue>\n" +
                "* TODO Other\nDEADLINE: <2026-11-10 Tue>\n",
            repository.files[plain],
        )
    }

    @Test
    fun theAgendaFollowsTheDeadlineSettingsAtOnce() = runTest {
        val viewModel = viewModel()
        viewModel.server.load()
        advanceUntilIdle()
        fun warnedOfToday() = viewModel.agenda.index.on(today)
            .filter { it.entry.kind == AgendaKind.Deadline }.map { it.entry.title }

        assertEquals(listOf("NEXT Tax return", "Other"), warnedOfToday())

        OrgDefaults.settings = OrgSettings(skipDeadlinePrewarningIfScheduled = true)
        viewModel.orgSettingsChanged()
        advanceUntilIdle()
        assertEquals(listOf("Other"), warnedOfToday(), "the scheduled one waits for its dates")

        OrgDefaults.settings = OrgSettings(deadlineWarningDays = 3)
        viewModel.orgSettingsChanged()
        advanceUntilIdle()
        assertEquals(emptyList(), warnedOfToday(), "eight days off, with three of warning")
        assertEquals(2, viewModel.agenda.index.on(LocalDate(2026, 11, 7)).size)
    }

    // --- Kept on the device ---

    @Test
    fun theyAreKeptAndReadBack() {
        val repo = InMemorySettingsRepository()
        assertEquals(OrgSettings(), repo.getOrgSettings(), "Org's own until set")
        val settings = OrgSettings("TODO NEXT | DONE", LogKind.Note, 7, true)
        repo.setOrgSettings(settings)
        assertEquals(settings, repo.getOrgSettings())
        assertEquals(setOf("TODO", "NEXT"), repo.getOrgSettings().keywords.todo)
    }

    /** What is in force is always something Org could mean, whatever was stored. */
    @Test
    fun whatCannotBeReadIsOrgsOwn() {
        assertEquals(OrgSettings(), decodeOrgSettings(null))
        assertEquals(OrgSettings(), decodeOrgSettings("not json"))
        val odd = encodeOrgSettings(OrgSettings(todoKeywords = "todo | done", logDone = LogKind.Time, deadlineWarningDays = -4))
        assertEquals(OrgSettings(logDone = LogKind.Time), decodeOrgSettings(odd))
    }
}

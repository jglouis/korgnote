package com.korgnote.app.viewmodel

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSettings
import com.korgnote.common.org.orgElements
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.test.*

/**
 * Editing and adding elements is a small state machine over the document text, and getting it wrong
 * silently loses what the user typed — so it is covered here rather than left to manual testing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ElementEditingTest {

    private val path = "notes.org"

    private val initialText = """
        #+TITLE: Notes

        * TODO First task
        Body of the first task.

        * TODO Second task
    """.trimIndent() + "\n"

    private lateinit var repository: FakeSyncApi
    private lateinit var viewModel: NotesViewModel

    @BeforeTest
    fun setUp() {
        val main = UnconfinedTestDispatcher()
        Dispatchers.setMain(main)
        repository = FakeSyncApi(mutableMapOf(path to initialText))
        val store = DocumentStore(InMemoryReplicaStorage())
        // Not the real background dispatcher: work left running on it comes back to the main
        // dispatcher of whichever test is on by then, and fails that one.
        viewModel = NotesViewModel(SyncEngine(store, repository), store, now = { LocalDateTime(2026, 10, 24, 14, 5) }, background = main)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        OrgDefaults.settings = OrgSettings()
    }

    private suspend fun openFile() {
        viewModel.server.load()
        viewModel.onFileSelected(path)
    }

    @Test
    fun addingAHeadingAtTheEndSavesIt() = runTest {
        openFile()

        viewModel.editor.addAtEnd()
        viewModel.editor.onDraftChanged("* TODO Buy milk\n")
        viewModel.editor.commit()

        assertTrue(viewModel.note.content.endsWith("* TODO Buy milk\n"), viewModel.note.content)
        assertEquals(initialText + "* TODO Buy milk\n", viewModel.note.content)
        assertEquals(viewModel.note.content, repository.saves.last().second)
        assertNull(viewModel.editor.editingIndex)
    }

    @Test
    fun enterAtTheEndOfAListItemStartsTheNext() = runTest {
        openFile()
        viewModel.editor.addAtEnd()
        val typed = "* Shopping\n- milk"
        viewModel.editor.onDraftChanged(TextFieldValue(typed, TextRange(typed.length)))

        viewModel.editor.onDraftChanged(TextFieldValue("$typed\n", TextRange(typed.length + 1)))

        assertEquals("* Shopping\n- milk\n- ", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft.length, viewModel.editor.draftValue.selection.start)
    }

    @Test
    fun addingAHeadingAfterAnElementSavesItInPlace() = runTest {
        openFile()
        val firstTask = 1 // preamble, first task, second task

        viewModel.editor.addAfter(firstTask)
        viewModel.editor.onDraftChanged("* TODO Inserted\n")
        viewModel.editor.commit()

        assertEquals(
            initialText.replace("\n* TODO Second task", "\n* TODO Inserted\n* TODO Second task"),
            viewModel.note.content,
        )
        assertEquals(viewModel.note.content, repository.saves.last().second)
    }

    @Test
    fun cancellingAnAddedHeadingRemovesItAgain() = runTest {
        openFile()

        viewModel.editor.addAtEnd()
        viewModel.editor.onDraftChanged("* TODO Never mind\n")
        viewModel.editor.cancel()

        assertEquals(initialText, viewModel.note.content)
        assertTrue(repository.saves.isEmpty(), "cancelling must not write anything")
        assertNull(viewModel.editor.editingIndex)
    }

    @Test
    fun editingAnExistingElementSavesOnlyThatElement() = runTest {
        openFile()

        viewModel.editor.beginEdit(1)
        viewModel.editor.onDraftChanged("* TODO First task\nRewritten body.\n\n")
        viewModel.editor.commit()

        assertEquals(
            initialText.replace("Body of the first task.", "Rewritten body."),
            viewModel.note.content,
        )
        assertEquals(viewModel.note.content, repository.saves.last().second)
    }

    /** auto-fill-mode: what was typed is filled as it is saved, and the rest of the element is not. */
    @Test
    fun aSavedEditIsFilledWhenSettingsAskForIt() = runTest {
        OrgDefaults.settings = OrgSettings(autoFill = true, fillColumn = 20)
        openFile()

        viewModel.editor.beginEdit(1)
        viewModel.editor.onDraftChanged(viewModel.editor.draft.trimEnd() + " It runs on.\n\nA new paragraph typed on the phone.\n\n")
        viewModel.editor.commit()

        // The changed paragraph is filled whole, and the new one too.
        assertEquals(
            initialText.replace(
                "Body of the first task.\n",
                "Body of the first\ntask. It runs on.\n\nA new paragraph\ntyped on the phone.\n",
            ),
            viewModel.note.content,
        )
    }

    @Test
    fun cancellingAnExistingElementLeavesTheDocumentAlone() = runTest {
        openFile()

        viewModel.editor.beginEdit(1)
        viewModel.editor.onDraftChanged("* TODO First task\nDiscarded.\n")
        viewModel.editor.cancel()

        assertEquals(initialText, viewModel.note.content)
        assertTrue(repository.saves.isEmpty())
    }

    @Test
    fun theCaretStartsAfterTheStarsOfANewHeading() = runTest {
        openFile()

        viewModel.editor.addAtEnd()

        assertEquals("* \n", viewModel.editor.draft)
        assertEquals(2, viewModel.editor.draftValue.selection.start)
    }

    @Test
    fun addingTwoHeadingsInARowKeepsBoth() = runTest {
        openFile()

        viewModel.editor.addAtEnd()
        viewModel.editor.onDraftChanged("* TODO One\n")
        viewModel.editor.commit()

        viewModel.editor.addAtEnd()
        viewModel.editor.onDraftChanged("* TODO Two\n")
        viewModel.editor.commit()

        assertEquals(initialText + "* TODO One\n* TODO Two\n", viewModel.note.content)
    }

    // --- Every way of adding a heading (T24 moved them; none may be lost) ---

    private val projectText = """
        * Project
        Project body.
        ** Step one
        ** Step two
        * Other
    """.trimIndent() + "\n"

    private suspend fun openProject() {
        repository.files["project.org"] = projectText
        viewModel.server.load()
        viewModel.onFileSelected("project.org")
    }

    @Test
    fun addingBelowAHeadingGoesAfterItsWholeSubtree() = runTest {
        openProject()

        viewModel.editor.addAfter(0) // Project
        viewModel.editor.onDraftChanged("* Sibling\n")
        viewModel.editor.commit()

        assertEquals(
            projectText.replace("* Other", "* Sibling\n* Other"),
            viewModel.note.content,
            "a sibling inserted before the steps would have taken them over",
        )
    }

    @Test
    fun addingASubheadingMakesAFirstChild() = runTest {
        openProject()

        viewModel.editor.addSubheading(0)
        assertEquals("** \n", viewModel.editor.draft)
        viewModel.editor.onDraftChanged("** Step zero\n")
        viewModel.editor.commit()

        assertEquals(
            projectText.replace("** Step one", "** Step zero\n** Step one"),
            viewModel.note.content,
        )
    }

    @Test
    fun addingBelowThePreambleMakesTheFirstHeading() = runTest {
        openFile()

        viewModel.editor.addAfter(0)
        viewModel.editor.onDraftChanged("* TODO Zeroth task\n")
        viewModel.editor.commit()

        assertEquals(
            initialText.replace("\n* TODO First task", "\n* TODO Zeroth task\n* TODO First task"),
            viewModel.note.content,
        )
    }

    @Test
    fun typingAHeadingLineInADraftAddsAHeadingOnSave() = runTest {
        openFile()

        viewModel.editor.beginEdit(1)
        viewModel.editor.onDraftChanged("* TODO First task\nBody of the first task.\n* TODO Typed\n\n")
        viewModel.editor.commit()

        assertEquals(
            listOf("TODO First task", "TODO Typed", "TODO Second task"),
            viewModel.note.content.let { text -> text.orgElements().drop(1).map { it.title } },
        )
    }

    @Test
    fun discardingASubheadingRemovesIt() = runTest {
        openProject()

        viewModel.editor.addSubheading(0)
        viewModel.editor.cancel()

        assertEquals(projectText, viewModel.note.content)
    }

    // --- Deleting a heading ---

    @Test
    fun deletingAHeadingRemovesItsSubtreeAndSaves() = runTest {
        openProject()

        assertTrue(viewModel.editor.deleteSection(0))

        assertEquals("* Other\n", viewModel.note.content)
        assertEquals("* Other\n", repository.files["project.org"], "pushed like any edit")
    }

    @Test
    fun deletingASubheadingLeavesItsParentAndSiblings() = runTest {
        openProject()

        viewModel.editor.deleteSection(1) // Step one

        assertEquals(projectText.replace("** Step one\n", ""), viewModel.note.content)
    }

    @Test
    fun deletingIsRefusedWhileAnElementIsBeingEdited() = runTest {
        openProject()
        viewModel.editor.beginEdit(3)

        assertFalse(viewModel.editor.deleteSection(1))

        assertEquals(projectText, viewModel.note.content)
        assertEquals(3, viewModel.editor.editingIndex, "the draft is left alone")
    }

    @Test
    fun thePreambleCannotBeDeleted() = runTest {
        openFile()

        assertFalse(viewModel.editor.deleteSection(0))
        assertEquals(initialText, viewModel.note.content)
        assertTrue(repository.saves.isEmpty())
    }

    // --- Moving, promoting and demoting a heading ---
    // Elements of projectText: Project, Step one, Step two, Other.

    @Test
    fun movingAHeadingDownTakesItsSubtreePastTheNextSibling() = runTest {
        openProject()

        assertTrue(viewModel.editor.moveSection(0, up = false))

        assertEquals("* Other\n* Project\nProject body.\n** Step one\n** Step two\n", viewModel.note.content)
        assertEquals(viewModel.note.content, repository.files["project.org"], "pushed like any edit")
        assertEquals(1, viewModel.note.revealElementIndex, "kept in sight where it went")
    }

    @Test
    fun movingASubheadingUpStaysUnderItsParent() = runTest {
        openProject()

        assertTrue(viewModel.editor.moveSection(2, up = true))
        assertEquals(projectText.replace("** Step one\n** Step two", "** Step two\n** Step one"), viewModel.note.content)

        assertFalse(viewModel.editor.moveSection(1, up = true), "the first child has no sibling above")
        assertFalse(viewModel.editor.moveSection(2, up = false), "nor the last one below")
    }

    @Test
    fun foldsGoWithAMovedSubtree() = runTest {
        openProject()
        viewModel.folds.toggle(0) // Project

        viewModel.editor.moveSection(0, up = false)

        assertEquals(setOf(1), viewModel.folds.folded)
    }

    @Test
    fun promotingAndDemotingRestarTheSubtree() = runTest {
        openProject()

        assertTrue(viewModel.editor.demoteSection(0))
        assertEquals(
            "** Project\nProject body.\n*** Step one\n*** Step two\n* Other\n",
            viewModel.note.content,
        )
        assertTrue(viewModel.editor.promoteSection(0))
        assertEquals(projectText, viewModel.note.content)
        assertFalse(viewModel.editor.promoteSection(0), "a level-1 heading has nowhere to go")
    }

    @Test
    fun aFoldSurvivesItsHeadingBeingDemoted() = runTest {
        openProject()
        viewModel.folds.toggle(0)

        viewModel.editor.demoteSection(0)

        assertEquals(setOf(0), viewModel.folds.folded, "the heading line changed, the fold did not")
    }

    @Test
    fun pickingAKeywordSetsItAndSavesIt() = runTest {
        openFile()

        viewModel.stateNotes.setTodoAt(initialText.indexOf("* TODO Second"), "DONE")
        testScheduler.advanceUntilIdle()

        // No `!` or `@` on the keywords here, Org's TODO and DONE: nothing is logged, as in Org.
        assertEquals(initialText.replace("* TODO Second task\n", "* DONE Second task\n"), viewModel.note.content)
        assertEquals(viewModel.note.content, repository.saves.last().second)
    }

    /** The file's own keywords decide what counts as done, and what the entry reopens as. */
    @Test
    fun markingARepeatingTaskDoneMovesItOnAndSavesIt() = runTest {
        val habits = "#+TODO: TODO NEXT | DONE\n* NEXT Water the plants\nSCHEDULED: <2026-10-24 Sat +1w>\n"
        repository.files["habits.org"] = habits
        viewModel.server.load()
        viewModel.onFileSelected("habits.org")

        viewModel.stateNotes.setTodoAt(habits.indexOf("* NEXT"), "DONE")
        testScheduler.advanceUntilIdle()

        assertEquals(
            "#+TODO: TODO NEXT | DONE\n* TODO Water the plants\nSCHEDULED: <2026-10-31 Sat +1w>\n" +
                ":PROPERTIES:\n:LAST_REPEAT: [2026-10-24 Sat 14:05]\n:END:\n" +
                "- State \"DONE\"       from \"NEXT\"       [2026-10-24 Sat 14:05]\n",
            viewModel.note.content,
        )
        assertEquals(viewModel.note.content, repository.saves.last().second)
    }

    @Test
    fun pickingTheCurrentKeywordChangesNothing() = runTest {
        openFile()

        viewModel.stateNotes.setTodoAt(initialText.indexOf("* TODO First"), "TODO")
        testScheduler.advanceUntilIdle()

        assertEquals(initialText, viewModel.note.content)
        assertTrue(repository.saves.isEmpty(), "nothing changed, so nothing is saved")
    }

    @Test
    fun restructuringIsRefusedWhileAnElementIsBeingEdited() = runTest {
        openProject()
        viewModel.editor.beginEdit(3)

        assertFalse(viewModel.editor.moveSection(0, up = false))
        assertFalse(viewModel.editor.demoteSection(0))

        assertEquals(projectText, viewModel.note.content)
        assertEquals(3, viewModel.editor.editingIndex)
    }
}

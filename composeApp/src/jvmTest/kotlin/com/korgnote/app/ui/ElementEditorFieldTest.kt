package com.korgnote.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import com.korgnote.app.viewmodel.FakeSyncApi
import com.korgnote.app.viewmodel.NotesViewModel
import com.korgnote.common.org.edit.DraftInsert
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The element editor's field against the real view model: what is typed reaches the draft with its
 * caret, and what the view model makes of it — a list continued, something inserted by a button —
 * is what the field then shows and types into.
 */
@OptIn(ExperimentalTestApi::class)
class ElementEditorFieldTest {
    private val path = "notes.org"
    private val field = hasSetTextAction()

    private suspend fun ComposeUiTest.edit(note: String): NotesViewModel {
        val store = DocumentStore(InMemoryReplicaStorage())
        val viewModel = NotesViewModel(SyncEngine(store, FakeSyncApi(mutableMapOf(path to note))), store)
        viewModel.server.load()
        viewModel.onFileSelected(path)
        waitUntil { viewModel.note.content == note }
        viewModel.editor.beginEdit(0)
        setContent {
            MaterialTheme {
                OrgDocumentView(
                    text = viewModel.note.content,
                    editingElementIndex = viewModel.editor.editingIndex,
                    elementDraft = { viewModel.editor.draftValue },
                    onElementDraftChange = { viewModel.editor.onDraftChanged(it) },
                    onCompletionKey = { viewModel.completion.answer(it) },
                )
            }
        }
        waitForIdle()
        return viewModel
    }

    private fun ComposeUiTest.shown(): String =
        onNode(field).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    private fun ComposeUiTest.caret(): TextRange? =
        onNode(field).fetchSemanticsNode().config.getOrNull(SemanticsProperties.TextSelectionRange)

    @Test
    fun enterAtTheEndOfAnItemBeginsTheNextOne() = runComposeUiTest {
        val viewModel = edit("* Shopping\n- [ ] milk\n")
        val end = "* Shopping\n- [ ] milk".length
        onNode(field).performTextInputSelection(TextRange(end))

        onNode(field).performTextInput("\n")
        waitForIdle()
        assertEquals("* Shopping\n- [ ] milk\n- [ ] \n", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft, shown())
        assertEquals(TextRange(end + "\n- [ ] ".length), caret())

        // What is typed next goes where the caret was put, after the new item's box.
        onNode(field).performTextInput("eggs")
        waitForIdle()
        assertEquals("* Shopping\n- [ ] milk\n- [ ] eggs\n", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft, shown())
    }

    @Test
    fun theCaretAndASelectionReachTheDraft() = runComposeUiTest {
        val viewModel = edit("* Garden\nWater the fig.\n")

        onNode(field).performTextInputSelection(TextRange(2))
        waitForIdle()
        assertEquals(TextRange(2), viewModel.editor.draftValue.selection)

        onNode(field).performTextInputSelection(TextRange(2, 8))
        waitForIdle()
        assertEquals(TextRange(2, 8), viewModel.editor.draftValue.selection)

        // Typing replaces what is selected, and the caret follows what was typed.
        onNode(field).performTextInput("Orchard")
        waitForIdle()
        assertEquals("* Orchard\nWater the fig.\n", viewModel.editor.draft)
        assertEquals(TextRange(9), viewModel.editor.draftValue.selection)
        assertEquals(TextRange(9), caret())
    }

    @Test
    fun anInsertButtonWritesAtTheCaretAndTypingGoesOnFromThere() = runComposeUiTest {
        val viewModel = edit("* Garden\nSee  for the pots.\n")
        val at = "* Garden\nSee ".length
        onNode(field).performTextInputSelection(TextRange(at))
        waitForIdle()

        viewModel.completion.insert(DraftInsert.LINK)
        waitForIdle()
        assertEquals("* Garden\nSee [[ for the pots.\n", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft, shown())
        assertEquals(TextRange(at + 2), caret())

        onNode(field).performTextInput("x")
        waitForIdle()
        assertEquals("* Garden\nSee [[x for the pots.\n", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft, shown())
    }

    @Test
    fun undoTakesBackWhatWasTypedAndWhatAButtonInserted() = runComposeUiTest {
        val original = "* Garden\nSee \n"
        val viewModel = edit(original)
        onNode(field).performTextInputSelection(TextRange("* Garden\nSee ".length))
        onNode(field).performTextInput("pots")
        waitForIdle()
        viewModel.completion.insert(DraftInsert.LINK)
        waitForIdle()
        assertEquals("* Garden\nSee pots[[\n", viewModel.editor.draft)

        val undo = if (System.getProperty("os.name").startsWith("Mac")) Key.MetaLeft else Key.CtrlLeft
        onNode(field).performKeyInput { withKeyDown(undo) { pressKey(Key.Z) } }
        waitForIdle()
        assertEquals("* Garden\nSee pots\n", viewModel.editor.draft)
        assertEquals(viewModel.editor.draft, shown())

        onNode(field).performKeyInput { withKeyDown(undo) { pressKey(Key.Z) } }
        waitForIdle()
        assertEquals(original, viewModel.editor.draft)
        assertEquals(original, shown())
    }

    @Test
    fun theFieldIsDrawnInTheSyntaxColours() = runComposeUiTest {
        edit("* TODO Repot the fig\nSee [[id:7f3c][Potting notes]] on <2026-11-21 Sat>.\n")

        val image = onNode(field).captureToImage().toAwtImage()
        val drawn = buildSet { for (x in 0 until image.width) for (y in 0 until image.height) add(image.getRGB(x, y)) }
        fun has(color: Color) = color.toArgb() in drawn
        assertTrue(has(OrgColors.todo), "no keyword colour")
        assertTrue(has(OrgColors.link), "no link colour")
        assertTrue(has(OrgColors.timestamp), "no timestamp colour")
    }

    @Test
    fun plainTextIsNotColoured() = runComposeUiTest {
        edit("Just some words.\n")

        val image = onNode(field).captureToImage().toAwtImage()
        val drawn = buildSet { for (x in 0 until image.width) for (y in 0 until image.height) add(image.getRGB(x, y)) }
        assertTrue(OrgColors.todo.toArgb() !in drawn && OrgColors.link.toArgb() !in drawn)
    }
}

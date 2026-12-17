package com.korgnote.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import com.korgnote.common.org.edit.TableGrid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Typing in the cells of the table editor: each is a field of its own, showing what the table holds. */
@OptIn(ExperimentalTestApi::class)
class TableEditorCellTest {
    private var saved: TableGrid? = null

    private fun ComposeUiTest.open(vararg rows: List<String>) {
        setContent {
            MaterialTheme {
                TableEditorDialog(initial = TableGrid(rows.toList(), emptyList()), onSave = { saved = it }, onDismiss = {})
            }
        }
    }

    private fun ComposeUiTest.cell(row: Int, column: Int) = onNodeWithContentDescription("Row $row, column $column")

    private fun ComposeUiTest.textOf(row: Int, column: Int): String =
        cell(row, column).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    @Test
    fun typingGoesWhereTheCaretIsInEachCell() = runComposeUiTest {
        open(listOf("pots", "12"), listOf("grit", "3"))

        cell(1, 1).performClick()
        cell(1, 1).performTextInputSelection(TextRange(0))
        cell(1, 1).performTextInput("big ")
        cell(2, 2).performClick()
        cell(2, 2).performTextInput("0")
        cell(1, 1).performClick()
        cell(1, 1).performTextInputSelection(TextRange(4, 8))
        cell(1, 1).performTextInput("jars")
        waitForIdle()

        assertEquals("big jars", textOf(1, 1))
        assertEquals("30", textOf(2, 2))
        onNodeWithText("Save").performClick()
        assertEquals(listOf(listOf("big jars", "12"), listOf("grit", "30")), saved!!.rows)
    }

    @Test
    fun aRowInsertedAboveMovesEveryCellsTextDown() = runComposeUiTest {
        open(listOf("pots", "12"))

        cell(1, 1).performClick()
        cell(1, 1).performTextInput("!")
        onNodeWithContentDescription("Row 1 actions").performClick()
        onNodeWithText("Insert row above").performClick()
        waitForIdle()

        assertEquals("", textOf(1, 1))
        assertEquals("pots!", textOf(2, 1))
        cell(1, 1).performClick()
        cell(1, 1).performTextInput("tray")
        onNodeWithText("Save").performClick()
        assertEquals(listOf(listOf("tray", ""), listOf("pots!", "12")), saved!!.rows)
    }

    @Test
    fun aLinkInACellIsDrawnInItsColour() = runComposeUiTest {
        open(listOf("see [[id:7f3c][Potting notes]]", "plain"))

        fun colours(row: Int, column: Int): Set<Int> {
            val image = cell(row, column).captureToImage().toAwtImage()
            return buildSet { for (x in 0 until image.width) for (y in 0 until image.height) add(image.getRGB(x, y)) }
        }
        assertTrue(OrgColors.link.toArgb() in colours(1, 1))
        assertTrue(OrgColors.link.toArgb() !in colours(1, 2))
    }
}

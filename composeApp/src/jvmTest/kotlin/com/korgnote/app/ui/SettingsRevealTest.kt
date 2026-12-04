package com.korgnote.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.NotesSource
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSettings
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A section of Settings opened with a tap is scrolled into view, as much of it as the screen holds. */
@OptIn(ExperimentalTestApi::class)
class SettingsRevealTest {

    @AfterTest
    fun forgetTheDefaults() {
        OrgDefaults.settings = OrgSettings()
    }

    private fun ComposeUiTest.show() {
        setContent {
            MaterialTheme {
                SettingsScreen(repo = InMemorySettingsRepository(initialHost = "box.local"), notesSource = NotesSource.Server)
            }
        }
        waitForIdle()
    }

    /** Where all of the section is, on screen or off: bounds in the root would be clipped to it. */
    private fun ComposeUiTest.section(title: String): Rect =
        onNodeWithTag("$SETTINGS_SECTION_TAG$title", useUnmergedTree = true).fetchSemanticsNode()
            .let { Rect(it.positionInRoot, it.size.toSize()) }

    private fun ComposeUiTest.screen(): Rect = onAllNodes(isRoot())[0].fetchSemanticsNode().boundsInRoot

    @Test
    fun aSectionThatFitsIsScrolledJustEnoughToShowItsBottom() = runDesktopComposeUiTest(width = 400, height = 700) {
        show()
        // Its header just on screen, at the bottom, and the rest below once opened.
        onNodeWithText("New notes").performScrollTo()
        waitForIdle()
        val before = section("New notes")
        assertTrue(before.bottom <= screen().bottom && before.bottom > screen().bottom - 120, "header near the bottom: $before")
        onNodeWithText("New notes").performClick()
        waitForIdle()
        val after = section("New notes")
        assertTrue(after.height < screen().height, "fits: $after")
        assertTrue(abs(after.bottom - screen().bottom) <= 1f, "its bottom at the screen's: $after in ${screen()}")
    }

    @Test
    fun aSectionTallerThanTheScreenHasItsHeaderBroughtToTheTop() = runDesktopComposeUiTest(width = 400, height = 500) {
        show()
        onNodeWithText("Org Mode settings").performScrollTo()
        waitForIdle()
        onNodeWithText("Org Mode settings").performClick()
        waitForIdle()
        val after = section("Org Mode settings")
        assertTrue(after.height > screen().height, "taller: $after")
        assertEquals(screen().top, after.top, 1f)
    }

    @Test
    fun aSectionAlreadyAllOnScreenStaysWhereItIs() = runDesktopComposeUiTest(width = 400, height = 3000) {
        show()
        val before = section("Reminders")
        onNodeWithText("Reminders").performClick()
        waitForIdle()
        val after = section("Reminders")
        assertTrue(after.bottom <= screen().bottom, "all on screen: $after")
        assertEquals(before.top, after.top, 0.5f)
    }

    @Test
    fun foldingAwayDoesNotScroll() = runDesktopComposeUiTest(width = 400, height = 500) {
        show()
        onNodeWithText("Org Mode settings").performScrollTo().performClick()
        waitForIdle()
        val open = section("Org Mode settings")
        onNodeWithText("Org Mode settings").performClick()
        waitForIdle()
        assertEquals(open.top, section("Org Mode settings").top, 0.5f)
    }
}

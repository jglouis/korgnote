package com.korgnote.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlin.test.assertEquals
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The server's state as Settings writes it out, under the server's title. */
@OptIn(ExperimentalTestApi::class)
class SyncStatusTextTest {

    @Test
    fun saysWhenTheNotesLastSynced() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = null, syncing = false, lastSynced = Clock.System.now() - 5.minutes) }

        onNodeWithText("Last synced 5 min ago, at ", substring = true).assertExists()
    }

    @Test
    fun aSaveSyncingDoesNotHideTheLastSync() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = null, syncing = true, lastSynced = Clock.System.now() - 5.minutes) }

        onNodeWithText("Last synced 5 min ago", substring = true).assertExists()
    }

    @Test
    fun anUnreachableServerSaysWhyAndWhenItLastAnswered() = runComposeUiTest {
        setContent {
            SyncStatusText(unreachable = "The server did not answer.", syncing = false, lastSynced = Clock.System.now() - 5.minutes)
        }

        // The time on its own; the reason under it once asked for, not before.
        onNodeWithText("Last synced 5 min ago, at ", substring = true).assertExists()
        onNodeWithText("The server did not answer.").assertDoesNotExist()
        onNodeWithContentDescription("Why the server cannot be reached").performClick()
        onNodeWithText("The server did not answer.").assertExists()
        // And folded away again by the same button.
        onNodeWithContentDescription("Why the server cannot be reached").performClick()
        onNodeWithText("The server did not answer.").assertDoesNotExist()
    }

    @Test
    fun anUnreachableServerNeverSyncedStillSaysSo() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = "The server did not answer.", syncing = false, lastSynced = null) }

        onNodeWithText("Not synced yet.").assertExists()
        onNodeWithContentDescription("Why the server cannot be reached").performClick()
        onNodeWithText("The server did not answer.").assertExists()
    }

    /**
     * Each try at reaching the server took the reason away and brought it back, and everything
     * under it in Settings moved up and down with it.
     */
    @Test
    fun aRetryUnderWayLeavesTheReasonWhereItIs() = runComposeUiTest {
        var syncing by mutableStateOf(false)
        setContent {
            SyncStatusText(unreachable = "The server did not answer.", syncing = syncing, lastSynced = Clock.System.now() - 5.minutes)
        }
        onNodeWithContentDescription("Why the server cannot be reached").performClick()
        val line = onNodeWithText("Last synced 5 min ago", substring = true).fetchSemanticsNode().boundsInRoot
        val reason = onNodeWithText("The server did not answer.").fetchSemanticsNode().boundsInRoot

        syncing = true
        waitForIdle()

        assertEquals(line, onNodeWithText("Last synced 5 min ago", substring = true).fetchSemanticsNode().boundsInRoot)
        assertEquals(reason, onNodeWithText("The server did not answer.").fetchSemanticsNode().boundsInRoot)
    }

    /** The line is as tall with the button at its end as without: the server going away moves nothing. */
    @Test
    fun theServerGoingAwayDoesNotMoveTheLine() = runComposeUiTest {
        var unreachable by mutableStateOf<String?>(null)
        setContent {
            Column {
                SyncStatusText(unreachable = unreachable, syncing = false, lastSynced = Clock.System.now() - 5.minutes)
                Text("Below")
            }
        }
        val below = onNodeWithText("Below").fetchSemanticsNode().boundsInRoot

        unreachable = "The server did not answer."
        waitForIdle()

        assertEquals(below, onNodeWithText("Below").fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun aDayIsWrittenOutAsOne() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = null, syncing = false, lastSynced = Clock.System.now() - 1.days) }

        onNodeWithText("Last synced a day ago", substring = true).assertExists()
    }

    @Test
    fun theCloudSaysHowLongAgoInShort() = runComposeUiTest {
        var lastSynced by mutableStateOf(Clock.System.now() - 30.seconds)
        setContent { ServerStatusIcon(unreachable = null, syncing = false, lastSynced = lastSynced, onRetry = {}) }

        for ((ago, short) in listOf(30.seconds to "now", 5.minutes to "5m", 3.hours to "3h", 2.days to "2d")) {
            lastSynced = Clock.System.now() - ago
            waitForIdle()
            onNodeWithText(short).assertExists()
        }
    }

    @Test
    fun beforeTheFirstSync() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = null, syncing = false, lastSynced = null) }
        onNodeWithText("Not synced yet.").assertExists()
    }

    @Test
    fun theFirstSyncUnderWay() = runComposeUiTest {
        setContent { SyncStatusText(unreachable = null, syncing = true, lastSynced = null) }
        onNodeWithText("Syncing with the server…").assertExists()
    }
}

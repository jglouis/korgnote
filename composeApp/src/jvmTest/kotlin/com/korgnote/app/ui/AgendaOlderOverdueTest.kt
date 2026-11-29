package com.korgnote.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.korgnote.common.org.agenda.AgendaIndex
import com.korgnote.common.org.agenda.AgendaOptions
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A long backlog stands between the top of the agenda and today. What is over a week late is folded
 * under one row, and a tap lists it, or folds it again (GitHub issue: a backlog of pages to scroll).
 */
@OptIn(ExperimentalTestApi::class)
class AgendaOlderOverdueTest {
    private val today = LocalDate(2026, 9, 23)
    private val now = LocalDateTime(2026, 9, 23, 8, 0)

    private val agenda = AgendaIndex.of(
        mapOf(
            "chores.org" to """
                * TODO Call the plumber
                SCHEDULED: <2026-09-21 Mon>
                * TODO Renew the library card
                SCHEDULED: <2026-09-16 Wed>
                * TODO Sort the old photos
                SCHEDULED: <2026-09-15 Tue>
                * TODO File the 2025 taxes
                DEADLINE: <2026-05-31 Sun>
                * Dentist <2026-09-23 Wed 09:00>
            """.trimIndent(),
        ),
        AgendaOptions(today = today),
    )

    private fun ComposeUiTest.show() = setContent {
        MaterialTheme {
            CalendarScreen(Modifier.size(390.dp, 800.dp), agenda = agenda, initialMode = CalendarMode.Agenda, now = now)
        }
    }

    private fun ComposeUiTest.shown(text: String) =
        onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun howLateIsCountedFromTheDateDue() {
        val late = agenda.shownOn(today, today, showDone = false).filter { it.isCarriedOver }
            .associate { it.entry.title to it.daysLate(today) }
        assertEquals(
            mapOf("Call the plumber" to 2, "Renew the library card" to 7, "Sort the old photos" to 8, "File the 2025 taxes" to 115),
            late,
        )
    }

    @Test
    fun theWeekIsListedAndTheOlderBacklogFolded() = runComposeUiTest {
        show()
        // A week late exactly is still listed; a day more is folded.
        assertEquals(true, shown("Call the plumber"))
        assertEquals(true, shown("Renew the library card"))
        assertEquals(false, shown("Sort the old photos"))
        assertEquals(false, shown("File the 2025 taxes"))
        onNodeWithText("2 more, over 7 days late").assertExists()
        assertEquals(true, shown("Dentist"))

        onNodeWithTag("overdueOlder").performClick()
        assertEquals(true, shown("Sort the old photos"))
        assertEquals(true, shown("File the 2025 taxes"))
        onNodeWithText("Hide the 2 over 7 days late").assertExists()

        onNodeWithTag("overdueOlder").performClick()
        assertEquals(false, shown("Sort the old photos"))
    }

    @Test
    fun noRowWhenNothingIsThatLate() = runComposeUiTest {
        setContent {
            MaterialTheme {
                CalendarScreen(
                    Modifier.size(390.dp, 800.dp),
                    agenda = AgendaIndex.of(
                        mapOf("chores.org" to "* TODO Call the plumber\nSCHEDULED: <2026-09-21 Mon>\n"),
                        AgendaOptions(today = today),
                    ),
                    initialMode = CalendarMode.Agenda,
                    now = now,
                )
            }
        }
        assertEquals(true, shown("Call the plumber"))
        onNodeWithTag("overdueOlder").assertDoesNotExist()
    }
}

package com.korgnote.app.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A themed dialog's buttons wrap onto another line when they do not fit in one. In a row, the last
 * of them — the one that confirms — was squeezed to a letter's width, or to nothing, on a narrow
 * phone in a language of long words: the time step of rescheduling an entry that has a time.
 */
@OptIn(ExperimentalTestApi::class)
class ThemedDialogButtonsTest {
    @AfterTest
    fun tearDown() {
        AppThemes.chosen = AppTheme.Standard
    }

    @Test
    fun theConfirmingButtonKeepsItsWidthBesideThreeLongOnes() {
        for (theme in AppTheme.entries.filter { it != AppTheme.Standard }) {
            AppThemes.chosen = theme
            runDesktopComposeUiTest(width = 360, height = 800) {
                setContent {
                    KorgNoteTheme {
                        ThemedAlertDialog(
                            onDismissRequest = {},
                            text = { Text("…") },
                            confirmButton = { ThemedTextButton(onClick = {}) { Text("OK") } },
                            dismissButton = {
                                DismissButtons {
                                    ThemedTextButton(onClick = {}) { Text("Retour") }
                                    ThemedTextButton(onClick = {}) { Text("Sans heure") }
                                    ThemedTextButton(onClick = {}) { Text("Jusqu’à 13:00") }
                                }
                            },
                        )
                    }
                }
                waitForIdle()
                val ok = onNodeWithText("OK", useUnmergedTree = true)
                ok.assertIsDisplayed()
                val bounds = ok.getUnclippedBoundsInRoot()
                // On one line, both letters of it: squeezed, it was a letter wide and two lines tall.
                assertTrue(bounds.width > 12.dp, "$theme: OK is ${bounds.width} wide")
                assertTrue(bounds.height < 30.dp, "$theme: OK is ${bounds.height} tall")
                for (label in listOf("Retour", "Sans heure", "Jusqu’à 13:00")) {
                    val other = onNodeWithText(label, useUnmergedTree = true)
                    other.assertIsDisplayed()
                    assertTrue(other.getUnclippedBoundsInRoot().height < 30.dp, "$theme: $label is wrapped")
                }
            }
        }
    }
}

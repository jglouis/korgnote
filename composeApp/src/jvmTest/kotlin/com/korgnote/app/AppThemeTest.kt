package com.korgnote.app

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.ui.AppTheme
import com.korgnote.app.ui.AppThemes
import com.korgnote.app.ui.KorgNoteTheme
import com.korgnote.app.viewmodel.FakeSyncApi
import com.korgnote.app.viewmodel.NotesSourceChoice
import com.korgnote.app.viewmodel.NotesViewModel
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A theme chosen in Settings is kept on the device and drawn at once, the app working as before in
 * it; and putting the standard one back forgets the choice.
 */
@OptIn(ExperimentalTestApi::class)
class AppThemeTest {
    private val settings = InMemorySettingsRepository()

    @BeforeTest
    fun setUp() {
        val store = DocumentStore(InMemoryReplicaStorage())
        val api = FakeSyncApi(mutableMapOf("work.org" to "* TODO Write the report\n"))
        startKoin {
            modules(
                module {
                    single<SettingsRepository> { settings }
                    single { NotesSourceChoice(get(), DocumentStore(InMemoryReplicaStorage())) }
                    viewModel { NotesViewModel(SyncEngine(store, api), store) }
                },
            )
        }
    }

    @AfterTest
    fun tearDown() {
        // The theme in use is the process's, as it is in the app: the next test starts standard.
        AppThemes.chosen = AppTheme.Standard
        stopKoin()
    }

    @Test
    fun aThemeSavedInSettingsIsKeptAndDrawn() = runComposeUiTest {
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Write the report", substring = true).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText("Settings").performClick()
        // Folded until opened.
        onNodeWithText("Appearance").performScrollTo().performClick()
        onNodeWithText("Terminal").performScrollTo().performClick()
        onNodeWithText("Save", useUnmergedTree = true).performClick()
        waitForIdle()

        assertEquals("Terminal", settings.getTheme())
        assertEquals(AppTheme.Terminal, AppThemes.chosen)
        // The tabs are a terminal's now, once drawn again, Settings still the one open; and they
        // still switch. (The test's window is wide: these are the tabs down its side.)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("3:set*").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("3:set*").assertIsSelected()
        onNodeWithText("2:cal").performClick()
        onNodeWithText("2:cal*").assertIsSelected()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("week").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun choosingTheStandardThemeAgainForgetsTheChoice() = runComposeUiTest {
        settings.setTheme("Glass")
        AppThemes.chosen = AppTheme.Glass
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Write the report", substring = true).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText("Settings").performClick()
        // Folded until opened.
        onNodeWithText("Appearance").performScrollTo().performClick()
        onNodeWithText("Standard").performScrollTo().performClick()
        onNodeWithText("Save", useUnmergedTree = true).performClick()
        waitForIdle()

        assertNull(settings.getTheme())
        assertEquals(AppTheme.Standard, AppThemes.chosen)
    }

    /**
     * Another theme composes the content afresh, since what is highlighted is cached in the old
     * one's colours; what the screens keep with `rememberSaveable` — where a note is scrolled to,
     * the tab, a filter — comes through it, as it does through Android recreating the activity.
     * It did not: a theme saved in Settings put the open note back at its top.
     */
    @Test
    fun aChangeOfThemeKeepsWhatTheScreensRemember() = runComposeUiTest {
        var composed = 0
        setContent {
            KorgNoteTheme {
                var taps by rememberSaveable { mutableIntStateOf(0) }
                remember { composed++ }
                Text("taps $taps", Modifier.clickable { taps++ })
            }
        }
        onNodeWithText("taps 0").performClick()
        onNodeWithText("taps 1").performClick()
        onNodeWithText("taps 2").assertExists()
        assertEquals(1, composed)

        AppThemes.chosen = AppTheme.Classic
        waitForIdle()

        onNodeWithText("taps 2").assertExists()
        // Afresh all the same: what was only remembered started over.
        assertEquals(2, composed)
    }

    @Test
    fun aThemeThisVersionDoesNotKnowIsTheStandardOne() {
        assertEquals(AppTheme.Standard, AppTheme.named(null))
        assertEquals(AppTheme.Standard, AppTheme.named("Aurora"))
        assertEquals(AppTheme.Classic, AppTheme.named("Classic"))
    }
}

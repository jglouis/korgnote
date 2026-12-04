package com.korgnote.app

import androidx.compose.foundation.clickable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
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
import com.korgnote.app.ui.LocalAppTheme
import com.korgnote.app.ui.OrgColors
import com.korgnote.app.ui.OrgPalette
import com.korgnote.app.ui.SettingsForm
import com.korgnote.app.ui.ThemeMode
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        AppThemes.mode = ThemeMode.System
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
    fun lightOrDarkSavedInSettingsIsKeptAndDrawn() = runComposeUiTest {
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Write the report", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertNull(settings.getThemeMode())

        onNodeWithText("Settings").performClick()
        onNodeWithText("Appearance").performScrollTo().performClick()
        onNodeWithText("Dark").performScrollTo().performClick()
        onNodeWithText("Save", useUnmergedTree = true).performClick()
        waitForIdle()

        assertEquals("Dark", settings.getThemeMode())
        assertEquals(ThemeMode.Dark, AppThemes.mode)
        waitUntil(timeoutMillis = 5_000) { OrgColors.dark }
        // Settings is still the one open, its section too, drawn again, and shows what was saved.
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Dark").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Dark").performScrollTo().assertIsSelected()

        onNodeWithText("Light").performScrollTo().performClick()
        // "Saved" stands in the button's place for a moment after the first save.
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Save", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Save", useUnmergedTree = true).performClick()
        waitForIdle()

        assertEquals("Light", settings.getThemeMode())
        waitUntil(timeoutMillis = 5_000) { !OrgColors.dark }
    }

    /**
     * The themes were each drawn one way before there was a choice: whoever chose one then has no
     * mode stored, and keeps the look they chose. What Settings saves from then on is theirs.
     */
    @Test
    fun aThemeChosenBeforeThereWasAChoiceKeepsItsLook() {
        assertEquals(ThemeMode.System, ThemeMode.stored(null, AppTheme.Standard))
        assertEquals(ThemeMode.Dark, ThemeMode.stored(null, AppTheme.Terminal))
        assertEquals(ThemeMode.Light, ThemeMode.stored(null, AppTheme.Glass))
        assertEquals(ThemeMode.Light, ThemeMode.stored(null, AppTheme.Millennium))
        assertEquals(ThemeMode.Light, ThemeMode.stored(null, AppTheme.Classic))
        assertEquals(ThemeMode.Light, ThemeMode.stored("Light", AppTheme.Terminal))
        assertEquals(ThemeMode.System, ThemeMode.stored("System", AppTheme.Terminal))
        assertEquals(ThemeMode.Dark, ThemeMode.stored("Dusk", AppTheme.Terminal))

        settings.setTheme("Terminal")
        assertEquals(ThemeMode.Dark, SettingsForm.load(settings).themeMode)
        settings.setThemeMode("System")
        assertEquals(ThemeMode.System, SettingsForm.load(settings).themeMode)
    }

    /** Every theme has both: a dark ground under light text, a light one under dark, and each reads. */
    @Test
    fun everyThemeIsDrawnLightAndDark() = runComposeUiTest {
        var theme by mutableStateOf(AppTheme.Standard)
        var dark by mutableStateOf(false)
        val seen = mutableMapOf<Pair<AppTheme, Boolean>, ColorScheme>()
        val palettes = mutableMapOf<Pair<AppTheme, Boolean>, OrgPalette>()
        setContent {
            KorgNoteTheme(theme, dark) {
                seen[LocalAppTheme.current to OrgColors.dark] = MaterialTheme.colorScheme
                palettes[LocalAppTheme.current to OrgColors.dark] = OrgColors.palette
            }
        }
        for (each in AppTheme.entries) for (night in listOf(false, true)) {
            theme = each
            dark = night
            waitUntil(timeoutMillis = 5_000) { (each to night) in seen }
        }
        for ((look, scheme) in seen) {
            val (which, night) = look
            assertEquals(night, scheme.background.luminance() < 0.5f, "$which dark=$night: its background")
            assertEquals(night, scheme.surface.luminance() < 0.5f, "$which dark=$night: its surface")
            val pairs = mapOf(
                "text" to (scheme.onSurface to scheme.surface),
                "text on the background" to (scheme.onBackground to scheme.background),
                "muted text" to (scheme.onSurfaceVariant to scheme.surface),
                "the accent" to (scheme.primary to scheme.surface),
                "text on the accent" to (scheme.onPrimary to scheme.primary),
                "an error" to (scheme.error to scheme.surface),
            )
            for ((name, pair) in pairs) {
                val ratio = contrast(pair.first, pair.second)
                assertTrue(ratio >= 4.5f, "$which dark=$night: $name is ${pair.first.hex()} on ${pair.second.hex()}, $ratio to 1")
            }
            val palette = palettes.getValue(look)
            for ((name, color) in mapOf("TODO" to palette.todo, "a tag" to palette.tag, "a link" to palette.link, "a date" to palette.timestamp)) {
                val ratio = contrast(color, scheme.surface)
                assertTrue(ratio >= 4.5f, "$which dark=$night: $name is ${color.hex()} on ${scheme.surface.hex()}, $ratio to 1")
            }
        }
        assertEquals(AppTheme.entries.size * 2, seen.size)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.compositeOver(b).luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun Color.hex(): String = "#" + toArgb().toUInt().toString(16).padStart(8, '0').drop(2)

    /** The status bar's icons go light over whatever is dark under them: the desktop themes' title bars always are. */
    @Test
    fun theSystemBarsIconsReadOverEachTheme() {
        for (theme in AppTheme.entries) {
            assertTrue(theme.lightStatusIcons(dark = true), "$theme, dark")
            assertTrue(theme.lightNavigationIcons(dark = true), "$theme, dark")
        }
        assertFalse(AppTheme.Standard.lightStatusIcons(dark = false))
        assertFalse(AppTheme.Terminal.lightStatusIcons(dark = false))
        assertFalse(AppTheme.Glass.lightStatusIcons(dark = false))
        assertTrue(AppTheme.Millennium.lightStatusIcons(dark = false))
        assertTrue(AppTheme.Classic.lightStatusIcons(dark = false))
        assertTrue(AppTheme.Millennium.lightNavigationIcons(dark = false))
        assertFalse(AppTheme.Classic.lightNavigationIcons(dark = false))
    }

    @Test
    fun aThemeThisVersionDoesNotKnowIsTheStandardOne() {
        assertEquals(AppTheme.Standard, AppTheme.named(null))
        assertEquals(AppTheme.Standard, AppTheme.named("Aurora"))
        assertEquals(AppTheme.Classic, AppTheme.named("Classic"))
    }
}

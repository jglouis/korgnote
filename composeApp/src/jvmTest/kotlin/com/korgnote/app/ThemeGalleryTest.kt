package com.korgnote.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.korgnote.app.data.NotesSource
import com.korgnote.app.ui.KorgNoteTheme
import com.korgnote.app.ui.ThemeMode
import com.korgnote.app.ui.SettingsScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.korgnote.app.data.InMemorySettingsRepository
import com.korgnote.app.data.LastScreen
import com.korgnote.app.data.ReadingPlace
import com.korgnote.app.data.SavedSearch
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.ui.AppTheme
import com.korgnote.app.ui.AppThemes
import com.korgnote.app.ui.calendarClock
import com.korgnote.app.viewmodel.FakeSyncApi
import com.korgnote.app.viewmodel.NotesSourceChoice
import com.korgnote.app.viewmodel.NotesViewModel
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import com.korgnote.common.replica.SyncEngine
import kotlinx.datetime.LocalDateTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * Every theme's screens — the note, the calendar's agenda, week and month, the settings, and the side
 * panel of the note and of the search, a heading just jumped to from the agenda, still lit, and the
 * tags of Settings and of a search's results, buttons held down, and Settings' say on the looks — drawn
 * by the app itself at a phone's size, and saved as PNGs: to set beside the themes' designs
 * ("Korgnote Terminal Theme"), and for the README's pictures of them (`scripts/theme-screenshots.sh`).
 *
 * On the README's sample notes (`docs/screenshots/notes`), on the day they are written around, so
 * the pictures are the same whenever they are taken, and show what the README's first one shows.
 *
 * Only when asked, with the folder to save them in as `THEME_GALLERY`: there is nothing to assert,
 * and it takes a while. `THEME_GALLERY_ONLY` names the themes to draw, for a few of them, and
 * `THEME_GALLERY_SCREENS` the screens; `THEME_GALLERY_MODE` says `light` or `dark` for all of them:
 * without it each theme is drawn as its design first was, and the standard one light.
 *
 * ```
 * THEME_GALLERY=$PWD/build/themes ./gradlew :composeApp:jvmTest --tests '*ThemeGalleryTest'
 * ```
 */
@OptIn(ExperimentalTestApi::class)
class ThemeGalleryTest {
    /** The Wednesday the sample notes are written around, late in its afternoon. */
    private val now = LocalDateTime(2026, 10, 28, 17, 12)
    private val today = now.date

    /** The README's sample notes, by path. */
    private fun notes(): MutableMap<String, String> {
        // From the module's folder, where Gradle runs the tests, or from the repository's.
        val folder = listOf(File("../docs/screenshots/notes"), File("docs/screenshots/notes")).first { it.isDirectory }
        return folder.listFiles { file -> file.extension == "org" }!!.sortedBy { it.name }.associateTo(mutableMapOf()) { it.name to it.readText() }
    }

    /** Light or dark as `THEME_GALLERY_MODE` says, or else as [theme]'s design first was. */
    private fun modeFor(theme: AppTheme): ThemeMode = when (System.getenv("THEME_GALLERY_MODE")?.trim()?.lowercase()) {
        "light" -> ThemeMode.Light
        "dark" -> ThemeMode.Dark
        else -> theme.designed.takeUnless { it == ThemeMode.System } ?: ThemeMode.Light
    }

    @Test
    fun everyThemesScreens() {
        val out = System.getenv("THEME_GALLERY")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        out.mkdirs()
        val only = System.getenv("THEME_GALLERY_ONLY")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        val screens = listOf(
            "file" to LastScreen(tab = "FILE"),
            "agenda" to LastScreen("CALENDAR", "Agenda", today.toString(), today.toString()),
            "week" to LastScreen("CALENDAR", "Week", today.toString(), today.toString()),
            // The month after: the sample notes begin in this one's last week, which the next one's first row is.
            "month" to LastScreen("CALENDAR", "Month", "2026-11-01", today.toString()),
            "settings" to LastScreen(tab = "SETTINGS"),
            // The side panel: the note's, with a folder open and a note pinned, and the search's.
            "drawer" to LastScreen(tab = "FILE"),
            "searches" to LastScreen(tab = "SEARCH"),
            // A jump from the agenda to a heading inside another, while the heading is still lit.
            "landing" to LastScreen("CALENDAR", "Agenda", today.toString(), today.toString()),
            // Tags where they are met out of a note: to be given a colour in Settings, and on a search's results.
            "tags" to LastScreen(tab = "SETTINGS"),
            "hits" to LastScreen(tab = "SEARCH"),
            // Buttons held down — a toolbar's, a taskbar's, the tray's — for how each theme draws a press.
            "pressed" to LastScreen("CALENDAR", "Agenda", today.toString(), today.toString()),
            // A heading's long-press menu, on to its progress cookie's choices.
            "progress" to LastScreen(tab = "FILE"),
            // Settings' own say on the looks: light or dark, and the themes with their pictures.
            "appearance" to LastScreen(tab = "SETTINGS"),
            // The views the README has no picture of, and what opens over a note: a heading's menu, a
            // dialog and a list from it, and a heading being written. Not the capture sheet, which
            // needs a place to file what is captured.
            "day" to LastScreen("CALENDAR", "Day", today.toString(), today.toString()),
            "todos" to LastScreen("CALENDAR", "Agenda", today.toString(), today.toString()),
            "menu" to LastScreen(tab = "FILE"),
            "delete" to LastScreen(tab = "FILE"),
            "priority" to LastScreen(tab = "FILE"),
            "editing" to LastScreen(tab = "FILE"),
        )
        val onlyScreens = System.getenv("THEME_GALLERY_SCREENS")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        for (theme in AppTheme.entries) {
            if (only != null && only.none { it.equals(theme.name, ignoreCase = true) }) continue
            for ((name, screen) in screens) {
                if (onlyScreens != null && name !in onlyScreens) continue
                val settings = InMemorySettingsRepository()
                settings.setTheme(theme.name)
                settings.setThemeMode(modeFor(theme).name)
                settings.setLastScreen(screen)
                settings.setReadingPlaces(listOf(ReadingPlace("garden-shed.org", 0)))
                val shownNotes = notes()
                if (name == "drawer") {
                    // Folders for the panel to show, with nothing dated in them; only here, so the
                    // other screens are of the README's notes alone.
                    shownNotes["projects/boat.org"] = "#+title: Boat\n\n* Sand the hull\n"
                    shownNotes["projects/kitchen.org"] = "#+title: Kitchen\n\n* Measure the worktop\n"
                    shownNotes["journal/2026-10-27.org"] = "#+title: Tuesday\n\nRain all day.\n"
                    settings.setPinnedNotes(listOf("home.org"))
                }
                if (name == "landing") {
                    // A heading to land on that lies inside another, with one before it and one after.
                    shownNotes["boat.org"] = "#+title: Boat\n\n* Hull\nOut of the water until spring.\n" +
                        "** DONE Scrape the hull\n** TODO Sand the hull\nSCHEDULED: <$today>\nWith the coarse paper first.\n** TODO Paint the hull\n* Sails\n"
                }
                // One tag with a colour chosen for it, orange where its name gives it another: on these two, so the others show what a new user sees.
                if (name == "tags" || name == "hits") settings.setTagColors(mapOf("home" to 0xEF6C00))
                if (name == "searches") {
                    settings.setSavedSearches(listOf(SavedSearch("Errands", "errand TODO"), SavedSearch("plumber", "plumber")))
                }
                AppThemes.chosen = theme
                AppThemes.mode = modeFor(theme)
                val store = DocumentStore(InMemoryReplicaStorage())
                val api = FakeSyncApi(shownNotes)
                startKoin {
                    modules(
                        module {
                            single<SettingsRepository> { settings }
                            single { NotesSourceChoice(get(), DocumentStore(InMemoryReplicaStorage())) }
                            viewModel {
                                NotesViewModel(SyncEngine(store, api), store, today = { today }, now = { now }, pinnedNotes = settings::getPinnedNotes, readingPlaces = settings::getReadingPlaces, savedSearches = settings::getSavedSearches)
                            }
                        },
                    )
                }
                val systemClock = calendarClock
                calendarClock = { now }
                try {
                    runDesktopComposeUiTest(width = 390 * SCALE, height = 844 * SCALE) {
                        // Drawn twice, and the second time kept: the first is drawn while the notes are
                        // still being read, which leaves it where a moment's wait would not — the note
                        // without its name in the bar, the hours scrolled to another place. The second
                        // starts with everything read, as the app is whenever it is looked at again.
                        var pass by mutableStateOf(0)
                        setContent {
                            CompositionLocalProvider(LocalDensity provides Density(SCALE.toFloat())) { key(pass) { App() } }
                        }
                        val shown = when (name) {
                            "settings", "tags", "appearance" -> "Appearance"
                            "searches", "hits" -> "Search"
                            else -> "Level the ground"
                        }
                        fun awaitShown() = runCatching {
                            waitUntil(timeoutMillis = 8_000) {
                                onAllNodesWithText(shown, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
                            }
                        }
                        awaitShown()
                        // The note's name in the bar above it comes a moment after its text; the drawer's
                        // list of notes has it too, off the screen's edge.
                        if (name == "file") {
                            val _ = runCatching {
                                waitUntil(timeoutMillis = 5_000) {
                                    onAllNodesWithText("garden-shed.org", substring = true, useUnmergedTree = true).fetchSemanticsNodes()
                                        .any { it.boundsInRoot.left >= 0f && it.boundsInRoot.top < 70f * SCALE }
                                }
                            }
                        }
                        waitForIdle()
                        pass++
                        waitForIdle()
                        awaitShown()
                        waitForIdle()
                        if (name == "drawer") {
                            onNodeWithContentDescription("Open drawer").performClick()
                            waitForIdle()
                            onNodeWithText("projects").performClick()
                            waitForIdle()
                        }
                        if (name == "searches") {
                            onNode(hasContentDescription("Saved searches") and hasClickAction()).performClick()
                            waitForIdle()
                        }
                        if (name == "tags") {
                            onNodeWithText("File links").performScrollTo() // the section after the tags', so that theirs is all on the screen
                            waitForIdle()
                        }
                        if (name == "appearance") {
                            onNodeWithText("Appearance").performScrollTo().performClick()
                            waitForIdle()
                            onNodeWithText("Tag colours").performScrollTo() // the section after, so that this one is all on the screen
                            waitForIdle()
                        }
                        if (name == "hits") {
                            onNode(hasSetTextAction()).performTextInput("the")
                            waitForIdle()
                            val _ = runCatching {
                                waitUntil(timeoutMillis = 5_000) {
                                    onAllNodesWithText("home.org", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
                                }
                            }
                            waitForIdle()
                        }
                        if (name == "progress") {
                            onAllNodesWithText("Level the ground", substring = true)[0].performTouchInput { longClick() }
                            waitForIdle()
                            onNodeWithText("Progress…").performScrollTo().performClick()
                            waitForIdle()
                        }
                        if (name == "todos") {
                            onAllNodesWithText("TODOs", substring = true)[0].performClick()
                            waitForIdle()
                        }
                        if (name == "menu" || name == "delete" || name == "priority") {
                            onAllNodesWithText("Level the ground", substring = true)[0].performTouchInput { longClick() }
                            waitForIdle()
                            if (name == "delete") onNodeWithText("Delete heading").performScrollTo().performClick()
                            if (name == "priority") onNodeWithText("Priority…").performScrollTo().performClick()
                            waitForIdle()
                        }
                        if (name == "editing") {
                            onAllNodesWithText("Level the ground", substring = true)[0].performClick()
                            waitForIdle()
                        }
                        if (name == "landing") {
                            // By hand from here: left to itself the clock runs until nothing moves, and the light is out by then.
                            mainClock.autoAdvance = false
                            onAllNodesWithText("Sand the hull", substring = true)[0].performClick()
                            // "Scrape the hull" is in the note and not in the agenda: the note is up when it shows.
                            var frames = 0
                            while (frames++ < 400) {
                                mainClock.advanceTimeByFrame()
                                if (onAllNodesWithText("Scrape the hull", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) break
                                Thread.sleep(10)
                            }
                            mainClock.advanceTimeBy(300)
                        }
                        if (name == "pressed") {
                            // Each with a finger of its own, all down at once, and none let go.
                            // Whichever of them the theme has: a terminal's are keys, not buttons.
                            val held = listOf(
                                hasText("Today", ignoreCase = true),
                                hasText("Search"),
                                hasContentDescription("now", substring = true),
                            ).mapNotNull { onAllNodes(it and hasClickAction()).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.center }
                            onAllNodes(isRoot())[0].performTouchInput { held.forEachIndexed { finger, at -> down(finger, at) } }
                            waitForIdle()
                        }
                        val image = onAllNodes(isRoot())[0].captureToImage().toAwtImage()
                        ImageIO.write(image, "png", File(out, "${theme.name}-$name.png"))
                    }
                } finally {
                    calendarClock = systemClock
                    stopKoin()
                    AppThemes.chosen = AppTheme.Standard
                    AppThemes.mode = ThemeMode.System
                }
            }
        }
    }

    /**
     * Settings for notes kept in a folder, with the way to keep them elsewhere at the top: the app on
     * a desktop offers no folder, so the screen is drawn by itself, in each theme, as `<theme>-source.png`.
     */
    @Test
    fun everyThemesSettingsForAFolder() {
        val out = System.getenv("THEME_GALLERY")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        out.mkdirs()
        val only = System.getenv("THEME_GALLERY_ONLY")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        for (theme in AppTheme.entries) {
            if (only != null && only.none { it.equals(theme.name, ignoreCase = true) }) continue
            runDesktopComposeUiTest(width = 390 * SCALE, height = 844 * SCALE) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(SCALE.toFloat())) {
                        KorgNoteTheme(theme, dark = modeFor(theme) == ThemeMode.Dark) {
                            // As the app's own frame has it: text on the background, not the black of nothing set.
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                                SettingsScreen(
                                    InMemorySettingsRepository(),
                                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                                    notesSource = NotesSource.Folder("Notes"),
                                    onChangeNotesSource = {},
                                )
                            }
                        }
                    }
                }
                waitForIdle()
                val image = onAllNodes(isRoot())[0].captureToImage().toAwtImage()
                ImageIO.write(image, "png", File(out, "${theme.name}-source.png"))
            }
        }
    }

    private companion object {
        /** Pixels to a dp: the designs are drawn at two. */
        const val SCALE = 2
    }
}

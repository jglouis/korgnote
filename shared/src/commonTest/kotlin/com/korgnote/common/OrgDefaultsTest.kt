package com.korgnote.common

import com.korgnote.common.index.IndexPart
import com.korgnote.common.index.NoteBudgets
import com.korgnote.common.index.NoteIndex
import com.korgnote.common.index.NoteIndexFile
import com.korgnote.common.index.factsOf
import com.korgnote.common.org.KeywordLogging
import com.korgnote.common.org.LogKind
import com.korgnote.common.org.ORG_TODO_KEYWORDS
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.OrgSection
import com.korgnote.common.org.OrgSettings
import com.korgnote.common.org.OrgTodoConfig
import com.korgnote.common.org.agenda.agendaEntries
import com.korgnote.common.org.agenda.openTodos
import com.korgnote.common.org.edit.allNodes
import com.korgnote.common.org.edit.changeTodoState
import com.korgnote.common.org.edit.stateChangeLog
import com.korgnote.common.org.toOrgDocument
import com.korgnote.common.org.todoLoggingOf
import com.korgnote.common.replica.DocumentStore
import com.korgnote.common.replica.InMemoryReplicaStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What Emacs holds in its own configuration, held in Settings here: `org-todo-keywords` and
 * `org-log-done` apply to a note that says nothing itself, and never to one that does.
 */
class OrgDefaultsTest {
    private val at = LocalDateTime(2026, 11, 1, 10, 30)
    private val stamp = "[2026-11-01 Sun 10:30]"

    @AfterTest
    fun backToOrgsOwn() {
        OrgDefaults.settings = OrgSettings()
    }

    private fun changed(text: String, to: String?): String {
        val doc = text.toOrgDocument()
        return doc.changeTodoState(doc.allNodes().filterIsInstance<OrgSection>().first(), to, at).text
    }

    // --- The settings themselves ---

    @Test
    fun untouchedTheyAreWhatOrgShips() {
        val settings = OrgSettings()
        assertEquals(ORG_TODO_KEYWORDS, settings.keywords)
        assertNull(settings.logDone)
        assertEquals(14, settings.deadlineWarningDays)
        assertFalse(settings.skipDeadlinePrewarningIfScheduled)
        assertFalse(settings.logIntoDrawer)
        assertEquals(emptyList(), settings.todoLines)
    }

    @Test
    fun keywordsAreWrittenAsAfterTodoOneSequenceALine() {
        val settings = OrgSettings(todoKeywords = "TODO NEXT(n) WAIT(w@/!) | DONE CANCELLED\n\n  EVENT | FINISHED  \n")
        assertEquals(
            OrgTodoConfig(todo = setOf("TODO", "NEXT", "WAIT", "EVENT"), done = setOf("DONE", "CANCELLED", "FINISHED")),
            settings.keywords,
        )
        assertEquals(listOf("#+TODO: TODO NEXT(n) WAIT(w@/!) | DONE CANCELLED", "#+TODO: EVENT | FINISHED"), settings.todoLines)
    }

    /** Without a bar the last word is the done one, as on a `#+TODO:` line. */
    @Test
    fun aSequenceWithoutABarEndsOnItsDoneKeyword() {
        assertEquals(OrgTodoConfig(setOf("TODO", "NEXT"), setOf("DONE")), OrgSettings(todoKeywords = "TODO NEXT DONE").keywords)
    }

    /** Pasted out of a note with its `#+TODO:`, it is kept without. */
    @Test
    fun aPastedTodoLineIsTidied() {
        val tidied = OrgSettings(todoKeywords = "#+TODO: TODO NEXT | DONE\n\n#+SEQ_TODO: A | B\n").tidied()
        assertEquals("TODO NEXT | DONE\nA | B", tidied.todoKeywords)
        assertEquals(setOf("TODO", "NEXT", "A"), tidied.keywords.todo)
    }

    @Test
    fun onlyWhatOrgWouldReadCanBeKept() {
        assertTrue(OrgSettings.areTodoKeywords(""))
        assertTrue(OrgSettings.areTodoKeywords("TODO NEXT(n) WAIT(w@/!) | DONE(d!)\nEVENT | FINISHED"))
        assertTrue(OrgSettings.areTodoKeywords("#+TODO: TODO | DONE"))
        assertFalse(OrgSettings.areTodoKeywords("todo | done"), "a keyword is in capitals")
        assertFalse(OrgSettings.areTodoKeywords("TODO | DONE | GONE"), "one bar a sequence")
        assertFalse(OrgSettings.areTodoKeywords("|"), "no keyword at all")
        assertFalse(OrgSettings.areTodoKeywords("TODO, NEXT | DONE"))
    }

    // --- org-todo-keywords ---

    @Test
    fun aNoteThatDeclaresNoneIsReadWithTheDefaultKeywords() {
        val note = "* NEXT Call the bank\nSCHEDULED: <2026-11-03 Tue>\n* CANCELLED Old plan\nDEADLINE: <2026-11-04 Wed>\n* TODO Not one now\n"
        assertNull(note.toOrgDocument().allNodes().filterIsInstance<OrgSection>().first().todo, "NEXT is a word, with Org's own")

        OrgDefaults.settings = OrgSettings(todoKeywords = "NEXT WAIT | DONE CANCELLED")

        val headings = note.toOrgDocument().allNodes().filterIsInstance<OrgSection>()
        assertEquals(listOf("NEXT", "CANCELLED", null), headings.map { it.todo })
        assertEquals(listOf("Call the bank", "Old plan", "TODO Not one now"), headings.map { it.title })
        val entries = agendaEntries("a.org", note)
        assertEquals(listOf("NEXT" to false, "CANCELLED" to true), entries.map { it.todo to it.done })
        assertEquals(listOf("Call the bank"), openTodos("a.org", note).map { it.title })
        val facts = factsOf("a.org", note)
        assertEquals(setOf("NEXT", "WAIT"), facts.keywords.todo)
    }

    @Test
    fun aNoteWithItsOwnKeywordsKeepsThem() {
        OrgDefaults.settings = OrgSettings(todoKeywords = "NEXT | CANCELLED")
        val note = "#+TODO: TODO | DONE\n* NEXT Just a word\n* TODO Task\n"
        val headings = note.toOrgDocument().allNodes().filterIsInstance<OrgSection>()
        assertEquals(listOf(null, "TODO"), headings.map { it.todo })
        assertEquals(setOf("TODO"), factsOf("a.org", note).keywords.todo)
    }

    /** `WAIT(w!)` in the default keywords logs as it would on a `#+TODO:` line. */
    @Test
    fun theDefaultKeywordsLogAsTheySay() {
        OrgDefaults.settings = OrgSettings(todoKeywords = "TODO WAIT(w!) | DONE")
        assertEquals(mapOf("WAIT" to KeywordLogging(LogKind.Time, null)), todoLoggingOf("* TODO Task\n").keywords)
        assertEquals(
            "* WAIT Task\n- State \"WAIT\"       from \"TODO\"       $stamp\n",
            changed("* TODO Task\n", "WAIT"),
        )
        // A note with its own line says all there is to say about its keywords.
        assertEquals(emptyMap(), todoLoggingOf("#+TODO: TODO WAIT | DONE\n* TODO Task\n").keywords)
    }

    /** A repeating entry goes back to the first keyword of the sequence it was done in. */
    @Test
    fun aRepeatGoesBackToTheStartOfItsDefaultSequence() {
        OrgDefaults.settings = OrgSettings(todoKeywords = "TODO NEXT | DONE\nOPEN | FINISHED")
        val result = changed("#+STARTUP: nologrepeat\n* OPEN Water\nSCHEDULED: <2026-11-01 Sun +1w>\n", "FINISHED")
        assertEquals("#+STARTUP: nologrepeat\n* OPEN Water\nSCHEDULED: <2026-11-08 Sun +1w>\n", result)
        val other = changed("#+STARTUP: nologrepeat\n* NEXT Water\nSCHEDULED: <2026-11-01 Sun +1w>\n", "DONE")
        assertEquals("#+STARTUP: nologrepeat\n* TODO Water\nSCHEDULED: <2026-11-08 Sun +1w>\n", other)
    }

    // --- org-log-done ---

    @Test
    fun logDoneStampsClosedInANoteThatSaysNothing() {
        assertEquals("* DONE Task\n", changed("* TODO Task\n", "DONE"), "Org's own: nothing")

        OrgDefaults.settings = OrgSettings(logDone = LogKind.Time)

        assertEquals(LogKind.Time, todoLoggingOf("* TODO Task\n").done)
        assertEquals("* DONE Task\nCLOSED: $stamp\n", changed("* TODO Task\n", "DONE"))
        assertEquals("* TODO Task\n", changed("* DONE Task\nCLOSED: [2026-10-01 Thu 09:00]\n", "TODO"), "reopened, the stamp goes")
    }

    @Test
    fun logDoneAsANoteAsksForOne() {
        OrgDefaults.settings = OrgSettings(logDone = LogKind.Note)
        val doc = "* TODO Task\n".toOrgDocument()
        assertEquals(LogKind.Note, doc.stateChangeLog(doc.allNodes().filterIsInstance<OrgSection>().first(), "DONE"))
    }

    @Test
    fun aNotesOwnStartupWins() {
        OrgDefaults.settings = OrgSettings(logDone = LogKind.Time)
        assertNull(todoLoggingOf("#+STARTUP: nologdone\n").done)
        assertEquals("#+STARTUP: nologdone\n* DONE Task\n", changed("#+STARTUP: nologdone\n* TODO Task\n", "DONE"))
        assertEquals(LogKind.Note, todoLoggingOf("#+STARTUP: lognotedone\n").done)
    }

    // --- The kept index ---

    private class MemoryIndexFile : NoteIndexFile {
        val parts = mutableMapOf<IndexPart, List<String>>()
        override suspend fun read(part: IndexPart, line: (String) -> Unit) = parts[part].orEmpty().forEach(line)
        override suspend fun write(part: IndexPart, lines: Sequence<String>) {
            parts[part] = lines.toList()
        }
    }

    private val roomy = NoteBudgets(texts = 1L shl 30, parses = 1L shl 30, folderTexts = 1L shl 30, facts = 1L shl 30, maxNoteBytes = 1L shl 30)

    /** What was worked out under other keywords is wrong now, and is not what the app opens on. */
    @Test
    fun anIndexKeptUnderOtherKeywordsIsScannedAgain() = runTest {
        val file = MemoryIndexFile()
        val store = DocumentStore(InMemoryReplicaStorage(mapOf("a.org" to "* NEXT Call the bank\nSCHEDULED: <2026-11-03 Tue>\n")))
        NoteIndex(file, roomy).refresh(store, Dispatchers.Unconfined)

        val same = NoteIndex(file, roomy).also { it.load() }
        assertNull(same.facts.getValue("a.org").agenda.single().todo)

        OrgDefaults.settings = OrgSettings(todoKeywords = "NEXT | DONE")
        val other = NoteIndex(file, roomy)
        other.load()
        assertEquals(emptyMap(), other.facts, "nothing of the old index is taken")
        other.refresh(store, Dispatchers.Unconfined)
        assertEquals("NEXT", other.facts.getValue("a.org").agenda.single().todo)

        val reopened = NoteIndex(file, roomy).also { it.load() }
        assertEquals("NEXT", reopened.facts.getValue("a.org").agenda.single().todo, "and the new one is kept under the new keywords")
    }

    @Test
    fun forgettingEverythingHasEveryNoteScannedAgain() = runTest {
        val store = DocumentStore(InMemoryReplicaStorage(mapOf("a.org" to "* NEXT Call the bank\nSCHEDULED: <2026-11-03 Tue>\n")))
        val index = NoteIndex(MemoryIndexFile(), roomy)
        index.refresh(store, Dispatchers.Unconfined)

        OrgDefaults.settings = OrgSettings(todoKeywords = "NEXT | DONE")
        index.refresh(store, Dispatchers.Unconfined)
        assertNull(index.facts.getValue("a.org").agenda.single().todo, "its file has not moved, so it is not read")

        index.forgetAll()
        assertEquals(emptyMap(), index.facts)
        index.refresh(store, Dispatchers.Unconfined)
        assertEquals("NEXT", index.facts.getValue("a.org").agenda.single().todo)
    }

    // --- org-log-into-drawer ---

    /** The issue's case: a property drawer and no logbook; the line goes into a logbook made for it. */
    @Test
    fun logIntoDrawerMakesALogbookAfterThePropertyDrawer() {
        OrgDefaults.settings = OrgSettings(logIntoDrawer = true)
        val text = "#+TODO: TODO | DONE(!)\n* TODO Task\n:PROPERTIES:\n:ID: 1\n:END:\nBody.\n"
        assertEquals(
            "#+TODO: TODO | DONE(!)\n* DONE Task\n:PROPERTIES:\n:ID: 1\n:END:\n:LOGBOOK:\n" +
                "- State \"DONE\"       from \"TODO\"       $stamp\n:END:\nBody.\n",
            changed(text, "DONE"),
        )
    }

    @Test
    fun withoutItTheLineGoesUnderTheHeadingAsInEmacs() {
        val text = "#+TODO: TODO | DONE(!)\n* TODO Task\n:PROPERTIES:\n:ID: 1\n:END:\n"
        assertEquals(
            "#+TODO: TODO | DONE(!)\n* DONE Task\n:PROPERTIES:\n:ID: 1\n:END:\n" +
                "- State \"DONE\"       from \"TODO\"       $stamp\n",
            changed(text, "DONE"),
        )
    }

    @Test
    fun aFileSayingNologdrawerKeepsItsOwn() {
        OrgDefaults.settings = OrgSettings(logIntoDrawer = true)
        val text = "#+STARTUP: nologdrawer\n#+TODO: TODO | DONE(!)\n* TODO Task\n"
        assertEquals(
            "#+STARTUP: nologdrawer\n#+TODO: TODO | DONE(!)\n* DONE Task\n" +
                "- State \"DONE\"       from \"TODO\"       $stamp\n",
            changed(text, "DONE"),
        )
    }

    @Test
    fun aRepeatAndAClosingNoteGoIntoTheDrawerToo() {
        OrgDefaults.settings = OrgSettings(logIntoDrawer = true)
        val repeated = changed("* TODO Water\nSCHEDULED: <2026-11-01 Sun +1w>\n", "DONE")
        assertEquals(
            "* TODO Water\nSCHEDULED: <2026-11-08 Sun +1w>\n:PROPERTIES:\n:LAST_REPEAT: $stamp\n:END:\n:LOGBOOK:\n" +
                "- State \"DONE\"       from \"TODO\"       $stamp\n:END:\n",
            repeated,
        )
    }
}

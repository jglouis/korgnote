package com.korgnote.common.org

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlin.concurrent.Volatile

/** `org-deadline-warning-days` as Org ships it. */
const val ORG_DEADLINE_WARNING_DAYS = 14

/** The longest warning period Settings takes: a year ahead is as far as a warning is one. */
const val MAX_DEADLINE_WARNING_DAYS = 365

/**
 * What an Emacs user sets once, for every file, in their own configuration, and which no Org file
 * can say for itself: there is nowhere in the notes to read it from, so it is a setting here too.
 * Each is named after the Org variable it stands for and starts as Org ships it. A file that does
 * say — with `#+TODO:`, `#+STARTUP: logdone`, a `-3d` on a deadline — is read as it says.
 */
@Serializable
data class OrgSettings(
    /**
     * `org-todo-keywords`: the keywords of a note with no `#+TODO:` line of its own, one sequence a
     * line, each written as after `#+TODO:` — `TODO NEXT | DONE CANCELLED`. Blank for Org's own,
     * `TODO | DONE`.
     */
    val todoKeywords: String = "",
    /** `org-log-done`: what marking an entry done records, where the file has no `#+STARTUP:` to say. */
    val logDone: LogKind? = null,
    /** `org-deadline-warning-days`: how early a deadline with no `-3d` of its own starts to show. */
    val deadlineWarningDays: Int = ORG_DEADLINE_WARNING_DAYS,
    /**
     * `org-agenda-skip-deadline-prewarning-if-scheduled`, as `t`: an entry that is scheduled too is
     * not warned of ahead of its deadline.
     */
    val skipDeadlinePrewarningIfScheduled: Boolean = false,
    /**
     * `org-log-into-drawer`, as `t`: state changes and notes are logged in a `:LOGBOOK:` drawer,
     * made when the heading has none, where the file has no `#+STARTUP: logdrawer` or `nologdrawer`
     * and the heading no `:LOG_INTO_DRAWER:` property to say.
     */
    val logIntoDrawer: Boolean = false,
    /**
     * `auto-fill-mode`, on in Org buffers: what is written or changed in a note is filled to
     * [fillColumn] as it is saved; see [fillChangedOrgText]. Emacs' own variable, not Org's, but
     * one an Org user sets once for every file just the same.
     */
    val autoFill: Boolean = false,
    /** `fill-column`: the width [autoFill] fills to. */
    val fillColumn: Int = EMACS_FILL_COLUMN,
) {
    /** [text], replacing [before], as it is to be written: filled where [autoFill] says so. */
    fun filled(before: String, text: String): String =
        if (autoFill) fillChangedOrgText(before, text, fillColumn) else text

    /** [todoKeywords] as the `#+TODO:` lines a file would hold, for what reads those. */
    @Transient
    val todoLines: List<String> = todoKeywords.lineSequence()
        .map { it.withoutTodoPrefix().trim() }
        .filter { it.isNotEmpty() }
        .map { "#+TODO: $it" }
        .toList()

    /** The keywords a note that declares none is read with. */
    @Transient
    val keywords: OrgTodoConfig = parseTodoConfigFrom(todoLines)
        .takeUnless { it.todo.isEmpty() && it.done.isEmpty() } ?: ORG_TODO_KEYWORDS

    /** As it is kept: the keywords without the `#+TODO:` they may have been pasted with, and no blank lines. */
    fun tidied(): OrgSettings = copy(todoKeywords = todoLines.joinToString("\n") { it.removePrefix("#+TODO: ") })

    companion object {
        /**
         * Whether [text] can be kept as [todoKeywords]: every line a sequence Org would read, with a
         * keyword in it. Blank is Org's own, and fine.
         */
        fun areTodoKeywords(text: String): Boolean = text.lineSequence()
            .map { it.withoutTodoPrefix().trim() }
            .filter { it.isNotEmpty() }
            .all { line ->
                val words = line.split(' ', '\t').filter { it.isNotEmpty() }
                words.count { it == "|" } <= 1 &&
                    words.any { it != "|" } &&
                    words.all { it == "|" || OrgSyntax.todoKeywordDeclaration.matches(it) }
            }

        private fun String.withoutTodoPrefix(): String =
            OrgSyntax.todoKeywordsLine.find(this)?.groupValues?.get(1) ?: this
    }
}

/**
 * The [OrgSettings] in force, for everything that reads a note: the app sets them from Settings as
 * it starts and whenever they are saved. One place rather than a parameter to every reader, because
 * they are to the app what Emacs' variables are to Org — read by nearly everything, set by one screen.
 *
 * What was worked out from the notes under other keywords is not brought up to date by setting
 * this: whoever changes [OrgSettings.keywords] has the notes read again.
 */
object OrgDefaults {
    @Volatile
    var settings: OrgSettings = OrgSettings()
}

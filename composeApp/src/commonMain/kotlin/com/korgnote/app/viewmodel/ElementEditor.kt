package com.korgnote.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.korgnote.common.org.OrgDefaults
import com.korgnote.common.org.cutOrgSubtree
import com.korgnote.common.org.edit.continueList
import com.korgnote.common.org.edit.pastedLink
import com.korgnote.common.org.nextSibling
import com.korgnote.common.org.orgElements
import com.korgnote.common.org.previousSibling
import com.korgnote.common.org.replaceOrgElement
import com.korgnote.common.org.sliceOf
import com.korgnote.common.org.subtreeEnd
import com.korgnote.common.org.withNewOrgElement
import com.korgnote.common.org.withOrgSubtreeRefiled
import com.korgnote.common.org.withOrgSubtreeShifted
import com.korgnote.common.org.withOrgSubtreesSwapped
import com.korgnote.common.org.withoutOrgSubtree
import com.korgnote.common.sync.MergeResult
import com.korgnote.common.sync.merge
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.vm_edit_conflict
import korgnote.composeapp.generated.resources.vm_finish_editing_first
import korgnote.composeapp.generated.resources.vm_refile_left_copy
import org.jetbrains.compose.resources.getString

/**
 * Editing a single element of the open note — a heading and its own body — as a draft that is
 * spliced back in when committed.
 */
class ElementEditor(
    private val note: OpenNote,
    private val folds: Folds,
    /** Shows a message to the user. */
    private val showMessage: (String) -> Unit,
    /** Writes the open note to the replica and pushes it. */
    private val save: suspend () -> Boolean,
    /** Told whenever the draft or its caret moves; completion follows it. */
    private val draftMoved: () -> Unit,
    /** Told when an edit ends, committed or not. */
    private val editEnded: () -> Unit,
    /** Told when an edit was discarded rather than committed. */
    private val editDiscarded: () -> Unit = {},
) {
    /** Index into the open note's elements, or null when not editing one. */
    var editingIndex: Int? by mutableStateOf(null)
        private set

    /**
     * The element's text and caret as it is being edited.
     *
     * The caret lives here, not in the editor composable, because completion is a function of where
     * it is: the suggestions are computed from it and the strip that shows them is pinned to the
     * screen rather than drawn next to the field, so neither of them can reach into the field for
     * it. It also means accepting a suggestion is an ordinary state change rather than a message
     * passed down into a composable.
     */
    var draftValue by mutableStateOf(TextFieldValue(""))
        private set

    /** The element's text as it is being edited. */
    val draft: String get() = draftValue.text

    /** [draftValue] while an element is being edited, null otherwise. */
    val activeDraft: TextFieldValue? get() = draftValue.takeIf { editingIndex != null }

    /** The element's text when editing began, used to refuse a splice if the document moved. */
    private var original: String? = null

    /** An element is being edited and nothing has been typed into it yet: dropping it loses nothing. */
    val isUntouched: Boolean get() = editingIndex != null && draft == original

    /**
     * Set when editing a heading that was just inserted, so cancelling removes it again. Until then
     * the heading is on screen but not in the replica.
     */
    internal var textBeforeInsertion: String? = null
        private set

    /** Where in [textBeforeInsertion] the heading being edited was inserted. */
    private var insertedAt: Int? = null

    /**
     * The note as a sync brought it while the edit was open, or null. The screen keeps the note the
     * edit began on, so that the element does not move or vanish under the caret; [commit] makes
     * the edit on this text instead, and [cancel] shows it.
     */
    private var newer: String? = null

    /** A sync brought [text] for the note being edited: see [newer]. */
    fun noteChangedElsewhere(text: String) {
        newer = text
    }

    fun beginEdit(index: Int) {
        if (note.refused) return
        val element = note.content.orgElements().getOrNull(index) ?: return
        val text = element.sliceOf(note.content)
        textBeforeInsertion = null
        original = text
        editingIndex = index
        folds.unfoldAncestorsOf(index)
        setDraft(text, caret = text.length)
    }

    /** Adds a heading at the end of the document and opens it for editing. */
    fun addAtEnd() = insertAndEdit(note.content.length, level = 1)

    /**
     * Adds a sibling heading after [index]'s whole subtree and opens it for editing.
     *
     * After the subtree, not directly after the element: a heading inserted between a parent and its
     * children would take the children over. Below the preamble, it is the first heading.
     */
    fun addAfter(index: Int) {
        val elements = note.content.orgElements()
        val element = elements.getOrNull(index) ?: return
        val end = elements.getOrNull(elements.subtreeEnd(index) - 1)?.endExclusive ?: return
        insertAndEdit(end, level = element.level)
    }

    /**
     * Adds a child heading directly under [index]'s own body, as its first child, and opens it for
     * editing. First rather than last so that it appears next to the heading it was asked from.
     */
    fun addSubheading(index: Int) {
        val element = note.content.orgElements().getOrNull(index) ?: return
        insertAndEdit(element.endExclusive, level = element.level + 1)
    }

    private fun insertAndEdit(at: Int, level: Int) {
        if (note.refused) return
        val previousText = note.content
        val insertion = previousText.withNewOrgElement(at, level)
        val elements = insertion.text.orgElements()
        val index = elements.indexOfFirst { it.start == insertion.elementStart }
        if (index < 0) return
        val element = elements[index]

        note.content = insertion.text
        // Nothing is written to disk yet, and cancelling must not leave an empty heading behind.
        textBeforeInsertion = previousText
        insertedAt = at
        original = element.sliceOf(insertion.text)
        editingIndex = index
        folds.unfoldAncestorsOf(index)
        setDraft(original.orEmpty(), caret = insertion.caret - element.start)
    }

    fun onDraftChanged(value: TextFieldValue) {
        draftValue = continuedList(draftValue, value) ?: linkedPaste(draftValue, value) ?: value
        draftMoved()
    }

    /** [value] with a web address just pasted written as an Org link, when that is what it is. */
    private fun linkedPaste(previous: TextFieldValue, value: TextFieldValue): TextFieldValue? {
        val result = pastedLink(previous.text, previous.selection.start, previous.selection.end, value.text) ?: return null
        return TextFieldValue(result.text, TextRange(result.caret))
    }

    /** [value] with the next list item started, when it is Enter typed at the end of one. */
    private fun continuedList(previous: TextFieldValue, value: TextFieldValue): TextFieldValue? {
        if (!previous.selection.collapsed || !value.selection.collapsed) return null
        if (value.selection.start != previous.selection.start + 1) return null
        val result = continueList(previous.text, previous.selection.start, value.text) ?: return null
        return TextFieldValue(result.text, TextRange(result.caret))
    }

    /** Convenience for callers that have no caret of their own to report; it goes to the end. */
    fun onDraftChanged(newDraft: String) =
        onDraftChanged(TextFieldValue(newDraft, TextRange(newDraft.length)))

    /** An accepted completion; the caller has already decided what comes next for suggestions. */
    internal fun replaceDraft(value: TextFieldValue) {
        draftValue = value
    }

    private fun setDraft(text: String, caret: Int) {
        draftValue = TextFieldValue(text, TextRange(caret.coerceIn(0, text.length)))
        draftMoved()
    }

    fun cancel() {
        // What a sync brought meanwhile, now that nothing is open on the note; otherwise, a heading
        // inserted for this edit never made it to disk, so discarding the edit discards it too.
        (newer ?: textBeforeInsertion)?.let { note.content = it }
        // What came in is what the replica holds, and what the next change to the note is made on.
        newer?.let { note.replicaText = it }
        clear()
        editDiscarded()
    }

    /**
     * Forgets the edit without touching the document.
     *
     * Kept separate from [cancel] deliberately: committing must not run that method's undo, or
     * saving a newly added heading would restore the text from before it was inserted.
     */
    private fun clear() {
        textBeforeInsertion = null
        insertedAt = null
        newer = null
        editingIndex = null
        original = null
        draftValue = TextFieldValue("")
        editEnded()
    }

    /** Splices the draft back into the document and saves. Leaves the editor open if it cannot. */
    suspend fun commit() {
        val index = editingIndex ?: return
        val original = original ?: return
        // Filled as Emacs' auto-fill-mode would have, where Settings asks: what was typed, not the rest.
        val filled = OrgDefaults.settings.filled(original, draft)
        if (filled != draft) draftValue = TextFieldValue(filled, TextRange(filled.length))
        val content = note.content
        val element = content.orgElements().getOrNull(index)
        val edited = element?.let { content.replaceOrgElement(it, original, draft) }
        val updated = newer.let { if (edited == null || it == null) edited else rebased(edited, it) }
        if (updated == null) {
            showMessage(getString(Res.string.vm_edit_conflict))
            return
        }
        newer?.let { note.replicaText = it }
        note.content = updated
        clear()
        val _ = save()
    }

    /**
     * [edited] — the note the edit began on, with the edit made — made instead on [newer], what a
     * sync brought meanwhile; null when the two changed the same lines.
     *
     * A heading added for this edit is a whole new element, and goes into [newer] where it went in
     * the note: at the end, or before the line that followed it. Merged line by line, a heading
     * added at the end conflicted with any change to the last line. An element that still stands in
     * [newer] as it was takes the draft there, whatever moved around it. Anything else is merged as
     * a save is merged with the server, over the note before this edit touched it.
     */
    private fun rebased(edited: String, newer: String): String? {
        val before = textBeforeInsertion
        val placed = if (before != null) inserted(newer, before) else spliced(newer)
        return placed ?: (merge(before ?: note.content, edited, newer) as? MergeResult.Merged)?.text
    }

    /**
     * [newer] with the draft in place of the element being edited, when that element stands in it as
     * it was, and once only. Merged line by line, a change on the line next to it would conflict with
     * the edit, though nothing touched what is being edited. A final newline is no difference: the
     * last line of a note gains one as soon as something is added below it.
     */
    private fun spliced(newer: String): String? {
        val asItWas = original?.trimEnd('\n') ?: return null
        val element = newer.orgElements().singleOrNull { it.sliceOf(newer).trimEnd('\n') == asItWas } ?: return null
        val slice = element.sliceOf(newer)
        val replacement = if (slice.endsWith('\n') && draft.isNotEmpty() && !draft.endsWith('\n')) draft + "\n" else draft
        return newer.replaceOrgElement(element, slice, replacement)
    }

    /**
     * [newer] with the heading being added inserted where it went in [before]; null when that place
     * cannot be found again, or the note was changed here around the heading too.
     */
    private fun inserted(newer: String, before: String): String? {
        val at = insertedAt ?: return null
        // Anything else changed here while the heading was being written would be lost.
        val element = note.content.orgElements().getOrNull(editingIndex ?: return null) ?: return null
        val around = note.content.removeRange(element.start, element.endExclusive)
        if (around != before && around != before.replaceRange(at, at, "\n")) return null
        val position = if (at >= before.length) {
            newer.length
        } else {
            val following = before.substring(at).lineSequence().first()
            if (following.isBlank()) return null
            newer.lineStarts().filter { newer.startsWith(following, it) }.singleOrNull() ?: return null
        }
        val heading = if (draft.endsWith("\n")) draft else draft + "\n"
        val separator = if (position > 0 && newer[position - 1] != '\n') "\n" else ""
        return newer.replaceRange(position, position, separator + heading)
    }

    /** Where each line of this text begins. */
    private fun String.lineStarts(): List<Int> =
        listOf(0) + indices.filter { this[it] == '\n' && it + 1 < length }.map { it + 1 }

    /**
     * Deletes the heading at [index] with its body and every sub-heading, then saves.
     *
     * Refused while an element is open in the editor, as every restructuring is. Returns whether
     * anything was deleted.
     */
    suspend fun deleteSection(index: Int): Boolean = restructure { it.withoutOrgSubtree(index) }

    /**
     * Moves the heading at [index], with its subtree, above its previous sibling or below its next
     * one — `org-move-subtree-up` and `-down` — then saves. Refused where there is no sibling that
     * way: moving out of the parent is a different operation.
     */
    suspend fun moveSection(index: Int, up: Boolean): Boolean {
        val elements = note.content.orgElements()
        val first = if (up) elements.previousSibling(index) ?: return false else index
        val second = if (up) index else elements.nextSibling(index) ?: return false
        val firstSize = second - first
        val secondSize = elements.subtreeEnd(second) - second
        val moved = restructure(
            newIndexOf = { i ->
                when (i) {
                    in first until second -> i + secondSize
                    in second until second + secondSize -> i - firstSize
                    else -> i
                }
            },
        ) { it.withOrgSubtreesSwapped(first, second) }
        if (moved) note.reveal(if (up) first else first + secondSize)
        return moved
    }

    /** Makes the heading at [index] and its subtree one level shallower — `org-promote-subtree`. */
    suspend fun promoteSection(index: Int): Boolean = shiftSection(index, -1)

    /** Makes the heading at [index] and its subtree one level deeper — `org-demote-subtree`. */
    suspend fun demoteSection(index: Int): Boolean = shiftSection(index, +1)

    /**
     * Moves the heading at [index], with its subtree, under the heading of this note that starts at
     * [headingStart] — or to the end of the note with none — as `org-refile` does within a file,
     * then saves. Refused when that heading is gone or is inside the subtree.
     */
    suspend fun refileSection(index: Int, headingStart: Int?): Boolean =
        restructure { it.withOrgSubtreeRefiled(index, headingStart) }

    /**
     * Takes the heading at [index], with its subtree, out of this note once [fileElsewhere] has put
     * it in another one, then saves: the other note is written first, so a move cut short leaves
     * the heading in both places rather than in neither. Refused while an element is being edited,
     * and left alone when [fileElsewhere] declines.
     */
    suspend fun moveSectionOut(index: Int, fileElsewhere: suspend (subtree: String) -> Boolean): Boolean {
        if (editingIndex != null) {
            showMessage(getString(Res.string.vm_finish_editing_first))
            return false
        }
        val before = note.content
        val cut = before.cutOrgSubtree(index) ?: return false
        if (!fileElsewhere(cut.subtree)) return false
        // A checkbox ticked meanwhile changed the note; the heading is cut from it as it now is,
        // and only if it is still the same heading.
        val now = note.content
        val rest = if (now == before) cut.rest else now.cutOrgSubtree(index)?.takeIf { it.subtree == cut.subtree }?.rest
        if (rest == null) {
            showMessage(getString(Res.string.vm_refile_left_copy))
            return false
        }
        note.content = rest
        return save()
    }

    /** Elements keep their order when restarred, so every fold stays on its index. */
    private suspend fun shiftSection(index: Int, delta: Int): Boolean =
        restructure(newIndexOf = { it }) { it.withOrgSubtreeShifted(index, delta) }

    /**
     * Rewrites the whole note with [edit] and saves, unless it declines by returning null.
     *
     * Refused while an element is open in the editor: the draft's position would move under it.
     * Folds are keyed by heading line, which a restructuring may change; [newIndexOf], when given,
     * carries each fold to where its heading went instead.
     */
    private suspend fun restructure(newIndexOf: ((Int) -> Int)? = null, edit: (String) -> String?): Boolean {
        if (editingIndex != null) {
            showMessage(getString(Res.string.vm_finish_editing_first))
            return false
        }
        val foldedBefore = folds.folded
        note.content = edit(note.content) ?: return false
        newIndexOf?.let { folds.replaceAll(foldedBefore.map(it).toSet()) }
        val _ = save()
        return true
    }
}

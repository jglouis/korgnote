package com.korgnote.common.org.edit

import com.korgnote.common.org.OrgCheckboxItem
import com.korgnote.common.org.OrgDocument
import com.korgnote.common.org.OrgList
import com.korgnote.common.org.OrgListItem
import com.korgnote.common.org.OrgNode
import com.korgnote.common.org.OrgSection
import com.korgnote.common.org.OrgSyntax
import com.korgnote.common.org.OrgTodoConfig
import com.korgnote.common.org.property
import com.korgnote.common.org.toOrgDocument

/**
 * Org's statistics cookies, `[2/5]` and `[40%]`: how much of what is under a heading or a list item
 * is done, written in its own line and kept up to date as things are ticked off.
 *
 * On a heading, the cookie counts its direct sub-headings that carry a keyword, done against all —
 * or, when it has none of those, the checkboxes of its own body's lists. On a list item, it counts
 * the checkboxes directly under the item. Those are Org's defaults
 * (`org-hierarchical-todo-statistics` and `org-checkbox-hierarchical-statistics` both on).
 */
data class Progress(val done: Int, val total: Int) {
    /** Rounded down, as Org writes it; nothing to do counts as none done. */
    val percent: Int get() = if (total == 0) 0 else done * 100 / total
}

/** A cookie in a line: `[n/m]`, `[/]`, `[n%]` or `[%]`, with the parts as typed. */
val STATISTICS_COOKIE = OrgSyntax.statistics

/** What the cookie [match] says, or null for an empty one (`[/]`, `[%]`) that has yet to be filled. */
fun progressOf(match: MatchResult): Progress? {
    val (done, total) = match.destructured
    return when {
        match.value.endsWith("%]") -> done.toIntOrNull()?.let { Progress(it.coerceAtMost(100), 100) }
        else -> done.toIntOrNull()?.let { d -> total.toIntOrNull()?.let { t -> Progress(d, t) } }
    }
}

/** The cookie [match] rewritten to say [progress], in the form it was typed: fraction or percent. */
private fun cookieFor(match: MatchResult, progress: Progress): String =
    if (match.value.endsWith("%]")) "[${progress.percent}%]" else "[${progress.done}/${progress.total}]"

/**
 * [text] with every statistics cookie saying what is now under it, and nothing else changed: each
 * cookie is a range replacement in its own line. Text with no cookie in it is returned as is,
 * without being parsed.
 *
 * Given [before], the text this edit started from, only the cookies over what changed are brought
 * up to date. One elsewhere in the note is left as it is, even if it counts differently: it may do
 * so on purpose, kept by Emacs with other settings, and an edit is promised to leave the rest of
 * the note byte for byte as it was.
 */
fun updateStatisticsCookies(text: String, todoKeywords: OrgTodoConfig, before: String? = null): String {
    if (!STATISTICS_COOKIE.containsMatchIn(text)) return text
    val changed = before?.let { changedRegion(it, text) }
    if (before != null && changed == null) return text
    val document = text.toOrgDocument(todoKeywords)
    val edits = mutableListOf<Pair<IntRange, String>>()
    for (node in document.allNodes()) {
        // Over the change: it starts before where the change ends, and ends at or after where it
        // starts — just before, for something added at the very end of it.
        if (changed != null && (node.range.isEmpty() || node.range.first >= changed.end || node.range.last + 1 < changed.start)) {
            continue
        }
        val progress = when (node) {
            is OrgSection -> headingProgress(node, todoKeywords)
            is OrgCheckboxItem, is OrgListItem -> Progress(
                done = node.childCheckboxes().count { it.checked },
                total = node.childCheckboxes().size,
            )
            else -> continue
        }
        val line = document.firstLineOf(node) ?: continue
        val cookie = STATISTICS_COOKIE.find(text.substring(line)) ?: continue
        val replacement = cookieFor(cookie, progress)
        if (replacement != cookie.value) {
            val start = line.first + cookie.range.first
            edits += (start..(line.first + cookie.range.last)) to replacement
        }
    }
    if (edits.isEmpty()) return text
    var updated = text
    for ((range, replacement) in edits.sortedByDescending { it.first.first }) {
        updated = updated.replaceRange(range, replacement)
    }
    return updated
}

/** Where an edit changed a text: from [start] to [end], exclusive, in the text after it. */
internal data class Change(val start: Int, val end: Int)

/**
 * Where [after] differs from [before], in whole lines, or null when they are equal. Whole lines,
 * because a character-wise diff is ambiguous where lines start alike: a heading added at the end of
 * a subtree would otherwise reach into the first character of the heading after it.
 */
internal fun changedRegion(before: String, after: String): Change? {
    if (before == after) return null
    val shorter = minOf(before.length, after.length)
    var prefix = 0
    while (prefix < shorter && before[prefix] == after[prefix]) prefix++
    prefix = before.lastIndexOf('\n', prefix - 1) + 1
    var suffix = 0
    while (suffix < shorter - prefix && before[before.length - 1 - suffix] == after[after.length - 1 - suffix]) suffix++
    var end = after.length - suffix
    if (end > prefix && after[end - 1] != '\n') {
        end = after.indexOf('\n', end).let { if (it < 0) after.length else it + 1 }
    }
    return Change(prefix, end)
}
/**
 * What a heading's cookie counts: its keyworded sub-headings, else its own checkboxes — or what its
 * `:COOKIE_DATA:` property asks for, `todo` or `checkbox`, at every depth below with `recursive`.
 */
fun headingProgress(section: OrgSection, todoKeywords: OrgTodoConfig): Progress {
    val cookieData = section.property("COOKIE_DATA")?.lowercase()?.split(' ', ',')?.filter { it.isNotBlank() }.orEmpty()
    val recursive = "recursive" in cookieData

    fun keyworded(): List<OrgSection> {
        val below = if (recursive) section.subHeadings() else section.children.filterIsInstance<OrgSection>()
        return below.filter { it.todo != null && (it.todo in todoKeywords.todo || it.todo in todoKeywords.done) }
    }
    fun boxes(): List<OrgCheckboxItem> {
        val items = section.children.filterIsInstance<OrgList>().flatMap { it.children }
        return (if (recursive) items.flatMap { listOf(it) + it.nestedItems() } else items).filterIsInstance<OrgCheckboxItem>()
    }
    fun headingsDone(headings: List<OrgSection>) = Progress(headings.count { it.todo in todoKeywords.done }, headings.size)
    fun boxesTicked(boxes: List<OrgCheckboxItem>) = Progress(boxes.count { it.checked }, boxes.size)

    return when {
        "checkbox" in cookieData -> boxesTicked(boxes())
        "todo" in cookieData -> headingsDone(keyworded())
        else -> keyworded().takeIf { it.isNotEmpty() }?.let(::headingsDone) ?: boxesTicked(boxes())
    }
}

/** Every heading below this one, at any depth. */
private fun OrgSection.subHeadings(): List<OrgSection> =
    children.filterIsInstance<OrgSection>().flatMap { listOf(it) + it.subHeadings() }

/** Every list item under this one, at any depth. */
private fun OrgNode.nestedItems(): List<OrgNode> =
    children.filterIsInstance<OrgList>().flatMap { it.children }.flatMap { listOf(it) + it.nestedItems() }

/** The checkboxes of the lists directly under a list item. */
internal fun OrgNode.childCheckboxes(): List<OrgCheckboxItem> =
    children.filterIsInstance<OrgList>().flatMap { it.children }.filterIsInstance<OrgCheckboxItem>()

/** The range of [node]'s first line in the document's text, or null for a node with no source. */
private fun OrgDocument.firstLineOf(node: OrgNode): IntRange? {
    if (node.range.isEmpty()) return null
    val start = node.range.first
    if (start !in 0..text.length) return null
    val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
    return start until end
}

/** The two ways a statistics cookie says how far along a heading is: `[2/5]` or `[40%]`. */
enum class CookieStyle { Fraction, Percent }

/** How [line]'s statistics cookie is written, or null when it has none: the one Org keeps up to date. */
fun cookieStyleOf(line: String): CookieStyle? =
    STATISTICS_COOKIE.find(line)?.let { if (it.value.endsWith("%]")) CookieStyle.Percent else CookieStyle.Fraction }

/** [progress] written as a cookie of [style]. */
fun cookieText(style: CookieStyle, progress: Progress): String = when (style) {
    CookieStyle.Fraction -> "[${progress.done}/${progress.total}]"
    CookieStyle.Percent -> "[${progress.percent}%]"
}

/**
 * Gives [heading] a statistics cookie of [style], counting at once what is under it by [keywords]
 * (see [headingProgress]) — or takes its cookie away when [style] is null.
 *
 * A new cookie goes where one is typed by convention: at the end of the title, before the tags,
 * `* TODO [#A] Title [1/3]   :tag:`. One already there is rewritten in place, in the other style if
 * asked. Tags aligned with a run of spaces, or with tabs, keep ending in the same column, as far as
 * the title leaves room; tags one space away stay one space away. Nothing else in the line changes.
 */
fun OrgDocument.setStatisticsCookie(heading: OrgSection, style: CookieStyle?, keywords: OrgTodoConfig = todoKeywords): OrgDocument {
    val parts = headingPartsOf(heading) ?: return this
    // The title begins after the keyword and its spaces; those spaces belong to the segment edited,
    // so taking away a cookie that was the whole title does not leave `* TODO ` behind.
    val segmentStart = parts.todo?.let { it.last + 1 } ?: parts.afterStars
    var titleStart = segmentStart
    while (titleStart < parts.lineEnd && text[titleStart].isWhitespace()) titleStart++
    // Read as the parser reads it, so a cookie never lands inside what it takes for tags.
    val rest = text.substring(titleStart, parts.lineEnd)
    val tags = OrgSyntax.tags.find(rest)
    val titleEnd = titleStart + (tags?.range?.first ?: rest.trimEnd().length)
    val segment = text.substring(segmentStart, titleEnd)
    val existing = STATISTICS_COOKIE.find(segment)
    val cookie = style?.let { cookieText(it, headingProgress(heading, keywords)) }

    val updated = when {
        existing != null && cookie != null -> segment.replaceRange(existing.range, cookie)
        existing != null -> {
            val a = existing.range.first
            val b = existing.range.last + 1
            when {
                // Mid-title or first in it: the space after it goes with it.
                b < segment.length && segment[b] == ' ' && (a == 0 || segment[a - 1] == ' ') -> segment.removeRange(a, b + 1)
                a > 0 && segment[a - 1] == ' ' -> segment.removeRange(a - 1, b)
                else -> segment.removeRange(a, b)
            }
        }
        cookie != null -> {
            val space = if (segment.isNotEmpty() && !segment.last().isWhitespace() || segment.isEmpty() && parts.todo != null) " " else ""
            segment + space + cookie
        }
        else -> return this
    }
    if (updated == segment) return this
    if (tags == null) return replace(segmentStart until titleEnd, updated)
    val gap = tags.value.length - tags.value.trimStart().length
    // Where the tags start, as a column: Emacs lines them up with tabs when it indents with tabs,
    // and a tab is as wide as where it stands makes it.
    val lineStart = text.lastIndexOf('\n', segmentStart - 1) + 1
    val tagsAt = columnsOf(text.substring(lineStart, titleEnd + gap))
    val aligned = gap > 1 || text[titleEnd] == '\t'
    val titleEnds = columnsOf(text.substring(lineStart, segmentStart) + updated)
    val newGap = if (aligned) (tagsAt - titleEnds).coerceAtLeast(1) else 1
    return replace(segmentStart until (titleEnd + gap), updated + " ".repeat(newGap))
}

/** The column [text] ends at, from the start of its line: a tab stops at the next multiple of 8, as in Emacs. */
private fun columnsOf(text: String): Int {
    var column = 0
    for (ch in text) column = if (ch == '\t') (column / 8 + 1) * 8 else column + 1
    return column
}

package com.korgnote.common.org

/** `fill-column` as Emacs ships it. */
const val EMACS_FILL_COLUMN = 70

/** The narrowest and widest `fill-column` Settings takes: past these, filling is more harm than help. */
const val MIN_FILL_COLUMN = 20
const val MAX_FILL_COLUMN = 200

/**
 * [after] — text the app is about to write, [before] being what it replaces — with every paragraph,
 * list item and footnote that was written or changed filled to [column], as `auto-fill-mode` would
 * have left it in Emacs (`org-fill-paragraph`, `M-q`).
 *
 * Only what was touched is filled, so that a note filled to another width, or not at all, does not
 * change wholesale with one edit. Of that, only what has a line past [column] is: lines broken short
 * on purpose stay as they are. Headings, planning lines, drawers, blocks, tables, keywords, comments
 * and fixed-width lines are never filled.
 *
 * Lines after the first are indented as Emacs indents them: an item's one column past its bullet,
 * as is a paragraph further down an item; any other paragraph's as its second line is, or as its
 * only line is. Columns count a tab as 8, as Emacs does.
 *
 * Within a paragraph, a line ending in `\\` stays a line break; a link or a time stamp is never
 * broken; and a line is never broken where what follows would start something else — a heading, a
 * list item, a table — rather than carry on the paragraph. Nor after a full stop with one space
 * after it, which Emacs does not take for the end of a sentence; two spaces after one are kept. A
 * line that cannot be broken stays long.
 */
fun fillChangedOrgText(before: String, after: String, column: Int): String {
    // A line's `\r`, in a file with Windows line ends, is no part of its text: it goes back on
    // every line made of it, and a line that was not filled keeps its own.
    val rawLines = after.split('\n')
    val ends = rawLines.map { if (it.endsWith('\r')) "\r" else "" }
    val lines = rawLines.map { it.removeSuffix("\r") }
    val untouched = fillUnitsOf(before.split('\n').map { it.removeSuffix("\r") })
        .map { it.raw }.groupingBy { it }.eachCount().toMutableMap()
    val out = mutableListOf<String>()
    var next = 0
    fun keep(until: Int) {
        for (i in next until until) out.add(lines[i] + ends[i])
        next = until
    }
    for (unit in fillUnitsOf(lines)) {
        keep(unit.first)
        val raw = unit.raw
        val seen = untouched[raw] ?: 0
        val kept = when {
            seen > 0 -> {
                untouched[raw] = seen - 1
                true
            }
            unit.lines.none { it.columns() > column } -> true
            else -> false
        }
        val filled = if (kept) null else unit.filled(column)
        if (filled == null) keep(unit.end) else filled.forEach { out.add(it + ends[unit.first]) }
        next = unit.end
    }
    keep(lines.size)
    return out.joinToString("\n")
}

/** Lines [first] until [end] of the text: one paragraph, item or footnote to fill as one. */
private class FillUnit(
    val lines: List<String>,
    val first: Int,
    val end: Int,
    /** What the first line starts with that is not its text: indentation, bullet, checkbox, `[fn:1]`. */
    val lead: String,
    /** What every line after the first starts with. */
    val indent: String,
) {
    val raw: String get() = lines.joinToString("\n")

    /** The unit filled to [column]; null when that would make a line read as something else. */
    fun filled(column: Int): List<String>? {
        val text = listOf(lines[0].substring(lead.length)) + lines.drop(1).map { it.trim(' ', '\t') }
        val out = mutableListOf<String>()
        var line = StringBuilder(lead)
        var hasWord = false
        // Runs of words, each to end on a line break of its own: Org's `\\`.
        for (segment in segments(text)) {
            val pieces = piecesOf(segment)
            pieces.forEachIndexed { i, piece ->
                val gap = if (hasWord) " ".repeat(piece.gap) else ""
                val fits = (line.toString() + gap + piece.text).columns() <= column
                val wrapped = indent + piece.text + pieces.getOrNull(i + 1)?.let { " ${it.text}" }.orEmpty()
                if (hasWord && !fits && continuesParagraph(wrapped)) {
                    out.add(line.toString().trimEnd())
                    line = StringBuilder(indent)
                    hasWord = false
                }
                if (hasWord) line.append(" ".repeat(piece.gap))
                line.append(piece.text)
                hasWord = true
            }
            out.add(line.toString().trimEnd())
            line = StringBuilder(indent)
            hasWord = false
        }
        return out.takeIf { it.drop(1).all(::continuesParagraph) }
    }

    /** [text]'s lines as runs that end on a forced line break, or at the end. */
    private fun segments(text: List<String>): List<List<String>> {
        val runs = mutableListOf<MutableList<String>>(mutableListOf())
        text.forEachIndexed { i, line ->
            runs.last().add(line)
            if (FORCED_BREAK.containsMatchIn(line) && i < text.lastIndex) runs.add(mutableListOf())
        }
        return runs.filter { run -> run.any { it.isNotBlank() } }.ifEmpty { listOf(listOf("")) }
    }
}

private val FORCED_BREAK = Regex("\\\\\\\\\\s*$")

/** A link, or an active or inactive time stamp: kept on one line, spaces and all. */
private val UNBREAKABLE = Regex("\\[\\[.*?\\]\\]|<\\d{4}-\\d{2}-\\d{2}[^>\\n]*>|\\[\\d{4}-\\d{2}-\\d{2}[^\\]\\n]*\\]")

/**
 * Something a line is never broken inside of, with the spaces that come before it when it is not
 * the first on its line: one, or two after the end of a sentence.
 */
private class Piece(val gap: Int, val text: String)

/** What ends a sentence, with what may close it after: `.`, `?"`, `!)`. */
private val SENTENCE_END = Regex("[.?!][\\])\\}\"']*$")

/**
 * [lines] as the pieces to lay out again, spaced as Emacs spaces them (`sentence-end-double-space`
 * as it ships, on).
 *
 * Words are one space apart, whatever was typed between them — but two where a sentence ends and
 * two or more were typed, or where it ended its line: a full stop at the end of a line is taken for
 * the end of a sentence. A full stop with a single space after it is then not one, `e.g. this`, and
 * the line is not broken there, or the next fill would take it for one: the words either side stay
 * together, as one piece.
 */
private fun piecesOf(lines: List<String>): List<Piece> {
    val pieces = mutableListOf<Piece>()
    var last: String? = null
    for (line in lines) {
        wordsOf(line).forEachIndexed { i, (spaces, word) ->
            val before = last
            val gap = when {
                before == null -> 0
                SENTENCE_END.containsMatchIn(before) && (i == 0 || spaces >= 2) -> 2
                else -> 1
            }
            if (before != null && gap == 1 && before.endsWith('.')) {
                val held = pieces.removeAt(pieces.lastIndex)
                pieces.add(Piece(held.gap, held.text + " " + word))
            } else {
                pieces.add(Piece(gap, word))
            }
            last = word
        }
    }
    return pieces
}

/**
 * [text] split at its spaces, but not those inside a link or a time stamp: each word with how many
 * spaces come before it, a tab being one.
 */
private fun wordsOf(text: String): List<Pair<Int, String>> {
    val words = mutableListOf<Pair<Int, String>>()
    val word = StringBuilder()
    var spaces = 0
    var before = 0
    var i = 0
    while (i < text.length) {
        val held = UNBREAKABLE.matchAt(text, i)
        when {
            held != null -> {
                if (word.isEmpty()) before = spaces
                word.append(held.value)
                spaces = 0
                i = held.range.last + 1
                continue
            }
            text[i] == ' ' || text[i] == '\t' -> {
                if (word.isNotEmpty()) words.add(before to word.toString())
                word.clear()
                spaces++
            }
            else -> {
                if (word.isEmpty()) before = spaces
                word.append(text[i])
                spaces = 0
            }
        }
        i++
    }
    if (word.isNotEmpty()) words.add(before to word.toString())
    return words
}

/** The column [this] ends at, a tab stopping at the next multiple of 8 as in Emacs. */
private fun String.columns(): Int {
    var col = 0
    for (ch in this) col = if (ch == '\t') (col / 8 + 1) * 8 else col + 1
    return col
}

/** Whether [line], indented as a continuation, would still be read as text carrying on a paragraph. */
private fun continuesParagraph(line: String): Boolean = isFillable(line) && !OrgSyntax.listItem.containsMatchIn(line)

/** A line of running text: one that starts nothing else. */
private fun isFillable(line: String): Boolean =
    line.isNotBlank() &&
        !OrgSyntax.blockBegin.containsMatchIn(line) &&
        !OrgSyntax.keyword.containsMatchIn(line) &&
        !OrgSyntax.comment.containsMatchIn(line) &&
        !OrgSyntax.drawerBegin.matches(line) &&
        !OrgSyntax.drawerEnd.matches(line) &&
        !OrgSyntax.horizontalRule.matches(line) &&
        !OrgSyntax.fixedWidth.containsMatchIn(line) &&
        !OrgSyntax.footnoteDefinition.containsMatchIn(line) &&
        !line.isOrgTableLine() &&
        !OrgSyntax.heading.containsMatchIn(line) &&
        !OrgSyntax.planning.containsMatchIn(line) &&
        !LATEX_BEGIN.containsMatchIn(line)

private val DYNAMIC_BEGIN = Regex("^\\s*#\\+BEGIN:", RegexOption.IGNORE_CASE)
private val LATEX_BEGIN = Regex("^\\s*\\\\begin\\{([^}]+)\\}")

/** [this]'s indentation: the spaces and tabs it starts with, and nothing else Emacs would not indent with. */
private fun String.indentation(): String = takeWhile { it == ' ' || it == '\t' }

/**
 * How far in [this] is, as Org measures it to tell what is inside a list item: the width of its
 * indentation, where a tab is 8 wherever it stands. Not the column the text starts at, which Org
 * goes by to indent an item's lines: after a space, a tab reaches column 8 and is 9 wide. The two
 * are the same for indentation that is all spaces or all tabs.
 */
private fun String.indentWidth(): Int = indentation().sumOf { if (it == '\t') 8 else 1 }

/**
 * A list item [lines] are inside of, while they are: how far in its bullet is ([indentWidth]), and
 * the column its text starts at — Org's `org-list-item-body-column`, one past the bullet, whatever
 * spaces follow it.
 */
private class OpenItem(val bulletIndent: Int, val bodyColumn: Int)

/** The paragraphs, list items and footnotes of [lines], in order, leaving out what is never filled. */
private fun fillUnitsOf(lines: List<String>): List<FillUnit> {
    val units = mutableListOf<FillUnit>()
    var i = 0
    // While inside a block or a drawer, what ends it.
    var closing: Regex? = null
    var inDrawer = false
    // The items the line being read is inside of, innermost last; and the blank lines just read,
    // two of which end every item.
    val items = mutableListOf<OpenItem>()
    var blanks = 0

    fun unit(start: Int, minIndent: Int, lead: String, indent: (List<String>) -> String) {
        var end = start + 1
        while (end < lines.size) {
            val line = lines[end]
            if (!isFillable(line) || OrgSyntax.listItem.containsMatchIn(line)) break
            if (line.indentWidth() < minIndent) break
            end++
        }
        val taken = lines.subList(start, end)
        units.add(FillUnit(taken, start, end, lead, indent(taken)))
        i = end
    }

    while (i < lines.size) {
        val line = lines[i]
        val end = closing
        if (end != null) {
            // A heading ends a drawer left open, rather than it swallowing the rest of the note.
            if (end.containsMatchIn(line) || (inDrawer && OrgSyntax.heading.containsMatchIn(line))) {
                closing = null
                inDrawer = false
                if (!OrgSyntax.heading.containsMatchIn(line)) i++
            } else {
                i++
            }
            continue
        }
        if (line.isBlank()) {
            if (++blanks >= 2) items.clear()
            i++
            continue
        }
        blanks = 0
        // A line no further in than an item's bullet ends that item; a heading ends them all.
        val at = if (OrgSyntax.heading.containsMatchIn(line)) -1 else line.indentWidth()
        while (items.isNotEmpty() && items.last().bulletIndent >= at) items.removeAt(items.lastIndex)

        val block = OrgSyntax.blockBegin.find(line)
        val latex = LATEX_BEGIN.find(line)
        val bullet = if (OrgSyntax.heading.containsMatchIn(line)) null else OrgSyntax.listItem.find(line)
        val footnote = OrgSyntax.footnoteDefinition.find(line)
        when {
            block != null -> {
                closing = Regex("^\\s*#\\+END_${Regex.escape(block.groupValues[1])}\\b", RegexOption.IGNORE_CASE)
                i++
            }
            DYNAMIC_BEGIN.containsMatchIn(line) -> {
                closing = Regex("^\\s*#\\+END:", RegexOption.IGNORE_CASE)
                i++
            }
            latex != null -> {
                closing = Regex("\\\\end\\{${Regex.escape(latex.groupValues[1])}\\}")
                i++
            }
            OrgSyntax.drawerBegin.matches(line) && !OrgSyntax.drawerEnd.matches(line) -> {
                closing = OrgSyntax.drawerEnd
                inDrawer = true
                i++
            }
            bullet != null -> {
                val bulletIndent = line.indentWidth()
                // Org lines an item's text up one past its bullet: not after the spaces that follow
                // it, nor after its checkbox. Columns, not characters: a tab before the bullet is 8.
                val bodyColumn = line.substring(0, bullet.groupValues[1].length + bullet.groupValues[2].length).columns() + 1
                items.add(OpenItem(bulletIndent, bodyColumn))
                var textAt = bullet.range.last + 1
                textAt += line.substring(textAt).indentation().length
                // A description item's term, up to its `::`, is no part of its text, and is never
                // broken. A numbered item has no term: Org has descriptions in plain lists only,
                // and a `::` after a number is text like any other.
                if (!bullet.groupValues[2].first().isDigit()) {
                    OrgSyntax.descriptionTerm.find(line.substring(textAt))?.let { term ->
                        textAt += term.range.last + 1
                        textAt += line.substring(textAt).indentation().length
                    }
                }
                if (line.substring(textAt).isBlank()) i++
                else unit(i, bulletIndent + 1, line.substring(0, textAt)) { " ".repeat(bodyColumn) }
            }
            footnote != null -> {
                val lead = line.substring(0, footnote.range.last + 1 - footnote.groupValues[2].length)
                if (footnote.groupValues[2].isBlank()) i++
                else unit(i, 0, lead) { taken -> taken.getOrNull(1)?.indentation().orEmpty() }
            }
            isFillable(line) -> {
                val lead = line.indentation()
                val item = items.lastOrNull()
                if (item != null) {
                    // A paragraph further down an item, after a blank line: Emacs fills it to the
                    // item's text, and it ends where the item does.
                    unit(i, item.bulletIndent + 1, lead) { " ".repeat(item.bodyColumn) }
                } else {
                    unit(i, 0, lead) { taken -> taken.getOrNull(1)?.indentation() ?: lead }
                }
            }
            else -> i++
        }
    }
    return units
}

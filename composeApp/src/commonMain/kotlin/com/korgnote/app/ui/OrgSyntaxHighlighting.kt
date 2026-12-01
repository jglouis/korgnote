package com.korgnote.app.ui

import androidx.compose.ui.text.font.FontWeight
import com.korgnote.common.org.edit.STATISTICS_COOKIE
import com.korgnote.common.org.matchNear
import com.korgnote.common.org.edit.progressOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.korgnote.common.org.link.fileLinkPath
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.korgnote.common.org.OrgDocument
import com.korgnote.common.org.OrgLineState
import com.korgnote.common.org.OrgSpan
import com.korgnote.common.org.OrgSpanKind
import com.korgnote.common.org.orgEntityAt
import com.korgnote.common.org.orgScriptAt
import com.korgnote.common.org.orgSpansForLine
import com.korgnote.common.org.orgTargetAt
import com.korgnote.common.org.OrgSyntax
import com.korgnote.common.org.OrgTodoConfig
import com.korgnote.common.org.DEFAULT_TODO_KEYWORDS
import com.korgnote.common.org.parseTodoConfigFrom
import com.korgnote.common.org.srcBlockSpans
import com.korgnote.common.org.todoKeywordsOf
import io.ktor.http.encodeURLQueryComponent
import kotlinx.datetime.LocalDate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider

/**
 * Colors used by both reading mode ([OrgText]) and editing mode ([OrgSyntaxHighlightTransformation])
 * so that the two views stay visually consistent. Each has a light and a dark value, after the
 * theme.
 */
object OrgColors {
    /**
     * Whether the dark values are in use; [KorgNoteTheme] sets it before anything is drawn. Not
     * observable: the highlighting is built and cached outside composition, so a change of theme
     * composes the content afresh instead.
     *
     * Public, not internal: the JVM name of an internal member carries the module's name, and
     * Android Studio's preview, compiling some of the code itself under another, then failed to
     * find it (`NoSuchMethodError: setDark$korgnote_composeApp`) in every preview.
     */
    var dark = false

    private fun pick(light: Long, dark: Long) = Color(if (this.dark) dark else light)

    val todo: Color get() = pick(0xFF2E7D32, 0xFF81C784)
    val done: Color get() = pick(0xFF9E9E9E, 0xFF9E9E9E)
    val planning: Color get() = pick(0xFF616161, 0xFFB0B0B0)
    val keyword: Color get() = pick(0xFF9E9E9E, 0xFF9E9E9E)
    val checkbox: Color get() = pick(0xFF1565C0, 0xFF90CAF9)
    val stars: Color get() = pick(0xFFB0BEC5, 0xFF607D8B)
    val tag: Color get() = pick(0xFF7B1FA2, 0xFFCE93D8)
    val priority: Color get() = pick(0xFFC62828, 0xFFEF9A9A)
    val statistics: Color get() = pick(0xFF757575, 0xFFA0A0A0)
    val link: Color get() = pick(0xFF1565C0, 0xFF90CAF9)
    val timestamp: Color get() = pick(0xFF00796B, 0xFF80CBC4)
    val code: Color get() = pick(0xFFAD1457, 0xFFF48FB1)
    val verbatim: Color get() = pick(0xFF5D4037, 0xFFBCAAA4)
    val markup: Color get() = pick(0xFFB0BEC5, 0xFF607D8B)
    val bullet: Color get() = pick(0xFF6D4C41, 0xFFBCAAA4)
    val descriptionTerm: Color get() = pick(0xFF37474F, 0xFFB0BEC5)
    val blockDelimiter: Color get() = pick(0xFF9E9E9E, 0xFF9E9E9E)
    val blockBackground: Color get() = pick(0x1A9E9E9E, 0x1F9E9E9E)
    val drawer: Color get() = pick(0xFF9E9E9E, 0xFF9E9E9E)
    val comment: Color get() = pick(0xFF9E9E9E, 0xFF9E9E9E)
    val table: Color get() = pick(0xFF546E7A, 0xFF90A4AE)
    val tableRule: Color get() = pick(0xFFB0BEC5, 0xFF607D8B)
    val footnote: Color get() = pick(0xFF6A1B9A, 0xFFCE93D8)
    val horizontalRule: Color get() = pick(0xFFB0BEC5, 0xFF607D8B)

    // Src block tokens, after GitHub's light and dark themes
    val codeKeyword: Color get() = pick(0xFFCF222E, 0xFFFF7B72)
    val codeType: Color get() = pick(0xFF00796B, 0xFF80CBC4)
    val codeBuiltin: Color get() = pick(0xFF0550AE, 0xFF79C0FF)
    val codeFunction: Color get() = pick(0xFF8250DF, 0xFFD2A8FF)
    val codeVariable: Color get() = pick(0xFF953800, 0xFFFFA657)
    val codeConstant: Color get() = pick(0xFF0550AE, 0xFF79C0FF)
    val codeString: Color get() = pick(0xFF0A3069, 0xFFA5D6FF)
    val codeComment: Color get() = pick(0xFF6E7781, 0xFF8B949E)
    val codeTag: Color get() = pick(0xFF116329, 0xFF7EE787)
}

/** TODO keywords used when nothing better is known: Org's own, or those Settings names. */
val DefaultOrgTodoConfig: OrgTodoConfig get() = DEFAULT_TODO_KEYWORDS

/**
 * The keywords [text] declares with `#+TODO:`, or [fallback] when it declares none.
 *
 * The fallback matters more than it looks: reading mode and the element editor work on one heading
 * at a time, which never contains the file's `#+TODO:` lines, so without the file's own keywords
 * handed down as the fallback a `FINISHED` heading would not read as finished. A declaration
 * replaces the fallback rather than adding to it, as in Org and as in the calendar.
 */
fun orgTodoConfigOf(text: String, fallback: OrgTodoConfig = DefaultOrgTodoConfig): OrgTodoConfig =
    todoKeywordsOf(text, fallback)

/** As [orgTodoConfigOf] for text, from a parsed document's `#+` lines. */
fun orgTodoConfigOf(doc: OrgDocument, fallback: OrgTodoConfig = DefaultOrgTodoConfig): OrgTodoConfig =
    parseTodoConfigFrom(doc.metadata).takeUnless { it.todo.isEmpty() && it.done.isEmpty() } ?: fallback

/** Color of a TODO keyword, or null if [word] is not a known keyword. */
fun OrgTodoConfig.colorFor(word: String): Color? = when (word) {
    in done -> OrgColors.done
    in todo -> OrgColors.todo
    else -> null
}

/** True when a `:PROPERTIES:` drawer property key (as captured by [OrgSyntax.property]) is `LOCATION`. */
private fun isLocationPropertyKey(key: String) = key.trim().trim(':').equals("LOCATION", ignoreCase = true)

/** Google Maps search URL for a `LOCATION` property value, opened via the platform's [androidx.compose.ui.platform.UriHandler]. */
fun googleMapsUrl(location: String): String =
    "https://www.google.com/maps/search/?api=1&query=" + location.encodeURLQueryComponent(encodeFull = true, spaceToPlus = true)

// `\]` must stay escaped: see the note on [OrgSyntax] (JavaScript `u`-mode regexes).
/** How one emphasis marker is painted. What matches it is [OrgSyntax.emphasis]'s business. */
@Suppress("RegExpRedundantEscape")
private class EmphasisSpec(val marker: Char, val style: () -> SpanStyle)

/** What each emphasis marker looks like. The markers themselves are defined in [OrgSyntax]. */
// Styles are made when used, as the palette depends on the theme.
private val emphasisStyles: Map<Char, EmphasisSpec> = mapOf(
    '*' to EmphasisSpec('*') { SpanStyle(fontWeight = FontWeight.Bold) },
    '/' to EmphasisSpec('/') { SpanStyle(fontStyle = FontStyle.Italic) },
    '_' to EmphasisSpec('_') { SpanStyle(textDecoration = TextDecoration.Underline) },
    '+' to EmphasisSpec('+') { SpanStyle(textDecoration = TextDecoration.LineThrough) },
    '=' to EmphasisSpec('=') { SpanStyle(color = OrgColors.verbatim, fontFamily = FontFamily.Monospace) },
    '~' to EmphasisSpec('~') { SpanStyle(color = OrgColors.code, fontFamily = FontFamily.Monospace) },
)

private val linkStyle get() = SpanStyle(color = OrgColors.link, textDecoration = TextDecoration.Underline)

/**
 * Highlights the inline (intra-line) Org syntax of [text]: links, emphasis, timestamps, footnotes
 * and statistics cookies. With [viewMode] the markup characters (emphasis markers, link brackets and
 * link targets) are dropped and URL links become clickable; otherwise every character of [text] is
 * preserved so the result can be used in a [VisualTransformation].
 */
fun buildOrgInlineString(text: String, viewMode: Boolean = true): AnnotatedString =
    buildAnnotatedString { appendInline(text, viewMode) }

/** Appends [text] with inline Org syntax highlighted (see [buildOrgInlineString]). */
fun AnnotatedString.Builder.appendOrgInline(text: String, viewMode: Boolean = true) = appendInline(text, viewMode)

/**
 * Builds a highlighted version of a raw multi-line Org text. When [viewMode] is false the output has
 * exactly the same characters as [text] (only styles are added), so it can be used inside a
 * [VisualTransformation] with an identity [OffsetMapping].
 */
fun buildOrgHighlightedString(
    text: String,
    headingColor: Color,
    todoConfig: OrgTodoConfig = orgTodoConfigOf(text),
    viewMode: Boolean = false,
): AnnotatedString {
    return buildAnnotatedString {
        val state = OrgLineState()
        var lineStart = 0
        while (lineStart <= text.length) {
            val newline = text.indexOf('\n', lineStart)
            val lineEnd = if (newline == -1) text.length else newline
            val line = text.substring(lineStart, lineEnd)
            appendHighlightedLine(line, headingColor, todoConfig, viewMode, state)
            if (newline == -1) break
            append('\n')
            lineStart = newline + 1
        }
    }
}

/**
 * The body of a src block in [language], coloured token by token; plain when the language is null or
 * not one that is highlighted. The text is [body] unchanged.
 */
fun buildSrcBlockString(body: String, language: String?): AnnotatedString = buildAnnotatedString {
    append(body)
    if (language == null) return@buildAnnotatedString
    for (span in srcBlockSpans(body, language)) {
        val style = codeSpanStyle(span.kind) ?: continue
        addStyle(style, span.range.first, span.range.last + 1)
    }
}

/** Heading sizes for reading mode; the editor drops them, see [editorSpanStyle]. */
private fun headingFontSize(level: Int): TextUnit = when (level) {
    1 -> 1.3.em
    2 -> 1.15.em
    3 -> 1.05.em
    else -> TextUnit.Unspecified
}

private class OrgHighlightCache(private val headingColor: Color) {
    private var sourceText: String? = null
    private var sourceResult: AnnotatedString? = null
    private var todoConfig: OrgTodoConfig? = null
    private var lines: List<String> = emptyList()
    private var lineResults: List<AnnotatedString> = emptyList()
    private var statesBefore: List<OrgLineState> = emptyList()
    private var statesAfter: List<OrgLineState> = emptyList()

    /** Styles [text], restyling only the lines an edit changed since the previous call. */
    fun highlight(text: String, fallback: OrgTodoConfig = DefaultOrgTodoConfig): AnnotatedString {
        val config = orgTodoConfigOf(text, fallback)
        if (config == todoConfig) {
            sourceResult?.let { if (sourceText == text) return it }
        }

        val newLines = text.split('\n')
        // A changed #+TODO: configuration restyles keywords anywhere in the document, so no cached
        // line survives it.
        val oldLines = if (config == todoConfig) lines else emptyList()

        val prefix = commonPrefixLength(oldLines, newLines)
        val suffix = commonSuffixLength(oldLines, newLines, prefix)

        val results = ArrayList<AnnotatedString>(newLines.size)
        val before = ArrayList<OrgLineState>(newLines.size)
        val after = ArrayList<OrgLineState>(newLines.size)
        val state = OrgLineState()

        for (i in newLines.indices) {
            val incoming = state.copy()
            before.add(incoming)
            val oldIndex = when {
                i < prefix -> i
                i >= newLines.size - suffix -> oldLines.size - (newLines.size - i)
                else -> -1
            }
            // A line's styling depends on the state it starts in, so a matching text is only
            // reusable when that matches too.
            val reusable = oldIndex >= 0 && oldIndex < lineResults.size && statesBefore[oldIndex] == incoming
            if (reusable) {
                results.add(lineResults[oldIndex])
                state.restoreFrom(statesAfter[oldIndex])
            } else {
                results.add(
                    buildAnnotatedString {
                        appendHighlightedLine(newLines[i], headingColor, config, viewMode = false, state)
                    }
                )
            }
            after.add(state.copy())
        }

        val assembled = buildAnnotatedString {
            for (i in results.indices) {
                if (i > 0) append('\n')
                append(results[i])
            }
        }

        sourceText = text
        sourceResult = assembled
        todoConfig = config
        lines = newLines
        lineResults = results
        statesBefore = before
        statesAfter = after
        return assembled
    }
}

private fun commonPrefixLength(old: List<String>, new: List<String>): Int {
    val max = minOf(old.size, new.size)
    var i = 0
    while (i < max && old[i] == new[i]) i++
    return i
}

private fun commonSuffixLength(old: List<String>, new: List<String>, prefix: Int): Int {
    val max = minOf(old.size, new.size) - prefix
    var i = 0
    while (i < max && old[old.size - 1 - i] == new[new.size - 1 - i]) i++
    return i
}

/**
 * Appends one line, styled from the spans `shared/` produces for it.
 *
 * All the knowledge of *what* Org constructs are now lives in `orgSpansForLine`; everything here is
 * the mapping from a kind to a colour. That is D5: one grammar, and a client that only paints.
 */
private fun AnnotatedString.Builder.appendHighlightedLine(
    line: String,
    headingColor: Color,
    todoConfig: OrgTodoConfig,
    viewMode: Boolean,
    state: OrgLineState,
) {
    // Reading mode rewrites the text as well as styling it — it hides emphasis markers and link
    // targets, and turns a LOCATION property into a link — which a list of spans over the original
    // text cannot express. That renderer still walks the line itself; see docs/08-roadmap.md (T6).
    if (viewMode) {
        appendViewModeLine(line, headingColor, todoConfig, state)
        return
    }
    val spans = orgSpansForLine(line, state)
    val base = length
    append(line)
    for (span in spans) {
        val style = spanStyleFor(span, line, headingColor, todoConfig, viewMode) ?: continue
        addStyle(style, base + span.range.first, base + span.range.last + 1)
        if (span.kind == OrgSpanKind.Tag) addTagColors(line, span.range, base)
    }
}

/** Each tag in the `:a:b:` at [range] of [line] in its own colour, over the span's common one. */
private fun AnnotatedString.Builder.addTagColors(line: String, range: IntRange, base: Int) {
    for (tag in TAG_NAME.findAll(line.substring(range.first, range.last + 1))) {
        val start = base + range.first + tag.range.first
        addStyle(SpanStyle(color = TagColors.of(tag.value)), start, start + tag.value.length)
    }
}

private val TAG_NAME = Regex("[^:\\s]+")

/** The reading-mode renderer: it rewrites the line as well as styling it. */
private fun AnnotatedString.Builder.appendViewModeLine(
    line: String,
    headingColor: Color,
    todoConfig: OrgTodoConfig,
    state: OrgLineState,
) {
    val blockType = state.blockType
    if (blockType != null) {
        if (OrgSyntax.blockEnd.containsMatchIn(line)) {
            state.blockType = null
            withStyle(SpanStyle(color = OrgColors.blockDelimiter)) { append(line) }
        } else {
            appendBlockBody(line, blockType)
        }
        return
    }
    if (state.inDrawer) {
        if (OrgSyntax.drawerEnd.containsMatchIn(line)) state.inDrawer = false
        appendDrawerLine(line, viewMode = true)
        return
    }
    when {
        OrgSyntax.heading.containsMatchIn(line) -> appendHeading(line, headingColor, todoConfig, true)

        OrgSyntax.blockBegin.containsMatchIn(line) -> {
            state.blockType = OrgSyntax.blockBegin.find(line)!!.groupValues[1].lowercase()
            withStyle(SpanStyle(color = OrgColors.blockDelimiter)) { append(line) }
        }

        OrgSyntax.blockEnd.containsMatchIn(line) ->
            withStyle(SpanStyle(color = OrgColors.blockDelimiter)) { append(line) }

        OrgSyntax.keyword.containsMatchIn(line) ->
            withStyle(SpanStyle(color = OrgColors.keyword)) { append(line) }

        OrgSyntax.comment.containsMatchIn(line) ->
            withStyle(SpanStyle(color = OrgColors.comment, fontStyle = FontStyle.Italic)) { append(line) }

        OrgSyntax.drawerBegin.containsMatchIn(line) -> {
            state.inDrawer = !OrgSyntax.drawerEnd.containsMatchIn(line)
            appendDrawerLine(line, viewMode = true)
        }

        OrgSyntax.planning.containsMatchIn(line) -> appendPlanning(line, viewMode = true)

        OrgSyntax.isTableLine(line) -> appendTableLine(line, viewMode = true)

        OrgSyntax.horizontalRule.containsMatchIn(line) ->
            withStyle(SpanStyle(color = OrgColors.horizontalRule)) { append(line) }

        else -> {
            val item = OrgSyntax.listItem.find(line)
            if (item != null) appendListItem(line, item, true) else appendInline(line, true)
        }
    }
}

/**
 * The colour (and, in reading mode, the weight or size) for one classified span.
 *
 * Returning null leaves the text unstyled, which is how a heading's first word stays plain when it
 * is not one of the document's TODO keywords.
 */
private fun spanStyleFor(
    span: OrgSpan,
    line: String,
    headingColor: Color,
    todoConfig: OrgTodoConfig,
    viewMode: Boolean,
): SpanStyle? = when (span.kind) {
    OrgSpanKind.Heading -> SpanStyle(
        color = headingColor,
        fontWeight = FontWeight.Bold,
        fontSize = headingFontSize(span.nesting),
    )
    OrgSpanKind.Stars -> SpanStyle(color = OrgColors.stars)
    // Whether the heading's keyword is a TODO keyword is the document's business, not the grammar's.
    OrgSpanKind.Todo -> todoConfig.colorFor(line.substring(span.range.first, span.range.last + 1).trim())
        ?.let { SpanStyle(color = it) }
    OrgSpanKind.Done -> SpanStyle(color = OrgColors.done)
    OrgSpanKind.Priority -> SpanStyle(color = OrgColors.priority)
    OrgSpanKind.Tag -> SpanStyle(color = OrgColors.tag, fontWeight = FontWeight.Normal)
    OrgSpanKind.Planning -> SpanStyle(color = OrgColors.planning)
    OrgSpanKind.PlanningKeyword -> SpanStyle(fontWeight = FontWeight.Bold)
    OrgSpanKind.Keyword -> SpanStyle(color = OrgColors.keyword)
    OrgSpanKind.Comment -> SpanStyle(color = OrgColors.comment, fontStyle = FontStyle.Italic)
    OrgSpanKind.HorizontalRule -> SpanStyle(color = OrgColors.horizontalRule)
    OrgSpanKind.Drawer -> SpanStyle(color = OrgColors.drawer)
    OrgSpanKind.DrawerKey -> SpanStyle(fontWeight = FontWeight.Bold)
    OrgSpanKind.DrawerValue -> null
    OrgSpanKind.BlockDelimiter -> SpanStyle(color = OrgColors.blockDelimiter)
    OrgSpanKind.BlockBody -> SpanStyle(background = OrgColors.blockBackground)
    OrgSpanKind.BlockBodyMonospace ->
        SpanStyle(fontFamily = FontFamily.Monospace, background = OrgColors.blockBackground)
    OrgSpanKind.BlockBodyQuote -> SpanStyle(fontStyle = FontStyle.Italic)
    OrgSpanKind.Bullet -> SpanStyle(color = OrgColors.bullet)
    OrgSpanKind.Checkbox -> SpanStyle(color = OrgColors.checkbox, fontWeight = FontWeight.Bold)
    OrgSpanKind.DescriptionTerm -> SpanStyle(color = OrgColors.descriptionTerm, fontWeight = FontWeight.Bold)
    OrgSpanKind.TableLine -> SpanStyle(fontFamily = FontFamily.Monospace)
    OrgSpanKind.TablePipe -> SpanStyle(color = OrgColors.table)
    OrgSpanKind.TableRule -> SpanStyle(color = OrgColors.tableRule)
    OrgSpanKind.Timestamp -> SpanStyle(color = OrgColors.timestamp)
    OrgSpanKind.Footnote -> SpanStyle(color = OrgColors.footnote)
    OrgSpanKind.Statistics -> SpanStyle(color = OrgColors.statistics)
    OrgSpanKind.LinkMarkup -> null
    OrgSpanKind.LinkTarget, OrgSpanKind.LinkDescription, OrgSpanKind.Url -> linkStyle
    OrgSpanKind.Markup -> if (viewMode) null else SpanStyle(color = OrgColors.markup)
    OrgSpanKind.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
    OrgSpanKind.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
    OrgSpanKind.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
    OrgSpanKind.StrikeThrough -> SpanStyle(textDecoration = TextDecoration.LineThrough)
    OrgSpanKind.Verbatim -> SpanStyle(color = OrgColors.verbatim, fontFamily = FontFamily.Monospace)
    OrgSpanKind.Code -> SpanStyle(color = OrgColors.code, fontFamily = FontFamily.Monospace)
    OrgSpanKind.CodeKeyword, OrgSpanKind.CodeType, OrgSpanKind.CodeBuiltin, OrgSpanKind.CodeFunction,
    OrgSpanKind.CodeVariable, OrgSpanKind.CodeConstant, OrgSpanKind.CodeNumber, OrgSpanKind.CodeString,
    OrgSpanKind.CodeComment, OrgSpanKind.CodeKey, OrgSpanKind.CodeTag, OrgSpanKind.CodeMeta,
    -> codeSpanStyle(span.kind)
}

/** The colour of a token inside a src block, or null for a kind that is not one. */
private fun codeSpanStyle(kind: OrgSpanKind): SpanStyle? = when (kind) {
    OrgSpanKind.CodeKeyword -> SpanStyle(color = OrgColors.codeKeyword)
    OrgSpanKind.CodeType -> SpanStyle(color = OrgColors.codeType)
    OrgSpanKind.CodeBuiltin -> SpanStyle(color = OrgColors.codeBuiltin)
    OrgSpanKind.CodeFunction, OrgSpanKind.CodeMeta -> SpanStyle(color = OrgColors.codeFunction)
    OrgSpanKind.CodeVariable -> SpanStyle(color = OrgColors.codeVariable)
    OrgSpanKind.CodeConstant, OrgSpanKind.CodeNumber -> SpanStyle(color = OrgColors.codeConstant)
    OrgSpanKind.CodeString -> SpanStyle(color = OrgColors.codeString)
    OrgSpanKind.CodeComment -> SpanStyle(color = OrgColors.codeComment, fontStyle = FontStyle.Italic)
    OrgSpanKind.CodeKey, OrgSpanKind.CodeTag -> SpanStyle(color = OrgColors.codeTag)
    else -> null
}

private fun AnnotatedString.Builder.appendBlockBody(line: String, blockType: String) {
    val style = when (blockType) {
        in OrgSyntax.monospaceBlocks -> SpanStyle(fontFamily = FontFamily.Monospace, background = OrgColors.blockBackground)
        "quote", "verse" -> SpanStyle(fontStyle = FontStyle.Italic)
        else -> SpanStyle(background = OrgColors.blockBackground)
    }
    withStyle(style) { append(line) }
}

private fun AnnotatedString.Builder.appendDrawerLine(line: String, viewMode: Boolean) {
    withStyle(SpanStyle(color = OrgColors.drawer)) {
        val prop = OrgSyntax.property.find(line)
        val clock = OrgSyntax.clock.find(line)
        if (clock != null) {
            // Its stamps as stamps — reading, each a link to its day — and the sum left quiet.
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(clock.groupValues[1]) }
            appendInline(clock.groupValues[2], viewMode)
        } else if (prop != null) {
            val key = prop.groupValues[1]
            val value = prop.groupValues[2]
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(key) }
            if (viewMode && isLocationPropertyKey(key) && value.isNotBlank()) {
                withLink(LinkAnnotation.Url(googleMapsUrl(value.trim()), TextLinkStyles(style = linkStyle))) {
                    append(value)
                }
            } else {
                append(value)
            }
        } else {
            append(line)
        }
    }
}

/**
 * One styled stretch of a heading line. [inline] pieces go through [appendInline] instead of a
 * single span.
 */
private class HeadingPiece(val style: SpanStyle?, var text: String, val inline: Boolean = false, val tags: Boolean = false)

/**
 * Folds any piece that is only whitespace into its neighbour.
 *
 * Whitespace carries no glyph, so which run owns it makes no visible difference. See the note on
 * `orgSpans` for why it is done, and `docs/notes/editor-perf.md` for what the disappearing spaces
 * this was once meant to fix really were.
 */
private fun List<HeadingPiece>.foldWhitespaceIntoNeighbours() {
    forEachIndexed { index, piece ->
        if (piece.text.isEmpty() || !piece.text.isBlank()) return@forEachIndexed
        val previous = subList(0, index).lastOrNull { it.text.isNotEmpty() }
        val next = subList(index + 1, size).firstOrNull { it.text.isNotEmpty() }
        when {
            previous != null -> previous.text += piece.text
            next != null -> next.text = piece.text + next.text
            else -> return@forEachIndexed // a line of pure whitespace: nothing to fold into
        }
        piece.text = ""
    }
}

private fun AnnotatedString.Builder.appendHeading(
    line: String,
    headingColor: Color,
    todoConfig: OrgTodoConfig,
    viewMode: Boolean,
) {
    val stars = OrgSyntax.heading.find(line)!!.groupValues[1]
    val size: TextUnit = headingFontSize(stars.length)
    withStyle(SpanStyle(color = headingColor, fontWeight = FontWeight.Bold, fontSize = size)) {
        var rest = line.substring(stars.length)
        fun takeWhitespace(): String {
            val whitespace = rest.takeWhile { it.isWhitespace() }
            rest = rest.drop(whitespace.length)
            return whitespace
        }

        val pieces = mutableListOf(HeadingPiece(SpanStyle(color = OrgColors.stars), stars))
        var pending = takeWhitespace()

        val firstWord = rest.takeWhile { !it.isWhitespace() }
        val todoColor = todoConfig.colorFor(firstWord)
        if (todoColor != null) {
            pieces += HeadingPiece(SpanStyle(color = todoColor), pending + firstWord)
            rest = rest.drop(firstWord.length)
            pending = takeWhitespace()
        }

        val priority = OrgSyntax.priority.find(rest)
        if (priority != null) {
            pieces += HeadingPiece(SpanStyle(color = OrgColors.priority), pending + priority.value)
            rest = rest.drop(priority.value.length)
            pending = takeWhitespace()
        }

        val tags = OrgSyntax.tags.find(rest)
        val body = if (tags != null) rest.substring(0, tags.range.first) else rest
        pieces += HeadingPiece(style = null, text = pending + body, inline = true)
        if (tags != null) {
            // The whole tail: the whitespace before the tags, the tags, and any trailing spaces.
            val tagStyle = SpanStyle(color = OrgColors.tag, fontWeight = FontWeight.Normal)
            pieces += HeadingPiece(tagStyle, rest.substring(tags.range.first), tags = true)
        }

        pieces.foldWhitespaceIntoNeighbours()
        for (piece in pieces) {
            when {
                piece.text.isEmpty() -> Unit
                piece.inline -> appendInline(piece.text, viewMode)
                piece.style != null -> withStyle(piece.style) {
                    val start = length
                    append(piece.text)
                    if (piece.tags) {
                        for (tag in TAG_NAME.findAll(piece.text)) {
                            addStyle(SpanStyle(color = TagColors.of(tag.value)), start + tag.range.first, start + tag.range.last + 1)
                        }
                    }
                }
                else -> append(piece.text)
            }
        }
    }
}

private fun AnnotatedString.Builder.appendPlanning(line: String, viewMode: Boolean) {
    withStyle(SpanStyle(color = OrgColors.planning)) {
        var pos = 0
        for (m in OrgSyntax.planningKeyword.findAll(line)) {
            // The stamps go through the inline path like any other, which links them in reading mode.
            appendInline(line.substring(pos, m.range.first), viewMode)
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.value) }
            pos = m.range.last + 1
        }
        appendInline(line.substring(pos), viewMode)
    }
}

/**
 * A timestamp as [appendInline] shows it. Reading, it is a link to its day in the calendar, the way
 * a `LOCATION` property links to a map — an inactive one too: it is not in the calendar, but what
 * else happened that day is, which is what tapping a date in a journal entry or a logbook is for.
 * A stamp whose date does not exist (`<2026-02-30>`) has no day to open, and stays plain.
 *
 * A `<a>--<b>` range is one date, but each half is a stamp of its own here, so each links to its
 * own day: the first to where the range starts and the second to where it ends.
 */
private fun AnnotatedString.Builder.appendTimestamp(stamp: String, viewMode: Boolean) {
    // Coloured under the link too, for what keeps the styles but drops the links: a search result.
    withStyle(SpanStyle(color = OrgColors.timestamp)) {
        val day = if (viewMode) dateOfTimestamp(stamp) else null
        when {
            day != null -> withLink(LinkAnnotation.Url(calendarDayUri(day), TextLinkStyles(style = linkStyle))) { append(unbroken(stamp)) }
            viewMode -> append(unbroken(stamp))
            else -> append(stamp)
        }
    }
}

/**
 * A timestamp as reading mode shows it, in one piece: its spaces are not ones a line may break at,
 * since a date split from its weekday or time reads as two things.
 */
private fun unbroken(stamp: String) = stamp.replace(' ', '\u00A0')

private fun Char.isSpaceOrTab() = this == ' ' || this == '\t'


private val timestampDay = Regex("\\d{4}-\\d{2}-\\d{2}")

/** The day an Org timestamp falls on, or null if its date is not a real one (`<2026-02-30>`). */
private fun dateOfTimestamp(timestamp: String): LocalDate? =
    timestampDay.find(timestamp)?.let { runCatching { LocalDate.parse(it.value) }.getOrNull() }

private fun AnnotatedString.Builder.appendTableLine(line: String, viewMode: Boolean) {
    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
        if (OrgSyntax.isTableRuleLine(line)) {
            withStyle(SpanStyle(color = OrgColors.tableRule)) { append(line) }
            return@withStyle
        }
        var cellStart = 0
        for (i in line.indices) {
            if (line[i] == '|') {
                appendInline(line.substring(cellStart, i), viewMode)
                withStyle(SpanStyle(color = OrgColors.table)) { append('|') }
                cellStart = i + 1
            }
        }
        appendInline(line.substring(cellStart), viewMode)
    }
}

private fun AnnotatedString.Builder.appendListItem(line: String, item: MatchResult, viewMode: Boolean) {
    // Indent, bullet and the whitespace after it share one run, so no whitespace forms a run of
    // its own — see the note in appendHeading.
    withStyle(SpanStyle(color = OrgColors.bullet, fontWeight = FontWeight.Bold)) {
        append(item.groupValues[1] + item.groupValues[2] + item.groupValues[3])
    }
    val box = item.groupValues[4]
    if (box.isNotEmpty()) {
        withStyle(SpanStyle(color = OrgColors.checkbox, fontWeight = FontWeight.Bold)) { append(box) }
    }
    // The checkbox (if any) is part of the match, so the remainder starts right after it.
    appendItemText(line.substring(item.range.last + 1), viewMode)
}

/** Text of a list item after its bullet/checkbox: an optional `term ::` followed by inline content. */
private fun AnnotatedString.Builder.appendItemText(text: String, viewMode: Boolean) {
    var rest = text
    val desc = OrgSyntax.descriptionTerm.find(rest)
    if (desc != null) {
        withStyle(SpanStyle(color = OrgColors.descriptionTerm, fontWeight = FontWeight.Bold)) {
            append(desc.groupValues[1])
            appendInline(desc.groupValues[2], viewMode)
        }
        withStyle(SpanStyle(color = OrgColors.markup)) { append(desc.groupValues[3]) }
        rest = rest.substring(desc.groupValues[1].length + desc.groupValues[2].length + desc.groupValues[3].length)
    }
    appendInline(rest, viewMode)
}

/** Highlights the text of a list item (without its bullet/checkbox) for reading mode. */
fun buildOrgItemString(text: String): AnnotatedString = buildAnnotatedString { appendItemText(text, viewMode = true) }

/**
 * A parsed list item for reading mode: its [marker], then its text.
 *
 * Built from the parts rather than by printing `$marker $text` and highlighting that, which would
 * read the line a second time: a `*` item, which only its indentation made an item, would come back
 * a heading.
 */
internal fun buildOrgListItemString(marker: String, text: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(color = OrgColors.bullet, fontWeight = FontWeight.Bold)) { append("$marker ") }
    appendItemText(text, viewMode = true)
}

private fun isEmphasisPre(text: String, i: Int) = OrgSyntax.emphasisMayOpenAt(text, i)
private fun isEmphasisPost(text: String, end: Int) = OrgSyntax.emphasisMayCloseAt(text, end)

private fun AnnotatedString.Builder.appendInline(text: String, viewMode: Boolean) {
    var i = 0
    while (i < text.length) {
        val c = text[i]
        var consumed = 0
        when (c) {
            '[' -> {
                OrgSyntax.link.matchNear(text, i)?.let { m ->
                    appendLink(m, viewMode)
                    consumed = m.value.length
                } ?: OrgSyntax.footnoteReference.matchNear(text, i)?.let { m ->
                    withStyle(SpanStyle(color = OrgColors.footnote)) { append(m.value) }
                    consumed = m.value.length
                } ?: OrgSyntax.statistics.matchNear(text, i)?.let { m ->
                    // Read as it is: all done stands out from part done.
                    val complete = viewMode && STATISTICS_COOKIE.matchEntire(m.value)?.let(::progressOf)
                        ?.let { it.total > 0 && it.done >= it.total } == true
                    val style = if (complete) {
                        SpanStyle(color = OrgColors.todo, fontWeight = FontWeight.Bold)
                    } else {
                        SpanStyle(color = OrgColors.statistics)
                    }
                    withStyle(style) { append(m.value) }
                    consumed = m.value.length
                } ?: OrgSyntax.timestamp.matchNear(text, i)?.let { m ->
                    appendTimestamp(m.value, viewMode)
                    consumed = m.value.length
                }
            }

            '<' -> OrgSyntax.timestamp.matchNear(text, i)?.let { m ->
                appendTimestamp(m.value, viewMode)
                consumed = m.value.length
            } ?: if (viewMode) {
                // A link target reads as its words, as Org exports it; the brackets are for links.
                orgTargetAt(text, i)?.let { (words, length) ->
                    append(words)
                    consumed = length
                }
            } else null

            // `\alpha` reads as α, as Org shows it with `org-pretty-entities` and exports it.
            '\\' -> if (viewMode) {
                orgEntityAt(text, i)?.let { (shown, length) ->
                    append(shown)
                    consumed = length
                }
            }

            '^' -> if (viewMode) {
                orgScriptAt(text, i)?.let { (script, length) ->
                    withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.75.em)) { append(script) }
                    consumed = length
                }
            }

            'h', 'f', 'm' -> if (i == 0 || !text[i - 1].isLetterOrDigit()) {
                OrgSyntax.url.matchNear(text, i)?.let { m ->
                    appendUrl(m.value, m.value, viewMode)
                    consumed = m.value.length
                }
            }

            '_' -> if (viewMode && orgScriptAt(text, i) != null) {
                val (script, length) = orgScriptAt(text, i)!!
                withStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.75.em)) { append(script) }
                consumed = length
            } else {
                appendEmphasisAt(text, i, c, viewMode)?.let { consumed = it }
            }

            '*', '/', '+', '=', '~' -> appendEmphasisAt(text, i, c, viewMode)?.let { consumed = it }
        }
        if (consumed == 0) {
            // Reading, a run of spaces is one: in the file they line things up, as in a logbook's
            // `- State "DONE"       from "TODO"`, and on screen they only break lines oddly.
            if (!(viewMode && c.isSpaceOrTab() && i > 0 && text[i - 1].isSpaceOrTab())) {
                append(if (viewMode && c == '\t') ' ' else c)
            }
            i++
        } else {
            i += consumed
        }
    }
}

/** Appends the emphasis run marked by [marker] at [i] of [text], returning its length; null when none starts there. */
private fun AnnotatedString.Builder.appendEmphasisAt(text: String, i: Int, marker: Char, viewMode: Boolean): Int? {
    if (!isEmphasisPre(text, i)) return null
    val m = OrgSyntax.emphasis.getValue(marker).matchNear(text, i) ?: return null
    if (!isEmphasisPost(text, i + m.value.length)) return null
    appendEmphasis(emphasisStyles.getValue(marker), m.groupValues[1], viewMode)
    return m.value.length
}

private fun AnnotatedString.Builder.appendEmphasis(spec: EmphasisSpec, content: String, viewMode: Boolean) {
    if (!viewMode) withStyle(SpanStyle(color = OrgColors.markup)) { append(spec.marker) }
    withStyle(spec.style()) {
        // Verbatim/code content is literal; other emphasis may contain nested inline constructs.
        if (spec.marker == '=' || spec.marker == '~') append(content) else appendInline(content, viewMode)
    }
    if (!viewMode) withStyle(SpanStyle(color = OrgColors.markup)) { append(spec.marker) }
}

private fun AnnotatedString.Builder.appendLink(m: MatchResult, viewMode: Boolean) {
    val target = m.groupValues[1]
    val description = m.groupValues[2]
    if (viewMode) {
        val label = description.ifEmpty { target.removePrefix("file:") }
        if (fileLinkPath(target) != null) {
            withLink(LinkAnnotation.Url(FILE_LINK_URI_PREFIX + target, TextLinkStyles(style = linkStyle))) {
                append(label)
            }
        } else if (isExternalUrl(target)) {
            appendUrl(target, label, viewMode = true)
        } else {
            // Opened by the app, not the platform: see [NOTE_LINK_URI_PREFIX]. That includes the
            // links it cannot follow — `kbd:`, `mu4e:`, a picture beside the note — so that a tap
            // on something drawn as a link says why it goes nowhere instead of doing nothing.
            withLink(LinkAnnotation.Url(NOTE_LINK_URI_PREFIX + target, TextLinkStyles(style = linkStyle))) {
                append(label)
            }
        }
        return
    }
    withStyle(SpanStyle(color = OrgColors.markup)) { append("[[") }
    withStyle(linkStyle) { append(target) }
    if (m.value.length > target.length + 4) {
        withStyle(SpanStyle(color = OrgColors.markup)) { append("][") }
        withStyle(linkStyle) { append(description) }
    }
    withStyle(SpanStyle(color = OrgColors.markup)) { append("]]") }
}

/**
 * Marks a link into the notes. Reading mode renders them as ordinary URL links under this prefix,
 * and the app's [androidx.compose.ui.platform.UriHandler] takes anything carrying it — so a link
 * works wherever Org text is drawn (a note, the calendar, search results) without threading a
 * callback through every builder that draws inline text.
 */
const val NOTE_LINK_URI_PREFIX = "korgnote-link:"

/**
 * Marks a link to a file outside the notes, such as `file:~/Sync/invoice.pdf`. The app opens it, as
 * [NOTE_LINK_URI_PREFIX] links, because the path may first need mapping to where the file is here.
 */
const val FILE_LINK_URI_PREFIX = "korgnote-file:"

/**
 * Marks a link to a day in the app's own calendar, from a `SCHEDULED` or `DEADLINE` date. Like
 * [NOTE_LINK_URI_PREFIX], it is the app's [androidx.compose.ui.platform.UriHandler] that opens it.
 */
const val CALENDAR_DAY_URI_PREFIX = "korgnote-calendar:"

/** The URI of [day] in the calendar. */
fun calendarDayUri(day: LocalDate): String = CALENDAR_DAY_URI_PREFIX + day

/** The day a [calendarDayUri] points at, or null if [uri] is not one. */
fun calendarDayOf(uri: String): LocalDate? =
    if (uri.startsWith(CALENDAR_DAY_URI_PREFIX)) {
        runCatching { LocalDate.parse(uri.removePrefix(CALENDAR_DAY_URI_PREFIX)) }.getOrNull()
    } else null

private fun isExternalUrl(target: String) =
    target.startsWith("http://") || target.startsWith("https://") || target.startsWith("mailto:") ||
        target.startsWith("ftp://")

// The label is appended literally: link descriptions are not scanned for nested markup.
private fun AnnotatedString.Builder.appendUrl(target: String, label: String, viewMode: Boolean) {
    if (viewMode && isExternalUrl(target)) {
        withLink(LinkAnnotation.Url(target, TextLinkStyles(style = linkStyle))) { append(label) }
    } else {
        withStyle(linkStyle) { append(label) }
    }
}

/**
 * The subset of a [SpanStyle] the editor may apply.
 *
 * Anything that changes text metrics — font size, weight, style or family — has to be dropped. Such
 * a span makes the text field mis-place its caret on the keystroke that first applies it: typing the
 * space that turns a line into a heading changes the line's metrics, the caret fails to advance,
 * and because a space has no glyph nothing appears to happen until the next character re-lays the
 * line out. Bold is not exempt — it selects a different font face, with its own metrics.
 *
 * Verified on desktop, iOS and web, which share the Skia text backend; Android uses a different one
 * and is unaffected.
 *
 * Colour, background fills and underline/strikethrough are kept: they are painted over the same
 * glyphs and cannot move anything.
 *
 * Reading mode does not go through [OrgSyntaxHighlightTransformation] and keeps the full styling,
 * heading sizes included.
 */
private fun editorSpanStyle(style: SpanStyle) = SpanStyle(
    color = style.color,
    background = style.background,
    textDecoration = style.textDecoration,
)

/** Same text and span ranges, with each [SpanStyle] replaced by [project] of itself. */
private fun AnnotatedString.withSpans(project: (SpanStyle) -> SpanStyle): AnnotatedString =
    AnnotatedString(
        text = text,
        spanStyles = spanStyles.map { AnnotatedString.Range(project(it.item), it.start, it.end) },
    )

/**
 * Highlighting for one cell of a table, edited in a field of its own by the grid editor: its inline
 * markup — emphasis, links, timestamps — as the element editor highlights the cells of a table line,
 * and with the same subset of each style, for the same reason.
 *
 * Nothing is cached: a cell is a few words, and only the one being typed in changes.
 */
object OrgCellHighlightTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(
        buildAnnotatedString { appendInline(text.text, viewMode = false) }.withSpans(::editorSpanStyle),
        OffsetMapping.Identity,
    )
}

class OrgSyntaxHighlightTransformation(headingColor: Color) : VisualTransformation {
    private val cache = OrgHighlightCache(headingColor)

    /**
     * Keywords for text that declares none of its own — the file's, when the text being edited is
     * one heading of it.
     *
     * A plain property rather than Compose state on purpose: [filter] is not a composable and could
     * not observe state anyway. The editor writes it during recomposition, which is exactly when
     * the field is about to re-run [filter].
     */
    var fallbackKeywords: OrgTodoConfig = DefaultOrgTodoConfig

    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = cache.highlight(text.text, fallbackKeywords).withSpans(::editorSpanStyle)
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

// Previews

/** A heading with its planning, inline markup and an item, to compare reading and editing. */
private val HighlightSample = """
    * TODO [#B] Repot the fig [0/1] :garden:
    SCHEDULED: <2026-11-21 Sat 10:00>
    Use the /large/ pot and *fresh* compost, as in [[id:7f3c][Potting notes]].
    - [ ] buy grit
""".trimIndent()

@Composable
private fun OrgHighlightingPreview(dark: Boolean) = PreviewTheme(dark) {
    // Reading mode above, which drops the markup; the editor's, which keeps every character, below.
    val headingColor = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(buildOrgHighlightedString(HighlightSample, headingColor, viewMode = true))
        HorizontalDivider()
        Text(buildOrgHighlightedString(HighlightSample, headingColor), fontFamily = FontFamily.Monospace)
    }
}

@Preview(name = "Light")
@Composable
private fun OrgHighlightingLightPreview() = OrgHighlightingPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun OrgHighlightingDarkPreview() = OrgHighlightingPreview(dark = true)

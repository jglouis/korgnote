package com.korgnote.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.korgnote.common.org.OrgElement
import com.korgnote.common.org.subtreeEnd

/*
 * A note as the themes other than the standard one draw it: the frame each of its elements sits in,
 * its headings and their tags, its tables and its blocks. Each after its design ("Korgnote Terminal
 * Theme"): a terminal shows the Org as it is written, Millennium puts each heading in a task pane,
 * glass on a frosted card, and Classic in a group box. The standard theme's are in OrgDocumentView
 * and OrgText, untouched.
 */

/** The band across the top of a Millennium task pane, where its heading is. */
internal val PANE_BAND = 28.dp

/**
 * Told where a heading's title line is laid out, for its Millennium pane's band to reach down past
 * it: a title that wraps onto more lines than one used to hang out under a band of one line's height.
 */
internal val LocalHeadingBand = staticCompositionLocalOf<((LayoutCoordinates) -> Unit)?> { null }

/** Which part of a heading's frame an element of the note draws: all of it, or its top, its sides, or its sides and foot. */
internal enum class FramePart { Whole, Top, Middle, Bottom }

/**
 * One of the frames an element is drawn in: its own ([own]) or one of the headings' it sits under,
 * [level] deep in the outline (0 for what is above the first heading).
 */
internal class FrameSegment(val level: Int, val part: FramePart, val own: Boolean)

/**
 * For each element of a note, the frames it is drawn in, outermost first: those of the headings it
 * sits under, then its own.
 *
 * The note is a list, an item an element, and a heading's frame has to hold its whole subtree: so
 * each item draws its piece of every frame around it. The heading draws its frame's top, the
 * elements under it the sides, and the last of them that shows — a folded subtree shows nothing —
 * the foot; a heading with nothing showing under it draws the whole of it.
 */
internal fun elementFrames(elements: List<OrgElement>, hidden: BooleanArray): List<List<FrameSegment>> {
    // The last element of each heading's subtree that shows: where its frame ends.
    val last = IntArray(elements.size) { index ->
        var end = elements.subtreeEnd(index) - 1
        while (end > index && hidden[end]) end--
        end
    }
    val open = ArrayList<Int>() // the headings the walk is inside, outermost first
    return List(elements.size) { index ->
        val element = elements[index]
        if (element.isPreamble) return@List listOf(FrameSegment(0, FramePart.Whole, own = true))
        while (open.isNotEmpty() && elements[open.last()].level >= element.level) open.removeAt(open.lastIndex)
        val around = open.map { FrameSegment(elements[it].level, if (last[it] == index) FramePart.Bottom else FramePart.Middle, own = false) }
        open += index
        around + FrameSegment(element.level, if (last[index] == index) FramePart.Whole else FramePart.Top, own = true)
    }
}

/**
 * The frames an element of the note sits in, in place of the standard theme's outline guides, a
 * heading's children inside its own: a card in a card for glass, a pane in a pane for Millennium, a
 * group box in a group box for Classic, whose top headings have none. A terminal has no boxes: it
 * rules a line down beside what a heading holds, as the standard theme does ([depth], [guide]).
 *
 * [glow] lights the element's own frame, while a jump has just landed on it: for the themes that
 * fill their frames ([fillsFrames]), where a light behind the element would be under its frame and
 * not seen. Read while drawing, so that its fading redraws the frame and no more.
 *
 * [band] is where the element's heading ends, in pixels from its top, for the band of a Millennium
 * pane to take it all in ([LocalHeadingBand]); a band is never less than [PANE_BAND]. Read while
 * drawing, as [glow] is.
 */
internal fun Modifier.nestedFrames(
    theme: AppTheme,
    segments: List<FrameSegment>,
    depth: Int,
    guide: Color,
    glow: (() -> Color)? = null,
    band: (() -> Float)? = null,
): Modifier {
    if (theme == AppTheme.Standard) return nestingGuides(depth, guide)
    if (theme == AppTheme.Terminal) return nestingGuides(depth, guide).padding(bottom = 10.dp)
    val framed = segments.filter { theme != AppTheme.Classic || it.level >= 2 }
    var modifier: Modifier = this
    framed.forEachIndexed { nesting, segment ->
        val opens = segment.part == FramePart.Whole || segment.part == FramePart.Top
        val closes = segment.part == FramePart.Whole || segment.part == FramePart.Bottom
        // The room under a frame that ends here is its parent's to leave, unless the parent ends here too.
        val gapBelow = closes && (nesting == 0 || framed[nesting - 1].part != FramePart.Bottom)
        val own = nesting == framed.lastIndex
        modifier = modifier.frameSegment(theme, segment, nesting, opens, closes, gapBelow, glow.takeIf { own }, band.takeIf { own })
    }
    // A top heading of Classic's stands free: only room under it.
    if (theme == AppTheme.Classic && segments.last().level < 2) modifier = modifier.padding(bottom = 8.dp)
    return modifier
}

/** Whether a theme's frames are filled, so that what is drawn behind an element does not show. */
internal fun AppTheme.fillsFrames(): Boolean = this == AppTheme.Glass || this == AppTheme.Millennium

private fun Modifier.frameSegment(
    theme: AppTheme,
    segment: FrameSegment,
    nesting: Int,
    opens: Boolean,
    closes: Boolean,
    gapBelow: Boolean,
    glow: (() -> Color)?,
    band: (() -> Float)?,
): Modifier = when (theme) {
    AppTheme.Standard, AppTheme.Terminal -> this
    AppTheme.Glass -> {
        val corner = if (nesting == 0) 24.dp else 16.dp
        val top = if (opens) corner else 0.dp
        val bottom = if (closes) corner else 0.dp
        val side = if (nesting == 0) 16.dp else 12.dp
        padding(bottom = if (gapBelow) 12.dp else 0.dp)
            // A card on a card is whiter than the one it lies on, which is what sets it apart.
            .background(Color.White.copy(alpha = if (nesting == 0) 0.5f else 0.45f), RoundedCornerShape(top, top, bottom, bottom))
            .then(
                if (glow == null) {
                    Modifier
                } else {
                    Modifier.drawBehind {
                        // A rim as well as a tint: the light is of the wallpaper's colour, and so is
                        // what shows through the glass, which a tint alone can be lost against.
                        val rim = 2.dp.toPx()
                        val card = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rim / 2, rim / 2, size.width - rim / 2, size.height - rim / 2,
                                    topLeftCornerRadius = CornerRadius(top.toPx()),
                                    topRightCornerRadius = CornerRadius(top.toPx()),
                                    bottomRightCornerRadius = CornerRadius(bottom.toPx()),
                                    bottomLeftCornerRadius = CornerRadius(bottom.toPx()),
                                ),
                            )
                        }
                        val light = glow()
                        drawPath(card, light)
                        drawPath(card, light.copy(alpha = (light.alpha * 2.5f).coerceAtMost(1f)), style = Stroke(rim))
                    }
                },
            )
            .padding(start = side, end = side, top = if (opens) 14.dp else 0.dp, bottom = if (closes) 14.dp else if (segment.own) 10.dp else 0.dp)
    }
    AppTheme.Millennium -> {
        // White, then the pane's tint, and so on down: a pane always differs from the one it is in.
        val body = if (nesting % 2 == 0) Color.White else MillenniumColors.paneBody
        val edge = if (nesting % 2 == 0) MillenniumColors.paneEdge else Color.White
        val hasBand = opens && segment.level > 0
        val bandEnd = MillenniumColors.paneEdge
        padding(bottom = if (gapBelow) 12.dp else 0.dp)
            .drawBehind {
                val px = 1.dp.toPx()
                val round = if (opens) 5.dp.toPx() else 0f
                val outline = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, size.width, size.height, topLeftCornerRadius = CornerRadius(round), topRightCornerRadius = CornerRadius(round)))
                }
                clipPath(outline) {
                    drawRect(body)
                    if (hasBand) {
                        val height = maxOf(PANE_BAND.toPx(), band?.invoke() ?: 0f)
                        drawRect(Brush.horizontalGradient(listOf(Color.White, bandEnd)), size = Size(size.width, height))
                    }
                    if (glow != null) drawRect(glow())
                }
                drawLine(edge, Offset(px / 2, round), Offset(px / 2, size.height), px)
                drawLine(edge, Offset(size.width - px / 2, round), Offset(size.width - px / 2, size.height), px)
                if (closes) drawLine(edge, Offset(0f, size.height - px / 2), Offset(size.width, size.height - px / 2), px)
            }
            // Its own words start a little in and its fold button sits at the edge; what it holds is in from both.
            .padding(start = if (segment.own) 10.dp else 8.dp, end = if (segment.own) 4.dp else 8.dp, bottom = if (closes || segment.own) 8.dp else 0.dp)
    }
    // A group box: a line etched around what a heading holds, its title set into the line.
    AppTheme.Classic -> padding(top = if (opens) 4.dp else 0.dp, bottom = if (gapBelow) 8.dp else 0.dp)
        .drawBehind {
            val px = 1.dp.toPx()
            val top = if (opens) 8.dp.toPx() else 0f
            // Etched: a dark line with a light one just inside it, down and to the right.
            fun etch(color: Color, shift: Float) {
                val left = px / 2 + shift
                val right = size.width - 1.5f * px + shift
                val foot = size.height - 1.5f * px + shift
                drawLine(color, Offset(left, top + shift), Offset(left, if (closes) foot else size.height), px)
                drawLine(color, Offset(right, top + shift), Offset(right, if (closes) foot else size.height), px)
                if (opens) drawLine(color, Offset(left, top + px / 2 + shift), Offset(right, top + px / 2 + shift), px)
                if (closes) drawLine(color, Offset(left, foot), Offset(right + px / 2, foot), px)
            }
            etch(Color.White, px)
            etch(ClassicColors.shadow, 0f)
        }
        .padding(start = 8.dp, end = 6.dp, bottom = if (closes) 8.dp else if (segment.own) 4.dp else 0.dp)
}

/** How a theme writes a heading: its type, what goes before it, the room around it, and where its tags go. */
internal class HeadingLook(
    val style: TextStyle,
    /** Before the keyword and the title: the stars, where a theme shows the Org as written. */
    val prefix: String = "",
    val padding: PaddingValues,
    /** Room under the heading's line, before its tags or what it holds. */
    val below: Dp = 0.dp,
    /** Tags on a line of their own under the title, rather than after it. */
    val tagsBelow: Boolean,
    /** Behind the title alone: a group box's title covers the line it is set into. */
    val titleBackground: Color? = null,
)

/** The look of a heading [level] deep in the theme in use, or null for the standard theme's own. */
@Composable
internal fun headingLook(level: Int): HeadingLook? {
    val colors = MaterialTheme.colorScheme
    return when (LocalAppTheme.current) {
        AppTheme.Standard -> null
        AppTheme.Terminal -> HeadingLook(
            style = TextStyle(
                fontFamily = ThemeFonts.monospace,
                fontSize = if (level == 1) 18.sp else 15.sp,
                lineHeight = if (level == 1) 27.sp else 22.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (level == 1) colors.primary else colors.secondary,
            ),
            prefix = "*".repeat(level) + " ",
            padding = PaddingValues(top = 4.dp, bottom = 2.dp),
            tagsBelow = false,
        )
        AppTheme.Glass -> HeadingLook(
            style = TextStyle(
                fontSize = when (level) { 1 -> 22.sp; 2 -> 18.sp; else -> 16.sp },
                lineHeight = when (level) { 1 -> 28.sp; 2 -> 24.sp; else -> 22.sp },
                fontWeight = if (level == 1) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = if (level == 1) (-0.02).em else 0.em,
                color = colors.onSurface,
            ),
            padding = PaddingValues(bottom = 6.dp),
            tagsBelow = level == 1,
        )
        // In the pane's band: as tall as the band with its room above and below.
        AppTheme.Millennium -> HeadingLook(
            style = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = MillenniumColors.paneTitle),
            padding = PaddingValues(top = 5.dp, bottom = 5.dp),
            below = 8.dp,
            tagsBelow = true,
        )
        AppTheme.Classic ->
            if (level <= 1) HeadingLook(
                style = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = Color.Black),
                padding = PaddingValues(top = 2.dp, bottom = 2.dp),
                tagsBelow = true,
            ) else HeadingLook(
                style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = Color.Black),
                padding = PaddingValues(bottom = 6.dp),
                tagsBelow = false,
                titleBackground = Color.White,
            )
    }
}

/**
 * A heading's tags as a theme of its own writes them ([ThemedTags]); under the title of a top
 * heading, which is where Classic writes them out as `Tags: a, b`.
 */
@Composable
internal fun ThemedHeadingTags(tags: List<String>, level: Int, modifier: Modifier = Modifier) {
    ThemedTags(tags, modifier, TagPlace.Heading, labelled = level <= 1)
}

/** The fold's button in a Millennium pane's band: a small white disc with a chevron, as task panes had. */
@Composable
internal fun PaneChevron(expanded: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(PANE_BAND), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(17.dp).background(Color.White, CircleShape).border(1.dp, MillenniumColors.paneEdge, CircleShape).drawBehind {
                val w = size.width
                val up = if (expanded) -1f else 1f
                val mid = size.height / 2
                val stroke = 1.6.dp.toPx()
                val tip = Offset(w / 2, mid - up * w * 0.14f)
                drawLine(MillenniumColors.paneTitle, Offset(w * 0.3f, mid + up * w * 0.1f), tip, stroke, StrokeCap.Round)
                drawLine(MillenniumColors.paneTitle, tip, Offset(w * 0.7f, mid + up * w * 0.1f), stroke, StrokeCap.Round)
            },
        )
    }
}

/** How a theme draws a table: the frame around it, its lines, and its header and cells. */
internal class TableLook(
    val frame: Modifier,
    /** Between the columns; null for none. */
    val columnLine: Color?,
    /** Where the table has a rule. */
    val rule: Color,
    /** Above each row after the header; null for none. */
    val rowLine: Color? = null,
    val headerBackground: Brush? = null,
    val headerFrame: Modifier = Modifier,
    val header: TextStyle,
    val cell: TextStyle,
    val cellPadding: PaddingValues,
)

/** The table's look in the theme in use, or null for the standard theme's own. */
@Composable
internal fun tableLook(): TableLook? {
    val colors = MaterialTheme.colorScheme
    return when (LocalAppTheme.current) {
        AppTheme.Standard -> null
        // Drawn in the text's own colour, as a table of box-drawing characters is.
        AppTheme.Terminal -> TextStyle(fontFamily = ThemeFonts.monospace, fontSize = 12.sp, lineHeight = 17.4.sp, color = colors.onSurface).let { type ->
            TableLook(
                frame = Modifier.border(1.dp, colors.onSurface),
                columnLine = colors.onSurface,
                rule = colors.onSurface,
                header = type,
                cell = type,
                cellPadding = PaddingValues(horizontal = 8.dp, vertical = 1.dp),
            )
        }
        AppTheme.Glass -> TableLook(
            frame = Modifier,
            columnLine = null,
            rule = Color(0x2E1C1C1E),
            rowLine = Color(0x141C1C1E),
            header = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant),
            cell = TextStyle(fontSize = 13.sp, color = colors.onSurface),
            cellPadding = PaddingValues(horizontal = 6.dp, vertical = 7.dp),
        )
        // A list view: column headers as buttons, rows with nothing between them.
        AppTheme.Millennium -> TextStyle(fontSize = 11.sp, lineHeight = 16.sp, color = Color.Black).let { type ->
            TableLook(
                frame = Modifier.background(Color.White).border(1.dp, Color(0xFF7F9DB9)).padding(1.dp),
                columnLine = null,
                rule = Color(0xFFD6D2C2),
                headerBackground = Brush.verticalGradient(listOf(Color.White, Color(0xFFEBEADB))),
                headerFrame = Modifier.drawBehind {
                    drawLine(Color(0xFFD0D0BF), Offset(size.width - 0.5.dp.toPx(), 0f), Offset(size.width - 0.5.dp.toPx(), size.height), 1.dp.toPx())
                },
                header = type,
                cell = type,
                cellPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
            )
        }
        AppTheme.Classic -> TextStyle(fontSize = 11.sp, lineHeight = 15.sp, color = Color.Black).let { type ->
            TableLook(
                frame = Modifier.background(Color.White).bevel(Bevel.Field).padding(2.dp),
                columnLine = null,
                rule = ClassicColors.shadow,
                headerBackground = Brush.verticalGradient(listOf(ClassicColors.face, ClassicColors.face)),
                headerFrame = Modifier.bevel(Bevel.ThinRaised),
                header = type,
                cell = type,
                cellPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/** How a theme draws a block — source, example, quote: what is behind it, around it, and in what colour it is written. */
internal class BlockLook(
    val background: Color,
    val content: Color,
    val shape: Shape,
    val border: BorderStroke? = null,
    /** The block's first and last lines as Org writes them, `#+begin_src python` and `#+end_src`, in place of a label. */
    val delimiters: Boolean = false,
    val font: TextStyle,
)

/**
 * The block's look in the theme in use, or null for the standard theme's own.
 *
 * Glass and Classic set code on a dark console, and only [code]: a quote, a verse or a comment holds
 * Org like the rest of the note — bullets, `=verbatim=`, a list's terms — in colours chosen for the
 * page, which on the console could not be read. Those get a quiet frame on the page's own light.
 */
@Composable
internal fun blockLook(code: Boolean = true): BlockLook? {
    val colors = MaterialTheme.colorScheme
    val mono = ThemeFonts.monospace
    val theme = LocalAppTheme.current
    if (!code && theme == AppTheme.Glass) {
        return BlockLook(
            background = Color(0x0F1C1C1E),
            content = colors.onSurface,
            shape = RoundedCornerShape(14.dp),
            font = TextStyle(fontFamily = mono, fontSize = 11.sp, lineHeight = 17.6.sp),
        )
    }
    if (!code && theme == AppTheme.Classic) {
        return BlockLook(
            background = Color.White,
            content = Color.Black,
            shape = RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, ClassicColors.shadow),
            font = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
    return when (theme) {
        AppTheme.Standard -> null
        AppTheme.Terminal -> BlockLook(
            background = colors.surfaceContainer,
            content = colors.onSurface,
            shape = RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, colors.outlineVariant),
            delimiters = true,
            font = TextStyle(fontFamily = mono, fontSize = 12.sp, lineHeight = 18.sp),
        )
        AppTheme.Glass -> BlockLook(
            background = Color(0xD11C1C1E),
            content = Color(0xFFE8E8EE),
            shape = RoundedCornerShape(14.dp),
            font = TextStyle(fontFamily = mono, fontSize = 11.sp, lineHeight = 17.6.sp),
        )
        AppTheme.Millennium -> BlockLook(
            background = Color.White,
            content = Color.Black,
            shape = RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, Color(0xFF7F9DB9)),
            font = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.5.sp),
        )
        AppTheme.Classic -> BlockLook(
            background = Color.Black,
            content = Color(0xFFC0C0C0),
            shape = RoundedCornerShape(0.dp),
            font = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
}

/** The space between the note and the edges of its screen, where a theme frames each element itself. */
internal fun AppTheme.notePadding(): PaddingValues? = when (this) {
    AppTheme.Standard, AppTheme.Classic -> null
    AppTheme.Terminal -> PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp)
    AppTheme.Glass -> PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp)
    AppTheme.Millennium -> PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp)
}

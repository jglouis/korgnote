package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.notes_tags_label
import org.jetbrains.compose.resources.stringResource

/*
 * Tags as the themes other than the standard one write them: Org's colons for a terminal, pills for
 * glass, boxes for Millennium, words in brackets for Classic. One drawing for every place a tag is
 * shown — a heading, the agenda, a search's results, Settings — so that a tag looks the same
 * wherever it is met, and each in its own colour ([TagColors]) as in the standard theme: the colour
 * is what says `work` is `work` at a glance, whatever the theme. The standard theme's chips are in
 * OrgText.
 */

/** Where a tag is drawn, which is how big: by a heading, in a row of a list, or offered to be picked. */
internal enum class TagPlace { Heading, Row, Pick }

/**
 * [tags] as the theme writes them, wrapped onto as many lines as [maxLines] allows.
 *
 * [labelled] is for the tags that stand on a line of their own under a note's or a top heading's
 * title, which Classic writes as `Tags: a, b` and not in brackets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemedTags(
    tags: List<String>,
    modifier: Modifier = Modifier,
    place: TagPlace = TagPlace.Row,
    labelled: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    /** What a tap on a tag does, when it does something of its own. */
    onTag: ((String) -> Unit)? = null,
    /** What a screen reader says a tap on [tag] does. */
    tagClickLabel: @Composable (tag: String) -> String? = { null },
) {
    val theme = LocalAppTheme.current
    // Written as one run of words where the theme writes them so; set apart where each is a shape.
    val written = theme == AppTheme.Terminal || theme == AppTheme.Classic
    val gap = when {
        theme == AppTheme.Terminal -> 0.dp
        theme == AppTheme.Classic -> 4.dp
        place == TagPlace.Row -> 5.dp
        else -> 6.dp
    }
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(if (written) 0.dp else 4.dp),
        maxLines = maxLines,
    ) {
        val label = labelled && theme == AppTheme.Classic
        if (label) Text(stringResource(Res.string.notes_tags_label), fontSize = 11.sp, color = Color.Black)
        tags.forEachIndexed { index, tag ->
            val says = tagClickLabel(tag)
            ThemedTag(
                tag, place,
                first = index == 0,
                last = index == tags.lastIndex,
                labelled = label,
                onClick = onTag?.let { { it(tag) } },
                clickLabel = says,
            )
        }
    }
}

/**
 * One tag as the theme writes it, in [color]. [first] and [last] are its place among the tags it is
 * written with, for the themes that write them as one: a terminal's `:a:b:`, Classic's `[a, b]`.
 */
@Composable
internal fun ThemedTag(
    tag: String,
    place: TagPlace,
    modifier: Modifier = Modifier,
    color: Color = TagColors.of(tag),
    first: Boolean = true,
    last: Boolean = true,
    labelled: Boolean = false,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val tap = if (onClick == null) Modifier else Modifier.clickable(onClickLabel = clickLabel, onClick = onClick)
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Unit

        AppTheme.Terminal -> Text(
            buildAnnotatedString { appendColonTag(tag, color, colors.onSurfaceVariant, first) },
            fontSize = if (place == TagPlace.Pick) 13.sp else 12.sp,
            fontFamily = ThemeFonts.monospace,
            // To be picked, each in a box of its own: a line of colons has nowhere to put a finger.
            modifier = modifier.then(
                if (place == TagPlace.Pick) Modifier.border(1.dp, colors.outline).then(tap).padding(horizontal = 8.dp, vertical = 6.dp) else tap,
            ),
        )

        AppTheme.Glass -> {
            val shape = RoundedCornerShape(50)
            Text(
                tag,
                fontSize = when (place) { TagPlace.Heading -> 12.sp; TagPlace.Row -> 11.sp; TagPlace.Pick -> 13.sp },
                fontWeight = FontWeight.Medium,
                color = color,
                modifier = modifier.clip(shape).background(color.copy(alpha = 0.14f)).then(tap).then(
                    when (place) {
                        TagPlace.Heading -> Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        TagPlace.Row -> Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                        TagPlace.Pick -> Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    },
                ),
            )
        }

        AppTheme.Millennium -> Text(
            tag,
            fontSize = when (place) { TagPlace.Heading -> 11.sp; TagPlace.Row -> 10.sp; TagPlace.Pick -> 12.sp },
            lineHeight = when (place) { TagPlace.Heading -> 15.sp; TagPlace.Row -> 13.sp; TagPlace.Pick -> 16.sp },
            color = color,
            // A box of the tag's colour, faintly filled with it: on white, whatever the pane behind.
            modifier = modifier
                .background(color.copy(alpha = 0.08f).compositeOver(Color.White))
                .border(1.dp, color.copy(alpha = 0.55f))
                .then(tap)
                .then(
                    when (place) {
                        TagPlace.Heading -> Modifier.padding(horizontal = 6.dp)
                        TagPlace.Row -> Modifier.padding(horizontal = 5.dp)
                        TagPlace.Pick -> Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    },
                ),
        )

        AppTheme.Classic ->
            if (place == TagPlace.Pick) {
                Text(
                    tag,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = modifier.background(Color.White).border(1.dp, ClassicColors.shadow).then(tap).padding(horizontal = 8.dp, vertical = 4.dp),
                )
            } else {
                val marks = if (place == TagPlace.Heading) Color.Black else CLASSIC_ROW_MARKS
                Text(
                    buildAnnotatedString {
                        if (labelled) {
                            withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(tag) }
                            if (!last) withStyle(SpanStyle(color = marks)) { append(',') }
                        } else {
                            appendBracketTag(tag, color, marks, first, last)
                        }
                    },
                    fontSize = if (place == TagPlace.Heading && !labelled) 12.sp else 11.sp,
                    modifier = modifier.then(tap),
                )
            }
    }
}

/** The grey Classic writes a row's brackets and commas in. */
private val CLASSIC_ROW_MARKS = Color(0xFF404040)

/** Org's `:a:b:`, each name in its colour and the colons in [marks]: a terminal's tags within a line of text. */
internal fun AnnotatedString.Builder.appendColonTags(tags: List<String>, marks: Color) {
    tags.forEachIndexed { index, tag -> appendColonTag(tag, TagColors.of(tag), marks, first = index == 0) }
}

/** `[a, b]`, each name in its colour and the rest in grey: Classic's tags within a line of text. */
internal fun AnnotatedString.Builder.appendBracketTags(tags: List<String>) {
    tags.forEachIndexed { index, tag ->
        appendBracketTag(tag, TagColors.of(tag), CLASSIC_ROW_MARKS, first = index == 0, last = index == tags.lastIndex)
        if (index != tags.lastIndex) append(' ')
    }
}

private fun AnnotatedString.Builder.appendColonTag(tag: String, color: Color, marks: Color, first: Boolean) {
    if (first) withStyle(SpanStyle(color = marks)) { append(':') }
    withStyle(SpanStyle(color = color)) { append(tag) }
    withStyle(SpanStyle(color = marks)) { append(':') }
}

private fun AnnotatedString.Builder.appendBracketTag(tag: String, color: Color, marks: Color, first: Boolean, last: Boolean) {
    if (first) withStyle(SpanStyle(color = marks)) { append('[') }
    withStyle(SpanStyle(color = color)) { append(tag) }
    withStyle(SpanStyle(color = marks)) { append(if (last) ']' else ',') }
}

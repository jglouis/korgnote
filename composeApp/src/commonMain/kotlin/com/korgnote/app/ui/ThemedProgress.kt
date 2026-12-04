package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korgnote.common.org.edit.Progress
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.editor_progress_done
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * A heading's statistics cookie as a short bar and its count, `2/5` or `40%` as it was written, drawn
 * the way the theme draws a progress bar: a pill for the standard theme and a frosted one for Glass, a
 * well of blocks for Classic, a framed bar of green ones for Millennium, and text for Terminal. Green,
 * or full, once everything under it is done.
 */
@Composable
internal fun ProgressPill(progress: Progress, percent: Boolean, modifier: Modifier = Modifier) {
    val complete = progress.total > 0 && progress.done >= progress.total
    val fraction = if (progress.total == 0) 0f else (progress.done.toFloat() / progress.total).coerceIn(0f, 1f)
    val label = if (percent) "${progress.percent}%" else "${progress.done}/${progress.total}"
    val description = stringResource(Res.string.editor_progress_done, label)
    val described = modifier.semantics(mergeDescendants = true) { contentDescription = description }
    when (LocalAppTheme.current) {
        AppTheme.Standard -> MaterialPill(fraction, label, complete, glass = false, described)
        AppTheme.Glass -> MaterialPill(fraction, label, complete, glass = true, described)
        AppTheme.Classic -> ClassicProgress(fraction, label, described)
        AppTheme.Millennium -> MillenniumProgress(fraction, label, described)
        AppTheme.Terminal -> TerminalProgress(fraction, label, complete, described)
    }
}

/** A capsule of the bar's colour, faint; for Glass, of frosted white edged in a brighter one. */
@Composable
private fun MaterialPill(fraction: Float, label: String, complete: Boolean, glass: Boolean, modifier: Modifier) {
    val color = if (complete) OrgColors.todo else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(50)
    Surface(
        color = if (glass) GlassColors.pane else color.copy(alpha = 0.10f),
        shape = shape,
        modifier = if (glass) modifier.border(1.dp, GlassColors.edge, shape) else modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            LinearProgressIndicator(
                progress = { fraction },
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                drawStopIndicator = {},
                modifier = Modifier.width(32.dp).height(4.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

/**
 * The 90s bar: a grey well, sunk into the page, filled from the left with blocks of the accent, and
 * the count beside it in plain black. On white, as the title is, so a group box's edge does not run
 * through it.
 */
@Composable
private fun ClassicProgress(fraction: Float, label: String, modifier: Modifier) {
    Row(modifier.background(ClassicColors.well).padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(46.dp).height(12.dp).background(ClassicColors.face).bevel(Bevel.ThinSunken)
                .padding(2.dp).drawBehind { blocks(fraction, ClassicColors.mark, block = 4.dp, gap = 1.dp) },
        )
        Text(label, style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, color = ClassicColors.ink), modifier = Modifier.padding(start = 5.dp))
    }
}

/** Around 2000: a rounded white trough in a grey frame, filled with green blocks lit along their middle. */
@Composable
private fun MillenniumProgress(fraction: Float, label: String, modifier: Modifier) {
    val shape = RoundedCornerShape(3.dp)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(48.dp).height(12.dp).clip(shape).background(MillenniumColors.well).border(1.dp, MillenniumColors.frame, shape)
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .drawBehind { blocks(fraction, MILLENNIUM_GREEN, block = 5.dp, gap = 1.dp) },
        )
        Text(
            label,
            style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = MillenniumColors.paneTitle),
            modifier = Modifier.padding(start = 5.dp),
        )
    }
}

/** A terminal's bar is text: `[###-----] 2/5`, what is done lit, what is left dim. */
@Composable
private fun TerminalProgress(fraction: Float, label: String, complete: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val lit = if (complete) OrgColors.todo else colors.primary
    val filled = (fraction * TERMINAL_CELLS).roundToInt().let { if (fraction > 0f && it == 0) 1 else it }
    val dim = SpanStyle(color = colors.onSurfaceVariant)
    val text = buildAnnotatedString {
        withStyle(dim) { append('[') }
        withStyle(SpanStyle(color = lit)) { append("#".repeat(filled)) }
        withStyle(dim) { append("-".repeat(TERMINAL_CELLS - filled)); append("] ") }
        withStyle(SpanStyle(color = lit, fontWeight = FontWeight.Bold)) { append(label) }
    }
    Text(text, style = TextStyle(fontFamily = ThemeFonts.monospace, fontSize = 12.sp, lineHeight = 16.sp), modifier = modifier)
}

/**
 * Fills [fraction] of the space with blocks of [color], [block] wide and [gap] apart, as the bars of
 * the 90s and of 2000 were: only whole blocks, and at least one as soon as anything is done. The
 * middle third of each is lit when [color] is Millennium's green.
 */
private fun DrawScope.blocks(fraction: Float, color: Color, block: Dp, gap: Dp) {
    val w = block.toPx()
    val step = w + gap.toPx()
    val count = floor((size.width + gap.toPx()) / step).toInt().coerceAtLeast(1)
    val shown = (fraction * count).roundToInt().let { if (fraction > 0f && it == 0) 1 else it }.coerceAtMost(count)
    val fill = if (color == MILLENNIUM_GREEN) {
        Brush.verticalGradient(listOf(color, Color(0xFF8BE68F), color))
    } else null
    for (i in 0 until shown) {
        val topLeft = Offset(i * step, 0f)
        val blockSize = Size(w, size.height)
        if (fill != null) drawRoundRect(fill, topLeft, blockSize, CornerRadius(1.dp.toPx()))
        else drawRect(color, topLeft, blockSize)
    }
}

private val MILLENNIUM_GREEN = Color(0xFF2EBA35)
private const val TERMINAL_CELLS = 8

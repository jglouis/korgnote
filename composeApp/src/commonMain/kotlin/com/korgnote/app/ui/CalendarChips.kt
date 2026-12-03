package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.korgnote.common.org.agenda.AgendaKind
import com.korgnote.common.org.agenda.AgendaOccurrence
import com.korgnote.common.org.agenda.DaySpan
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.cal_status_prefix
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/** One lane of [bars] across a row of [days] columns, each bar as wide as the days it crosses. */
@Composable
internal fun BarLane(bars: List<RangeBar>, days: Int, modifier: Modifier = Modifier, bar: @Composable (RangeBar) -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        var column = 0
        for (each in bars.sortedBy { it.first }) {
            if (each.first > column) Spacer(Modifier.weight((each.first - column).toFloat()))
            Box(Modifier.weight((each.last - each.first + 1).toFloat())) { bar(each) }
            column = each.last + 1
        }
        if (column < days) Spacer(Modifier.weight((days - column).toFloat()))
    }
}

/**
 * A multi-day range over the days of a row, its title across all of them. Rounded where it starts
 * and ends, square where it goes on past the row.
 */
@Composable
internal fun RangeBarChip(
    bar: RangeBar,
    keywordColor: Color?,
    maxLines: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val occurrence = bar.occurrence
    val accent = occurrence.entry.kind.accent()
    val sizes = LocalCalendarSizes.current
    // A theme of its own paints its chips its own way, whole and with no edge.
    themedChipPaint(occurrence, keywordColor)?.let { paint ->
        ThemedChipText(
            occurrence, paint, compact = true, maxLines,
            modifier
                .fillMaxWidth()
                .padding(start = if (bar.continuesBefore) 0.dp else 1.dp, end = if (bar.continuesAfter) 0.dp else 1.dp)
                .chipPainted(paint)
                .clickable(onClick = onOpen)
                .dimmedIfDone(occurrence),
        )
        return
    }
    val r = 3.dp
    val start = if (bar.continuesBefore) 0.dp else r
    val end = if (bar.continuesAfter) 0.dp else r
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = if (bar.continuesBefore) 0.dp else 1.dp, end = if (bar.continuesAfter) 0.dp else 1.dp)
            .clip(RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end))
            .background(accent.copy(alpha = 0.18f))
            .keywordEdge(keywordColor)
            .clickable(onClick = onOpen)
            .dimmedIfDone(occurrence)
            .padding(start = if (keywordColor != null) KEYWORD_EDGE + 2.dp else 3.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = occurrence.headline(keywordColor = keywordColor, titleOnly = true),
            modifier = Modifier.keywordDescription(occurrence, titleOnly = true),
            fontSize = sizes.chipFont,
            lineHeight = sizes.chipLine,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * An entry in the all-day strip or a month cell: its colour, and as much of its title as fits.
 *
 * A day of a multi-day range, in the day view, is squared off on the sides where the range goes on.
 * The week and the month draw a range as one [RangeBarChip] across its days instead.
 */
@Composable
internal fun EventChip(
    occurrence: AgendaOccurrence,
    today: LocalDate,
    keywordColor: Color?,
    onOpen: () -> Unit,
    compact: Boolean = false,
    maxLines: Int = 1,
) {
    themedChipPaint(occurrence, keywordColor)?.let { paint ->
        var menu by remember { mutableStateOf(false) }
        Box {
            EntryMenu(occurrence.entry.file, occurrence.entry.headingOffset, occurrence.entry.todo, menu, onDismiss = { menu = false }, entry = occurrence.entry)
            ThemedChipText(
                occurrence, paint, compact, if (occurrence.span == DaySpan.Single) maxLines else 1,
                Modifier.fillMaxWidth().padding(horizontal = 1.dp).chipPainted(paint).openOrMenu(onOpen) { menu = true }.dimmedIfDone(occurrence),
            )
        }
        return
    }
    val accent = occurrence.entry.kind.accent()
    val status = occurrence.status(today)?.label()
    val sizes = LocalCalendarSizes.current
    val r = 3.dp
    val (shape, inset) = when (occurrence.span) {
        DaySpan.Single -> RoundedCornerShape(r) to PaddingValues(horizontal = 1.dp)
        DaySpan.Start -> RoundedCornerShape(topStart = r, bottomStart = r) to PaddingValues(start = 1.dp)
        DaySpan.Middle -> RectangleShape to PaddingValues()
        DaySpan.End -> RoundedCornerShape(topEnd = r, bottomEnd = r) to PaddingValues(end = 1.dp)
    }
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(inset)
            .clip(shape)
            .background(accent.copy(alpha = 0.18f))
            .keywordEdge(keywordColor)
            .openOrMenu(onOpen) { menu = true }
            .dimmedIfDone(occurrence)
            .padding(
                start = if (keywordColor != null) KEYWORD_EDGE + 2.dp else 3.dp,
                end = 3.dp,
                top = if (compact) 0.dp else 2.dp,
                bottom = if (compact) 0.dp else 2.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryMenu(occurrence.entry.file, occurrence.entry.headingOffset, occurrence.entry.todo, menu, onDismiss = { menu = false }, entry = occurrence.entry)
        if (!compact) {
            Icon(occurrence.entry.kind.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(sizes.icon))
            Spacer(Modifier.width(2.dp))
        }
        Text(
            text = when {
                !compact && status != null && occurrence.entry.kind == AgendaKind.Deadline ->
                    occurrence.headline(prefix = stringResource(Res.string.cal_status_prefix, status), keywordColor = keywordColor)
                else -> occurrence.headline(keywordColor = keywordColor, titleOnly = compact)
            },
            modifier = Modifier.keywordDescription(occurrence, compact),
            fontSize = if (compact) sizes.chipFont else sizes.dayChipFont,
            lineHeight = if (compact) sizes.chipLine else sizes.dayChipLine,
            color = MaterialTheme.colorScheme.onSurface,
            // A range is one line on every day it crosses, so its bar stays straight.
            maxLines = if (occurrence.span == DaySpan.Single) maxLines else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A themed chip's words: the title, in the chip's own colour. */
@Composable
private fun ThemedChipText(occurrence: AgendaOccurrence, paint: ChipPaint, compact: Boolean, maxLines: Int, modifier: Modifier) {
    val sizes = LocalCalendarSizes.current
    Text(
        text = occurrence.headline(titleOnly = true).text,
        modifier = modifier.keywordDescription(occurrence, titleOnly = true).padding(horizontal = 2.dp, vertical = if (compact) 0.dp else 2.dp),
        fontSize = if (compact) sizes.chipFont * 0.9f else sizes.dayChipFont,
        lineHeight = if (compact) sizes.chipLine else sizes.dayChipLine,
        color = paint.content,
        fontWeight = if (paint.bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun DayNumber(date: LocalDate, isToday: Boolean, dim: Boolean = false) {
    val sizes = LocalCalendarSizes.current
    val theme = LocalAppTheme.current
    // At the start of its cell, today's in a small block of the accent, as desktop calendars had it.
    if (theme.dayNumberAtStart) {
        val colors = MaterialTheme.colorScheme
        Box(Modifier.height(sizes.dayNumber).fillMaxWidth().padding(start = 2.dp, top = 2.dp), contentAlignment = Alignment.TopStart) {
            Text(
                date.day.toString(),
                fontSize = sizes.dayNumberFont * 0.92f,
                lineHeight = sizes.dayNumberFont * 1.3f,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isToday -> colors.onPrimary
                    dim -> colors.onSurface.copy(alpha = 0.55f)
                    else -> colors.onSurface
                },
                modifier = Modifier
                    .then(if (isToday) Modifier.background(if (theme == AppTheme.Millennium) MillenniumColors.selection else colors.primary, RoundedCornerShape(if (theme == AppTheme.Millennium) 2.dp else 0.dp)) else Modifier)
                    .padding(horizontal = 3.dp),
            )
        }
        return
    }
    Box(
        Modifier
            .size(sizes.dayNumber)
            .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.day.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontSize = sizes.dayNumberFont,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                dim -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

// Previews
// -----------------------

/**
 * The pieces a day, a week and a month are made of, from the made-up week of 15 September 2025:
 * day numbers (today, a day of another month), a chip of each kind, the compact chips a month cell
 * shows, and the holidays as one bar across the week.
 */
@Composable
private fun CalendarChipsPreview(dark: Boolean) = PreviewTheme(dark) {
    val agenda = previewCalendarAgenda()
    val today = calendarPreviewToday
    val colors = rememberKeywordColors(agenda)
    val chips = agenda.shownOn(today, today, showDone = true).filter { it.isAllDay } +
        agenda.shownOn(LocalDate(2025, 9, 16), today, showDone = true)
    val week = (0 until 7).map { agenda.monthDay(today.plus(it, DateTimeUnit.DAY), showDone = true) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayNumber(LocalDate(2025, 8, 31), isToday = false, dim = true)
            DayNumber(LocalDate(2025, 9, 14), isToday = false)
            DayNumber(today, isToday = true)
            DayNumber(LocalDate(2025, 9, 16), isToday = false)
        }
        for (each in chips) EventChip(each, today, colors.of(each.entry), onOpen = {})
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (each in chips.take(3)) {
                Box(Modifier.width(72.dp)) { EventChip(each, today, colors.of(each.entry), onOpen = {}, compact = true) }
            }
        }
        BarLane(layoutRangeBars(week), days = 7, Modifier.padding(top = 8.dp)) { bar ->
            RangeBarChip(bar, colors.of(bar.occurrence.entry), maxLines = 1, onOpen = {})
        }
    }
}

@Preview(name = "Light")
@Composable
private fun CalendarChipsLightPreview() = CalendarChipsPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarChipsDarkPreview() = CalendarChipsPreview(dark = true)

@Preview
@Composable
private fun CalendarChipsThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarChipsPreview(dark = false) }

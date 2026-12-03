package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.korgnote.common.org.agenda.*
import korgnote.composeapp.generated.resources.*
import kotlinx.datetime.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// --- Agenda list -------------------------------------------------------------------------------

/**
 * The `org-agenda` view: what is overdue, then a week of days with what is on each.
 */
@Composable
fun AgendaListView(
    agenda: AgendaIndex,
    from: LocalDate,
    today: LocalDate,
    showDone: Boolean,
    onOpen: (AgendaOccurrence) -> Unit,
    modifier: Modifier = Modifier,
    /** Whether a day with nothing on it may yet have something, the notes still being read. */
    stillReading: Boolean = false,
    /** What a running clock counts to in the report; the start of [today] when not given. */
    now: LocalDateTime = LocalDateTime(today, LocalTime(0, 0)),
    /** Opens the TODO list, from the row at the top that counts them. */
    onShowTodos: () -> Unit = {},
    /** What the agenda is narrowed to; a tap on a keyword or a tag adds it, or takes it away. */
    filter: AgendaFilter = AgendaFilter.NONE,
    onFilterChange: ((AgendaFilter) -> Unit)? = null,
) {
    val sections = remember(agenda, from, today, showDone) { agenda.agendaList(from, AGENDA_LIST_DAYS, today, showDone) }
    val last = from.plus(AGENDA_LIST_DAYS - 1, DateTimeUnit.DAY)
    val report = remember(agenda, from, now) { agenda.clocks.report(from, last, now) }
    val keywordColors = rememberKeywordColors(agenda)
    val theme = LocalAppTheme.current
    // Folded each time the agenda is opened: the backlog is there when asked for, not in the way.
    var showOlderOverdue by rememberSaveable { mutableStateOf(false) }
    // The notes come in after the list is first drawn, and a list keeps its first item where it is: the
    // TODOs row and what is overdue, arriving above today, would start out of sight. Until the list
    // is scrolled by hand, it stays at its top.
    val listState = rememberLazyListState()
    var scrolledByHand by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) scrolledByHand = true }
    LaunchedEffect(agenda.todos.isNotEmpty(), sections.firstOrNull()?.date) {
        if (!scrolledByHand) listState.scrollToItem(0)
    }
    LazyColumn(state = listState, modifier = modifier.fillMaxSize().testTag("agendaList")) {
        // One line, whatever the week holds: the list itself is a page of its own.
        if (agenda.todos.isNotEmpty()) {
            item(key = "todos") { TodosRow(agenda.todos.size, onShowTodos) }
        }
        for ((sectionIndex, section) in sections.withIndex()) {
            item(key = "header-${section.date}") {
                val date = section.date
                val isToday = date == today
                // A theme of its own draws the day's line its own way, as it does the rows under it.
                if (theme.ownsAgendaRows) {
                    ThemedAgendaDayHeader(
                        text = date?.let { "${it.dayOfWeek.displayName().capitalised()} ${it.day} ${it.month.displayName()}" }
                            ?: stringResource(Res.string.cal_overdue),
                        isToday = isToday,
                        overdue = date == null,
                        first = sectionIndex == 0 && agenda.todos.isEmpty(),
                    )
                    return@item
                }
                Text(
                    text = when {
                        date == null -> stringResource(Res.string.cal_overdue)
                        else -> "${date.dayOfWeek.displayName().capitalised()} ${date.day} ${date.month.displayName()}" +
                            if (isToday) " · ${stringResource(Res.string.cal_today)}" else ""
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isToday || date == null) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        date == null -> MaterialTheme.colorScheme.error
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp, start = 4.dp),
                )
            }
            if (section.occurrences.isEmpty()) {
                item(key = "empty-${section.date}") {
                    Text(
                        stringResource(if (stillReading) Res.string.cal_still_reading else Res.string.cal_nothing_planned),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.fillMaxWidth().agendaGroup(theme, GroupPart.Bottom).padding(start = 4.dp, bottom = if (theme == AppTheme.Glass) 16.dp else 4.dp),
                    )
                }
            }
            // Room for a time only on a day that has one: a column of nothing but icons would push
            // every title a third of the way across.
            val leading = if (section.occurrences.any { it.timeLabel() != null }) 88.dp else 24.dp
            // A backlog of weeks would stand between the top and today: what is more than a week late
            // is folded under one row, and a tap lists it.
            val (listed, folded) = if (section.date == null) section.occurrences.splitOverdue(today) else section.occurrences to emptyList()
            // The time as well: a stamp repeating by the hour lands on one day several times.
            // [closes] for the rows the day ends with: the last of them closes its pane, where a theme draws one.
            fun rows(occurrences: List<AgendaOccurrence>, closes: Boolean) =
                itemsIndexed(occurrences, key = { _, it -> "${section.date}-${it.entry.file}-${it.entry.stamp.range.first}-${it.date}-${it.time}" }) { index, it ->
                    if (theme.ownsAgendaRows) ThemedAgendaRow(
                        it, today, keywordColors.of(it.entry),
                        onKeyword = onFilterChange?.let { change -> { keyword: String -> change(filter.toggleKeyword(keyword)) } },
                        onTag = onFilterChange?.let { change -> { tag: String -> change(filter.toggleTag(tag)) } },
                        onOpen = { onOpen(it) },
                        last = closes && index == occurrences.lastIndex,
                    ) else AgendaRow(
                        it, today, leading, keywordColors.of(it.entry),
                        onKeyword = onFilterChange?.let { change -> { keyword: String -> change(filter.toggleKeyword(keyword)) } },
                        onTag = onFilterChange?.let { change -> { tag: String -> change(filter.toggleTag(tag)) } },
                        onOpen = { onOpen(it) },
                    )
                }
            rows(listed, closes = folded.isEmpty())
            if (folded.isNotEmpty()) {
                // Above what it folds, so it stays where it was tapped: under them, folding a long
                // backlog took away the rows the list was scrolled to, and left it days past today.
                item(key = "overdue-older") {
                    Box(Modifier.agendaGroup(theme, if (showOlderOverdue) GroupPart.Middle else GroupPart.Bottom)) {
                        OlderOverdueRow(folded.size, shown = showOlderOverdue) { showOlderOverdue = !showOlderOverdue }
                    }
                }
                if (showOlderOverdue) rows(folded, closes = true)
            }
        }
        if (report.isNotEmpty()) {
            item(key = "clocked") { ClockReport(report, from, last) }
        }
    }
}

/**
 * Emacs's agenda clock report: the time clocked in the days shown, by note and heading, and the
 * total. A tap on a heading opens it; a heading whose clock runs is lit, its time still going up.
 */
@Composable
internal fun ClockReport(report: List<ClockedTotal>, from: LocalDate, to: LocalDate, onOpened: () -> Unit = {}) {
    val actions = LocalCalendarActions.current
    val accent = clockedAccent()
    Column(Modifier.fillMaxWidth().padding(top = if (from == to) 0.dp else 24.dp, bottom = 8.dp).testTag("clockReport")) {
        Row(Modifier.padding(start = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.cal_clocked_report), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            if (from == to) shortDay(from) else stringResource(Res.string.cal_clocked_period, shortDay(from), shortDay(to)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(start = 26.dp, bottom = 8.dp),
        )
        for ((file, totals) in report.groupBy { it.file }) {
            Text(
                file.substringAfterLast('/'),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
            )
            for (total in totals) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = actions != null) {
                            actions?.open(total.file, total.headingOffset)
                            onOpened()
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(3.dp).height(20.dp).background(accent, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (total.todo?.let { "$it " } ?: "") + buildOrgInlineString(total.title, viewMode = true).text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (total.running) Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        clockDuration(total.minutes),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (total.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 6.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp)) {
            Text(
                stringResource(Res.string.cal_clocked_total),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = 11.dp),
            )
            Text(clockDuration(report.sumOf { it.minutes }), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * The row under the recent overdue entries that folds those more than a week late: how many there
 * are, and a tap to list them under it, or to fold them again.
 */
@Composable
private fun OlderOverdueRow(count: Int, shown: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag("overdueOlder"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            pluralStringResource(if (shown) Res.plurals.cal_overdue_older_hide else Res.plurals.cal_overdue_older_show, count, count, OVERDUE_RECENT_DAYS),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f).padding(start = 11.dp),
        )
        Icon(
            if (shown) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

/** `Mon 2 Nov`, in the language the app is shown in. */
@Composable
internal fun shortDay(date: LocalDate): String = "${date.dayOfWeek.shortName()} ${date.day} ${date.month.shortName()}"


@Composable
private fun AgendaRow(
    occurrence: AgendaOccurrence,
    today: LocalDate,
    leading: Dp,
    keywordColor: Color?,
    onKeyword: ((String) -> Unit)?,
    onTag: ((String) -> Unit)?,
    onOpen: () -> Unit,
) {
    val accent = occurrence.entry.kind.accent()
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .openOrMenu(onOpen) { menu = true }
            .dimmedIfDone(occurrence)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryMenu(occurrence.entry.file, occurrence.entry.headingOffset, occurrence.entry.todo, menu, onDismiss = { menu = false }, entry = occurrence.entry)
        Box(Modifier.width(3.dp).height(36.dp).background(accent, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.width(leading)) {
            val time = occurrence.timeLabel()
            if (time != null) {
                Text(time, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            } else {
                Icon(occurrence.entry.kind.icon(), contentDescription = occurrence.entry.kind.label(), tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            occurrence.status(today)?.let {
                Text(it.label(), style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
            }
            Text(
                occurrence.headline(keywordColor = keywordColor, onKeyword = onKeyword),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (occurrence.entry.tags.isNotEmpty()) {
                TagChips(
                    occurrence.entry.tags,
                    Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    onTag = onTag,
                    tagClickLabel = { stringResource(Res.string.cal_filter_by, it) },
                )
            }
        }
    }
}

// Previews
// -----------------------

/** The made-up week from Monday 15 September 2025: the TODOs row, what is overdue, then each day. */
@Composable
private fun AgendaListPreview(dark: Boolean) = PreviewTheme(dark) {
    AgendaListView(
        agenda = previewCalendarAgenda(),
        from = calendarPreviewToday,
        today = calendarPreviewToday,
        showDone = true,
        onOpen = {},
        now = calendarPreviewNow,
        onFilterChange = {},
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Preview(name = "Light")
@Composable
private fun AgendaListLightPreview() = AgendaListPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun AgendaListDarkPreview() = AgendaListPreview(dark = true)

@Preview
@Composable
private fun AgendaListThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { AgendaListPreview(dark = false) }

/** The week's clock report, at the foot of the agenda: a finished clock and one still running. */
@Composable
private fun ClockReportPreview(dark: Boolean) = PreviewTheme(dark) {
    val from = calendarPreviewToday.plus(-3, DateTimeUnit.DAY)
    val to = calendarPreviewToday.plus(3, DateTimeUnit.DAY)
    Column(Modifier.padding(horizontal = 12.dp)) {
        ClockReport(previewCalendarAgenda().clocks.report(from, to, calendarPreviewNow), from, to)
    }
}

@Preview(name = "Light")
@Composable
private fun ClockReportLightPreview() = ClockReportPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun ClockReportDarkPreview() = ClockReportPreview(dark = true)

@Preview
@Composable
private fun ClockReportThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { ClockReportPreview(dark = false) }

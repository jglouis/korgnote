package com.korgnote.app.ui

import com.korgnote.common.org.agenda.AgendaIndex
import com.korgnote.common.org.agenda.ClockedPiece
import com.korgnote.common.org.agenda.AgendaKind
import com.korgnote.common.org.agenda.AgendaOccurrence
import com.korgnote.common.org.agenda.DaySpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/*
 * What the calendar views show, worked out without Compose so it can be tested as plain functions:
 * which occurrences a view shows on a day, how timed ones share the width of an hour grid, how the
 * agenda list is grouped, and how an occurrence describes itself.
 */

enum class CalendarMode {
    Agenda, Day, Week, Month;

    fun next(date: LocalDate): LocalDate = when (this) {
        Day -> date.plus(1, DateTimeUnit.DAY)
        Agenda, Week -> date.plus(7, DateTimeUnit.DAY)
        Month -> date.plus(1, DateTimeUnit.MONTH)
    }

    fun prev(date: LocalDate): LocalDate = when (this) {
        Day -> date.minus(1, DateTimeUnit.DAY)
        Agenda, Week -> date.minus(7, DateTimeUnit.DAY)
        Month -> date.minus(1, DateTimeUnit.MONTH)
    }

    /**
     * [periods] steps of [next] from [date], or of [prev] when negative — counted from [date] in one
     * go, so the 31st three months on is the 31st again where that month has one, not wherever
     * stepping through a shorter month in between left it.
     */
    fun shift(date: LocalDate, periods: Int): LocalDate = when (this) {
        Day -> date.plus(periods, DateTimeUnit.DAY)
        Agenda, Week -> date.plus(7 * periods, DateTimeUnit.DAY)
        Month -> date.plus(periods, DateTimeUnit.MONTH)
    }
}

/** How many days the agenda list shows from its first day: a week, as `org-agenda` does. */
const val AGENDA_LIST_DAYS = 7

/** Monday of this date's week. */
fun LocalDate.startOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

/**
 * The weeks a month grid shows for [date]'s month, Monday first: those with a day of the month in
 * them and no more, since a week of next month's days only would take room from the month's own.
 */
fun monthWeeks(date: LocalDate): List<List<LocalDate>> {
    val first = LocalDate(date.year, date.month, 1)
    val start = first.startOfWeek()
    val weeks = start.daysUntil(first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)) / 7 + 1
    return (0 until weeks).map { week -> (0 until 7).map { start.plus(week * 7 + it, DateTimeUnit.DAY) } }
}

/**
 * The occurrences a day view, a week column or the agenda list shows on [date].
 *
 * A deadline's advance warning is shown on today only, as in `org-agenda`: the engine gives one
 * for every day of the warning period, and repeating it on each of those days would only say the
 * same thing seven times. Everything overdue is carried to today by the engine already.
 */
fun AgendaIndex.shownOn(date: LocalDate, today: LocalDate, showDone: Boolean): List<AgendaOccurrence> =
    on(date).filter { occurrence ->
        val warning = (occurrence.daysUntilDeadline ?: 0) > 0
        (!warning || date == today) && (showDone || !occurrence.entry.done)
    }

/**
 * What the month grid shows on [date]: each entry on its own date only. A month cell has room for
 * what happens that day, not for reminders about other days.
 */
fun AgendaIndex.monthDay(date: LocalDate, showDone: Boolean): List<AgendaOccurrence> =
    on(date).filter { it.isOnOwnDate && (showDone || !it.entry.done) }

/**
 * True when an occurrence belongs in the all-day strip rather than on the hour grid: it has no
 * time, or it is a day of a multi-day range — drawn as one bar across its days, the way calendars
 * draw a trip, rather than as a block from its start time to midnight.
 */
val AgendaOccurrence.isAllDay: Boolean get() = time == null || span != DaySpan.Single

// --- The hour grid -----------------------------------------------------------------------------

/**
 * The shortest a timed entry is drawn: one without an end time, or a fifteen-minute stand-up,
 * still needs room for its title. Overlap is judged on the drawn extent, since that is what could
 * cover another block.
 */
const val MIN_EVENT_MINUTES = 30

/**
 * A timed occurrence placed on the hour grid: its vertical extent in minutes since midnight, and
 * which of [columns] side-by-side columns it takes, so that overlapping events share the width
 * instead of covering each other.
 */
data class TimedBlock(
    val occurrence: AgendaOccurrence,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columns: Int,
)

private val LocalTime.minuteOfDay get() = hour * 60 + minute

/** A clocked stretch placed on the hour grid beside the timed entries, as a [TimedBlock] is. */
data class ClockedBlock(
    val piece: ClockedPiece,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columns: Int,
)

/** A day on the hour grid: its timed entries, and what was clocked, side by side where they overlap. */
data class DayLayout(val events: List<TimedBlock>, val clocked: List<ClockedBlock>)

/**
 * The shortest a clocked stretch is drawn. Shorter than an event's: a clock is often stopped after
 * a few minutes and the next started, and those should sit one under the other, not side by side.
 */
const val MIN_CLOCKED_MINUTES = 15

/**
 * Lays out a day's timed occurrences.
 *
 * Events that overlap, directly or through a chain of others, form a cluster; each event takes the
 * leftmost column free at its start, and every event in a cluster is as wide as the cluster's
 * column count allows. It is the layout most calendars use, and it never lets two blocks overlap.
 */
fun layoutTimed(occurrences: List<AgendaOccurrence>): List<TimedBlock> = layoutDay(occurrences, emptyList()).events

/**
 * [layoutTimed], with the [clocked] stretches of the day laid out among the events: a meeting and
 * the work clocked during it share the width, as two meetings would.
 */
fun layoutDay(occurrences: List<AgendaOccurrence>, clocked: List<ClockedPiece>): DayLayout {
    class Item(val occurrence: AgendaOccurrence?, val piece: ClockedPiece?, val start: Int, val end: Int)

    val items = occurrences.filter { !it.isAllDay }.map { occurrence ->
        val start = occurrence.time!!.minuteOfDay
        val end = maxOf(occurrence.endTime?.minuteOfDay ?: start, start + MIN_EVENT_MINUTES)
        Item(occurrence, null, start, end.coerceAtMost(24 * 60).coerceAtLeast(start + 1))
    } + clocked.map { piece ->
        val end = maxOf(piece.endMinute, piece.startMinute + MIN_CLOCKED_MINUTES)
        Item(null, piece, piece.startMinute, end.coerceAtMost(24 * 60).coerceAtLeast(piece.startMinute + 1))
    }

    val events = mutableListOf<TimedBlock>()
    val clocks = mutableListOf<ClockedBlock>()
    var cluster = mutableListOf<Pair<Item, Int>>()
    var clusterEnd = -1
    val columnEnds = mutableListOf<Int>()

    fun flush() {
        val columns = columnEnds.size
        cluster.forEach { (item, column) ->
            item.occurrence?.let { events += TimedBlock(it, item.start, item.end, column, columns) }
            item.piece?.let { clocks += ClockedBlock(it, item.start, item.end, column, columns) }
        }
        cluster = mutableListOf()
        columnEnds.clear()
    }

    // Events before clocks that start with them, so a meeting keeps the first column.
    for (item in items.sortedWith(compareBy({ it.start }, { -it.end }, { it.piece != null }))) {
        if (item.start >= clusterEnd) flush()
        val free = columnEnds.indexOfFirst { it <= item.start }
        val column = if (free >= 0) free.also { columnEnds[it] = item.end } else columnEnds.size.also { columnEnds += item.end }
        cluster += item to column
        clusterEnd = maxOf(clusterEnd, item.end)
    }
    flush()
    return DayLayout(events, clocks)
}

// --- The month's weeks -------------------------------------------------------------------------

/**
 * The heights of rows that need [natural] heights, to fill [total] between them: each as tall as it
 * needs, and the shorter ones raised to one level, as water fills a tray, until together they fill
 * it. Rows that need more than [total] already keep what they need, and whatever holds them scrolls.
 */
fun fillHeights(natural: List<Int>, total: Int): List<Int> {
    var room = total
    var rest = natural.size
    // The tallest keep their own height while it is over the level the rest would share.
    for (height in natural.sortedDescending()) {
        if (height <= room / rest) break
        room -= height
        rest--
    }
    val level = if (rest > 0) room / rest else 0
    return natural.map { maxOf(it, level) }
}

// --- Multi-day ranges --------------------------------------------------------------------------

/**
 * A multi-day range drawn as one bar over the days of a week row: from column [first] to [last] of
 * the days shown, on [lane] counting down from the top. [occurrence] is its first day on screen.
 *
 * [continuesBefore] and [continuesAfter] say the range goes on past the row, so the bar is squared
 * off on that side.
 */
data class RangeBar(
    val occurrence: AgendaOccurrence,
    val first: Int,
    val last: Int,
    val lane: Int,
    val continuesBefore: Boolean,
    val continuesAfter: Boolean,
) {
    val columns: IntRange get() = first..last
}

/**
 * The multi-day ranges among [days] — what each column of a row shows, in column order — as bars,
 * each in the topmost lane it fits in without covering another. A bar's title then has the width of
 * every day it crosses, where a chip per day had a day's.
 *
 * A range's days are known by their entry and by following on from one another, so a repeating
 * range that comes round twice in a row is two bars.
 */
fun layoutRangeBars(days: List<List<AgendaOccurrence>>): List<RangeBar> {
    class Open(val occurrence: AgendaOccurrence, val first: Int, var last: Int, var lastSpan: DaySpan)

    val bars = mutableListOf<Open>()
    days.forEachIndexed { column, occurrences ->
        for (occurrence in occurrences) {
            if (occurrence.span == DaySpan.Single) continue
            val continuing = if (occurrence.span == DaySpan.Start) null else bars.lastOrNull {
                it.occurrence.entry == occurrence.entry && it.last == column - 1 && it.lastSpan != DaySpan.End
            }
            if (continuing != null) {
                continuing.last = column
                continuing.lastSpan = occurrence.span
            } else {
                bars += Open(occurrence, column, column, occurrence.span)
            }
        }
    }
    // Earliest first, and of those the longest, so the long bars take the top lanes and keep them.
    val laneEnds = mutableListOf<Int>()
    return bars.sortedWith(compareBy<Open>({ it.first }, { -(it.last - it.first) })).map { bar ->
        val free = laneEnds.indexOfFirst { it < bar.first }
        val lane = if (free >= 0) free.also { laneEnds[it] = bar.last } else laneEnds.size.also { laneEnds += bar.last }
        RangeBar(
            occurrence = bar.occurrence,
            first = bar.first,
            last = bar.last,
            lane = lane,
            continuesBefore = bar.occurrence.span == DaySpan.Middle || bar.occurrence.span == DaySpan.End,
            continuesAfter = bar.lastSpan == DaySpan.Start || bar.lastSpan == DaySpan.Middle,
        )
    }
}

// --- The agenda list ---------------------------------------------------------------------------

/** A heading in the agenda list and what is under it. */
data class AgendaSection(
    /** Null for the overdue section, which is not a day. */
    val date: LocalDate?,
    val occurrences: List<AgendaOccurrence>,
)

/**
 * The agenda list for the [days] days from [from]: an overdue section first, when the range
 * includes today and anything is overdue, then one section per day that has something on it.
 * Today always has a section, even an empty one, so there is somewhere that says so.
 */
fun AgendaIndex.agendaList(from: LocalDate, days: Int, today: LocalDate, showDone: Boolean): List<AgendaSection> {
    val sections = mutableListOf<AgendaSection>()
    val range = (0 until days).map { from.plus(it, DateTimeUnit.DAY) }
    val overdue = if (today in range) shownOn(today, today, showDone).filter { it.isCarriedOver } else emptyList()
    if (overdue.isNotEmpty()) sections += AgendaSection(null, overdue)
    for (date in range) {
        val shown = shownOn(date, today, showDone).filter { !it.isCarriedOver }
        if (shown.isNotEmpty() || date == today) sections += AgendaSection(date, shown)
    }
    return sections
}

/**
 * How many days late an overdue entry may be and still be listed in the open: older ones are folded
 * under one row, so a long backlog does not stand between the agenda and today.
 */
const val OVERDUE_RECENT_DAYS = 7

/**
 * How many days late an entry carried over to [today] is, by the date it says it was due or
 * scheduled for; 0 for an entry that is not carried over.
 */
fun AgendaOccurrence.daysLate(today: LocalDate): Int = when {
    !isCarriedOver -> 0
    daysUntilDeadline != null -> -daysUntilDeadline!!
    else -> entry.stamp.start.daysUntil(today)
}

/**
 * The overdue section split in two: what is at most [OVERDUE_RECENT_DAYS] days late, listed, and the
 * older backlog, folded until asked for. Each keeps the section's order.
 */
fun List<AgendaOccurrence>.splitOverdue(today: LocalDate): Pair<List<AgendaOccurrence>, List<AgendaOccurrence>> =
    partition { it.daysLate(today) <= OVERDUE_RECENT_DAYS }

/**
 * The hour a grid of [dates] opens scrolled to: an hour before now on today, or the day's start, but
 * never below the first timed entry on screen: an early meeting scrolled out of sight is a meeting
 * missed. Clocked time from a stretch begun the day before starts no earlier for it.
 */
fun initialHour(
    dates: List<LocalDate>,
    shown: Map<LocalDate, List<AgendaOccurrence>>,
    clocked: Map<LocalDate, List<ClockedPiece>>,
    now: LocalDateTime,
    dayStartHour: Int,
): Int {
    val firstEvent = (
        dates.flatMap { shown.getValue(it) }.filter { !it.isAllDay }.map { it.time!!.hour } +
            dates.flatMap { date -> clocked.getValue(date).filter { it.span.start.date == date } }.map { it.startMinute / 60 }
        ).minOrNull()
    val preferred = if (now.date in dates) (now.hour - 1).coerceAtLeast(0) else dayStartHour
    return minOf(preferred, firstEvent ?: preferred)
}

// --- How an occurrence describes itself --------------------------------------------------------

/** `10:00`, or `10:00–11:30` when it has an end time; null when it has no time. */
fun AgendaOccurrence.timeLabel(): String? = time?.let { start ->
    endTime?.let { "${start.hhmm()}–${it.hhmm()}" } ?: start.hhmm()
}

fun LocalTime.hhmm(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

/** What [status] says, before it is put in the words of the language the app is shown in. */
sealed interface AgendaStatus {
    data object Deadline : AgendaStatus
    data class DueIn(val days: Int) : AgendaStatus
    data class Overdue(val days: Int) : AgendaStatus
    data class ScheduledAgo(val days: Int) : AgendaStatus
    data object Closed : AgendaStatus
    data object Starts : AgendaStatus
    data object Continues : AgendaStatus
    data object Ends : AgendaStatus
}

/**
 * What kind of date this is and how it stands relative to today, as `org-agenda` says it:
 * a deadline, due in 3 days, scheduled 2 days ago, or which day of a range it is — or null for a
 * plain appointment or scheduled item on its own day, where the date says it all.
 */
fun AgendaOccurrence.status(today: LocalDate): AgendaStatus? {
    val until = daysUntilDeadline
    return when (entry.kind) {
        AgendaKind.Deadline -> when {
            until == null || until == 0 -> AgendaStatus.Deadline
            until > 0 -> AgendaStatus.DueIn(until)
            else -> AgendaStatus.Overdue(-until)
        }

        AgendaKind.Scheduled -> if (isCarriedOver) {
            AgendaStatus.ScheduledAgo(entry.stamp.start.daysUntil(today))
        } else spanStatus()

        AgendaKind.Closed -> AgendaStatus.Closed
        AgendaKind.Timestamp -> spanStatus()
    }
}

/** Where in a multi-day range this day is, or null for a single day. */
private fun AgendaOccurrence.spanStatus(): AgendaStatus? = when (span) {
    DaySpan.Single -> null
    DaySpan.Start -> AgendaStatus.Starts
    DaySpan.Middle -> AgendaStatus.Continues
    DaySpan.End -> AgendaStatus.Ends
}

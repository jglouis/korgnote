package com.korgnote.app.ui

import korgnote.composeapp.generated.resources.cal_go_to_date
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.korgnote.app.widgets.CalendarTarget
import com.korgnote.common.org.agenda.*
import korgnote.composeapp.generated.resources.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.floor
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes


/**
 * The calendar: an agenda list, a day, a week or a month, all drawn from the same [agenda].
 *
 * [now] is a parameter so a test or a preview can say what time it is; the app leaves it to the
 * clock, read again every minute so the "now" line moves and today changes at midnight.
 */
@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    agenda: AgendaIndex = AgendaIndex.EMPTY,
    onOpenEntry: (AgendaEntry) -> Unit = {},
    initialMode: CalendarMode? = null,
    initialAnchorDate: LocalDate? = null,
    /** The view and the period now shown, each time either changes: for the app to open on again. */
    onViewChanged: (CalendarMode, LocalDate) -> Unit = { _, _ -> },
    now: LocalDateTime? = null,
    headerActions: @Composable () -> Unit = {},
    /**
     * What the screen keeps clear of at its top when it starts at the top of the window, under the
     * status bar: a theme of its own draws a bar there, as a note has one (see [ThemedCalendarHeader]).
     */
    chromeInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    /** Whether the notes are still being read, so that a day with nothing on it may yet have something. */
    stillReading: Boolean = false,
    /** What a long-press on an entry does to its heading — its clock, its keyword — and opening clocked time. */
    actions: CalendarActions? = null,
    /** Opens the note a TODO is in, at its heading. */
    onOpenTodo: (TodoEntry) -> Unit = {},
    /**
     * What the calendar is narrowed to, and whether the TODO list is open: held by the app when it
     * gives them, so that both are still there on coming back from a note opened from them.
     */
    filterState: MutableState<AgendaFilter>? = null,
    todosOpenState: MutableState<Boolean>? = null,
) = CompositionLocalProvider(LocalCalendarActions provides actions) {
    val clock by produceState(now ?: currentDateTime(), now) {
        if (now != null) return@produceState
        while (true) {
            delay(1.minutes)
            value = currentDateTime()
        }
    }
    val today = clock.date
    // The index is built when the notes change, and nothing need change overnight: what is carried
    // over and warned of follows this clock, not the day the index was built on.
    val ownFilter = rememberSaveable(stateSaver = AgendaFilterSaver) { mutableStateOf(AgendaFilter.NONE) }
    val ownTodosOpen = rememberSaveable { mutableStateOf(false) }
    var filter by (filterState ?: ownFilter)
    var todosOpen by (todosOpenState ?: ownTodosOpen)
    var filtering by remember { mutableStateOf(false) }
    val agendaToday = remember(agenda, today, filter) { agenda.asOf(today).filtered(filter) }
    // Saved, as is the tab: turning the phone recreates the activity, and turning it to see more of
    // the calendar should not lose the place in it.
    var mode by rememberSaveable { mutableStateOf(initialMode ?: CalendarMode.Agenda) }
    // The period on the pager's middle page. Pages either side are the periods before and after it,
    // so a swipe moves under the finger and settles on whichever page it is let go nearest, as any
    // pager does; this only moves when the mode changes or Today jumps somewhere far.
    var base by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(initialAnchorDate ?: today) }
    // Finished entries are history, and a year of them buries what is still to do.
    var showDone by rememberSaveable { mutableStateOf(false) }
    // The date picker the title opens, to go straight to a day however far away.
    var pickingDate by remember { mutableStateOf(false) }
    // How far the hours are pinched, kept from one day or week to the next and between the two.
    var hourHeight by rememberSaveable { mutableStateOf(DEFAULT_HOUR_HEIGHT.value) }
    val pager = key(mode, base) { rememberPagerState(initialPage = CALENDAR_MIDDLE_PAGE) { CALENDAR_PAGES } }
    // Where the week's days do not fit across, the week after opens on Monday and the week before on
    // Sunday, so that a swipe past Sunday goes on to the Monday after (see DaysInView). Today's
    // week opens on today; the Today button, or a date picked in the week already there, brings
    // its day into view once the page is.
    var dayAsked by remember(mode, base) { mutableStateOf(false) }
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // A date picked to go to: its week opens on it, rather than on today or on Monday.
    var opensOn by remember { mutableStateOf<LocalDate?>(null) }
    // Turns of the page asked for by a button and still on their way. The pager is not to be swiped
    // meanwhile: a finger laid on a page that is turning catches it, as it catches any pager that is
    // moving, and let go it settled on the page nearest — the one it was leaving, as often as not,
    // so that scrolling the hours just after pressing an arrow undid the arrow.
    var turns by remember(pager) { mutableIntStateOf(0) }
    val turn = remember(pager, density, rtl) {
        TurnPastTheDays(pager, with(density) { PAGE_FLICK_VELOCITY.toPx() }, with(density) { DAYS_SCROLLED.toPx() }, rtl, turning = { turns > 0 })
    }
    val scope = rememberCoroutineScope()
    fun turnTo(page: Int, then: () -> Unit = {}) = scope.launch {
        turns++
        try {
            pager.animateScrollToPage(page)
        } finally {
            turns--
        }
        then()
    }
    fun dateOf(page: Int) = mode.shift(base, page - CALENDAR_MIDDLE_PAGE)
    val anchorDate = dateOf(pager.currentPage)
    val currentOnViewChanged by rememberUpdatedState(onViewChanged)
    LaunchedEffect(mode, anchorDate) { currentOnViewChanged(mode, anchorDate) }

    fun show(newMode: CalendarMode, date: LocalDate = anchorDate, openOn: LocalDate? = null) {
        mode = newMode
        base = date
        opensOn = openOn
    }

    if (filtering) {
        AgendaFilterDialog(
            agendaToday,
            filter,
            onChange = { filter = it },
            showDone = showDone,
            onShowDone = { showDone = it },
            onDismiss = { filtering = false },
        )
    }
    if (todosOpen) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = true,
            onBackCompleted = { todosOpen = false },
        )
        TodoListPage(
            agenda = agendaToday,
            today = today,
            filter = filter,
            onFilterChange = { filter = it },
            onBack = { todosOpen = false },
            onOpen = onOpenTodo,
            // A theme's page has its bar under the status bar, and frames itself.
            modifier = if (LocalAppTheme.current == AppTheme.Standard) modifier.background(screenBackground()).windowInsetsPadding(chromeInsets).padding(8.dp) else modifier,
            insets = chromeInsets,
        )
        return@CompositionLocalProvider
    }

    // A theme of its own draws what is above the days, and the frame they sit in, its own way.
    val theme = LocalAppTheme.current
    val themed = theme != AppTheme.Standard
    Column(modifier = modifier.background(screenBackground()).then(if (themed) Modifier else Modifier.padding(8.dp))) {
        val title = mode.title(anchorDate)
        // Its bars have less room for the period than a line to itself: this year goes without saying.
        val shortTitle = if (anchorDate.year == today.year) title.removeSuffix(" ${today.year}") else title
        val header: @Composable (onToday: () -> Unit) -> Unit = { onToday ->
            if (themed) ThemedCalendarHeader(
                title = when {
                    theme != AppTheme.Terminal -> shortTitle
                    // As typed at a prompt: `cal 10 2026`, and a range as a shell writes one.
                    mode == CalendarMode.Month -> "cal ${anchorDate.month.number} ${anchorDate.year}"
                    else -> shortTitle.replace(" – ", "..").replace("–", "..")
                },
                modes = CalendarMode.entries.map { it.label() },
                selectedMode = mode.ordinal,
                filterActive = showDone || !filter.isEmpty,
                insets = chromeInsets,
                onToday = onToday,
                onPrevious = { turnTo(pager.currentPage - 1) },
                onNext = { turnTo(pager.currentPage + 1) },
                onMode = { show(CalendarMode.entries[it]) },
                onPickDate = { pickingDate = true },
                onFilter = { filtering = true },
                actions = headerActions,
            ) else CalendarHeader(
                title = title,
                mode = mode,
                filterActive = showDone || !filter.isEmpty,
                onToday = onToday,
                onPrevious = { turnTo(pager.currentPage - 1) },
                onNext = { turnTo(pager.currentPage + 1) },
                onMode = { show(it) },
                onPickDate = { pickingDate = true },
                onFilter = { filtering = true },
                actions = headerActions,
            )
        }
        header(
            {
                // Slid to when today is a page away, or back to the middle; jumped to otherwise.
                val near = (CALENDAR_MIDDLE_PAGE - 1..CALENDAR_MIDDLE_PAGE + 1).firstOrNull { page ->
                    val first = dateOf(page)
                    today >= first && today < mode.next(first)
                }
                when {
                    base == today -> turnTo(CALENDAR_MIDDLE_PAGE) { opensOn = null; dayAsked = true }
                    near != null -> turnTo(near) { opensOn = null; dayAsked = true }
                    else -> {
                        base = today
                        opensOn = null
                    }
                }
            },
        )
        ActiveFilter(filter, onChange = { filter = it }, Modifier.padding(top = 4.dp).then(if (themed) Modifier.padding(horizontal = 12.dp) else Modifier))
        if (pickingDate) {
            GoToDateDialog(
                initial = anchorDate,
                onPick = { date ->
                    pickingDate = false
                    // The date the pages are counted from already: nothing is put on a page, and
                    // the day is brought into view on the one that is there.
                    if (date == base) turnTo(CALENDAR_MIDDLE_PAGE) { opensOn = date; dayAsked = true }
                    else show(mode, date, openOn = date)
                },
                onDismiss = { pickingDate = false },
            )
        }

        if (!themed) Spacer(Modifier.height(8.dp))

        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f).calendarWell(theme, agenda = mode == CalendarMode.Agenda),
            verticalAlignment = Alignment.Top,
            userScrollEnabled = turns == 0,
        ) { page ->
            val calendarMode = mode
            val aDate = dateOf(page)
            // What a page remembers — how far its days and its hours are scrolled — goes with the
            // period it shows. Today from far away, or a date picked, puts another period on the
            // page that is already there: it starts afresh, on today if that is one of its days,
            // rather than where the period before it was left.
            key(aDate) {
            BoxWithConstraints(Modifier.fillMaxSize().nestedScroll(turn)) {
                val open = { occurrence: AgendaOccurrence -> onOpenEntry(occurrence.entry) }
                // Larger where there is room: a tablet, a browser window.
                CompositionLocalProvider(LocalCalendarSizes provides CalendarSizes.fitting(maxWidth, maxHeight)) {
                    when (calendarMode) {
                        CalendarMode.Agenda -> AgendaListView(
                            stillReading = stillReading,
                            agenda = agendaToday,
                            from = aDate,
                            today = today,
                            showDone = showDone,
                            onOpen = open,
                            now = clock,
                            onShowTodos = { todosOpen = true },
                            filter = filter,
                            onFilterChange = { filter = it },
                        )

                        CalendarMode.Day -> TimeGridView(
                            dates = listOf(aDate),
                            agenda = agendaToday,
                            now = clock,
                            showDone = showDone,
                            onOpen = open,
                            onDayClick = {},
                            hourHeight = hourHeight.dp,
                            onHourHeightChange = { hourHeight = it.value },
                        )

                        CalendarMode.Week -> TimeGridView(
                            dates = (0 until 7).map { aDate.startOfWeek().plus(it, DateTimeUnit.DAY) },
                            agenda = agendaToday,
                            now = clock,
                            showDone = showDone,
                            onOpen = open,
                            onDayClick = { show(CalendarMode.Day, it) },
                            hourHeight = hourHeight.dp,
                            onHourHeightChange = { hourHeight = it.value },
                            shownDays = when {
                                page > pager.settledPage -> DaysInView.Start
                                page < pager.settledPage -> DaysInView.End
                                dayAsked -> DaysInView.Asked
                                else -> DaysInView.Kept
                            },
                            onDayShown = { dayAsked = false },
                            opensOn = opensOn ?: today,
                        )

                        CalendarMode.Month -> MonthView(
                            anchorDate = aDate,
                            agenda = agendaToday,
                            today = today,
                            showDone = showDone,
                            onOpen = open,
                            onDayClick = { show(CalendarMode.Day, it) },
                        )
                    }
                }
            }
            }
        }
    }
}

/** Pages either way of the middle one: further than anyone swipes, so the pager never seems to end. */
private const val CALENDAR_PAGES = 20_001
private const val CALENDAR_MIDDLE_PAGE = CALENDAR_PAGES / 2

/** As fast as a finger must be going when let go for a swipe to turn the page however short: the pager's own. */
private val PAGE_FLICK_VELOCITY = 400.dp

/**
 * How far a swipe must scroll the days for it to count as scrolling them: a flick from the end just
 * reached, while the days still glide the last few pixels there, catches them short of it.
 */
private val DAYS_SCROLLED = 24.dp

/**
 * Turns the page when a swipe goes on past the end of what scrolls sideways in it — the week's days,
 * where they do not fit across — and settles the pager as a swipe of its own would.
 *
 * What is left of a drag at the end of the days goes on to the pager, as nested scrolling has it,
 * and pulls the next week in under the finger. Let go, though, the pager would settle on the page
 * nearest, the speed of the finger lost on the way (the pager's own connection takes it), so that a
 * flick from the end of the days turned the week only when it had been dragged more than halfway.
 * Here the release is judged as the pager judges a swipe of its own: a flick turns the page, a slow
 * one settles on the nearer. A swipe that scrolled the days first turns the week only once it has
 * pulled more of the next week in than is left of this one, however fast it went, so that a hard
 * swipe meant to see the end of the days does not turn the week as well.
 */
internal class TurnPastTheDays(
    private val pager: PagerState,
    /** In pixels a second. */
    private val flickVelocity: Float,
    /** In pixels: what the days must be scrolled for a swipe to have scrolled them. */
    private val daysScrolledAtLeast: Float,
    private val rtl: Boolean,
    /** Whether the page is being turned by a button: that turn is then left to finish. */
    private val turning: () -> Boolean = { false },
) : NestedScrollConnection {
    private var daysScrolledBy = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) daysScrolledBy += abs(consumed.x)
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val scrolled = daysScrolledBy >= daysScrolledAtLeast
        daysScrolledBy = 0f
        if (turning()) return Velocity.Zero
        val offset = pager.currentPageOffsetFraction
        if (abs(offset) < 0.001f) return Velocity.Zero
        val position = pager.currentPage + offset
        val before = floor(position).toInt()
        // Towards the later pages: the finger moving left, or right where the pages run that way.
        val forward = if (rtl) available.x else -available.x
        val target = when {
            !scrolled && abs(forward) >= flickVelocity -> if (forward > 0) before + 1 else before
            position - before >= 0.5f -> before + 1
            else -> before
        }
        pager.animateScrollToPage(target)
        // All of it sideways: the days do not fling on under the turning page.
        return Velocity(available.x, 0f)
    }
}

/**
 * The period shown and the way through it, the mode switcher, and whether done entries show. Two
 * rows on a phone held upright; one where the width allows, as on a phone on its side, where height
 * is what the calendar is short of. [actions] end the first row.
 */
@Composable
private fun CalendarHeader(
    title: String,
    mode: CalendarMode,
    /** Whether anything is filtered out, or done entries shown: the icon says so. */
    filterActive: Boolean,
    onToday: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onMode: (CalendarMode) -> Unit,
    onPickDate: () -> Unit,
    onFilter: () -> Unit,
    actions: @Composable () -> Unit,
) {
    val theme = LocalAppTheme.current
    // A tap on the period picks a date to go to: a day, a month or a year away, without swiping
    // through everything between. The icon beside it says it is there to be tapped.
    val period: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = stringResource(Res.string.cal_go_to_date), onClick = onPickDate)
                .padding(vertical = 4.dp),
        ) {
            // A terminal's prompt in place of the icon.
            if (theme == AppTheme.Terminal) {
                Text("$", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp)
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                // The row's click label says it already.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val navigation = @Composable {
        // The theme's own buttons, as compact as the standard header's, which leaves the period room.
        if (theme != AppTheme.Standard) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            ChromeButton(
                onClick = onToday,
                modifier = Modifier.height(36.dp),
                prominent = theme == AppTheme.Classic,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                val today = stringResource(Res.string.cal_today)
                Text(if (theme == AppTheme.Terminal) today.lowercase() else today, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            }
            ChromeButton(onClick = onPrevious, modifier = Modifier.size(width = 32.dp, height = 36.dp), contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.cal_previous))
            }
            ChromeButton(onClick = onNext, modifier = Modifier.size(width = 32.dp, height = 36.dp), contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.cal_next))
            }
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.cal_today),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clickable(onClick = onToday),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                Icons.Filled.ChevronLeft,
                contentDescription = stringResource(Res.string.cal_previous),
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onPrevious)
            )
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = stringResource(Res.string.cal_next),
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onNext)
            )
        }
    }
    val modes: @Composable (Modifier) -> Unit = { modifier ->
        ThemedModeTabs(
            labels = CalendarMode.entries.map { it.label() },
            selected = mode.ordinal,
            onSelect = { onMode(CalendarMode.entries[it]) },
            modifier = modifier,
        )
    }
    // What the calendar leaves out, and done entries: one icon, which says when anything is hidden or
    // shown beyond the default. It replaced a ⋮ menu of two items that said neither.
    val options = @Composable {
        val description = stringResource(if (filterActive) Res.string.cal_filter_on else Res.string.cal_filter)
        IconButton(onClick = onFilter, modifier = Modifier.semantics { contentDescription = description }) {
            BadgedBox(badge = { if (filterActive) Badge(Modifier.testTag("filterOn")) }) {
                Icon(Icons.Filled.FilterAlt, contentDescription = null)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                period(Modifier.weight(1f))
                modes(Modifier.padding(horizontal = 8.dp))
                navigation()
                actions()
                options()
            }
        } else {
            // The chips scroll sideways where they do not fit a phone held upright.
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    period(Modifier.weight(1f))
                    navigation()
                    actions()
                    options()
                }
                Spacer(Modifier.height(8.dp))
                modes(Modifier.fillMaxWidth())
            }
        }
    }
}

/** The date picker the header's title opens: the calendar goes to the day picked, in the same view. */
@Composable
private fun GoToDateDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
    )
    ThemedDatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            ThemedTextButton(onClick = { onPick(state.selectedDateMillis?.toUtcDate() ?: initial) }) {
                Text(stringResource(Res.string.cal_go))
            }
        },
        dismissButton = { CancelButton(onDismiss) },
        title = stringResource(Res.string.cal_go_to_date),
    ) {
        DatePicker(state = state)
    }
}

/** A date kept across the activity being recreated: what is saved is its text. */
internal val LocalDateSaver = Saver<LocalDate, String>(save = { it.toString() }, restore = { LocalDate.parse(it) })
/** Where the calendar was asked to open, kept the same way: `Month 2026-09-01`. */
internal val OptionalCalendarTargetSaver = Saver<CalendarTarget?, String>(
    save = { it?.let { target -> "${target.mode.name} ${target.date}" } },
    restore = { it.split(' ').let { (mode, date) -> CalendarTarget(CalendarMode.valueOf(mode), LocalDate.parse(date)) } },
)

/**
 * The clock the calendar reads when it is not handed the time: the system's. Something to set only
 * for drawing the whole app on a day of one's choosing, as the README's pictures are; a screen on
 * its own is handed the time instead ([CalendarScreen]'s `now`).
 */
internal var calendarClock: () -> LocalDateTime = { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }

private fun currentDateTime(): LocalDateTime = calendarClock()

@Composable
private fun CalendarMode.label(): String = stringResource(
    when (this) {
        CalendarMode.Agenda -> Res.string.cal_mode_agenda
        CalendarMode.Day -> Res.string.cal_mode_day
        CalendarMode.Week -> Res.string.cal_mode_week
        CalendarMode.Month -> Res.string.cal_mode_month
    },
)

/** What the header says is on screen. */
@Composable
private fun CalendarMode.title(anchor: LocalDate): String = when (this) {
    CalendarMode.Month -> "${anchor.month.displayName().capitalised()} ${anchor.year}"
    CalendarMode.Day -> "${anchor.dayOfWeek.shortName().capitalised()} ${anchor.day} ${anchor.month.shortName()} ${anchor.year}"
    CalendarMode.Week -> rangeTitle(anchor.startOfWeek(), anchor.startOfWeek().plus(6, DateTimeUnit.DAY))
    CalendarMode.Agenda -> rangeTitle(anchor, anchor.plus(AGENDA_LIST_DAYS - 1, DateTimeUnit.DAY))
}

@Composable
private fun rangeTitle(first: LocalDate, last: LocalDate): String =
    if (first.month == last.month) "${first.day}–${last.day} ${first.month.shortName()} ${first.year}"
    else "${first.day} ${first.month.shortName()} – ${last.day} ${last.month.shortName()} ${last.year}"


// -----------------------
// Previews
// -----------------------

private fun previewSampleAgenda(): AgendaIndex = AgendaIndex.of(
    // Fixed sample data focused on September 2025
    mapOf(
        "sep-2025.org" to """
            * TODO Pay invoices
            SCHEDULED: <2025-09-10 Wed>
            * Dentist <2025-09-15 Mon 14:30-15:15>
            * Stand-up <2025-09-15 Mon 09:30-09:45 +1d>
            * Holidays
            <2025-09-19 Fri>--<2025-09-23 Tue>
            * TODO Quarterly report
            DEADLINE: <2025-09-18 Thu -5d>
        """.trimIndent(),
        "next-actions.org" to "* NEXT Plan the trip\nSCHEDULED: <2025-09-12 Fri>\n",
    ),
    AgendaOptions(today = LocalDate(2025, 9, 15)),
)

private val previewNow = LocalDateTime(2025, 9, 15, 11, 20)

@Composable
private fun CalendarAgendaPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarScreen(agenda = previewSampleAgenda(), initialMode = CalendarMode.Agenda, now = previewNow)
}

@Preview(name = "Light")
@Composable
private fun CalendarAgendaLightPreview() = CalendarAgendaPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarAgendaDarkPreview() = CalendarAgendaPreview(dark = true)

@Preview
@Composable
private fun CalendarAgendaThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarAgendaPreview(dark = false) }

@Composable
private fun CalendarDayPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarScreen(agenda = previewSampleAgenda(), initialMode = CalendarMode.Day, now = previewNow)
}

@Preview(name = "Light")
@Composable
private fun CalendarDayLightPreview() = CalendarDayPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarDayDarkPreview() = CalendarDayPreview(dark = true)

@Preview
@Composable
private fun CalendarDayThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarDayPreview(dark = false) }

@Composable
private fun CalendarWeekPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarScreen(agenda = previewSampleAgenda(), initialMode = CalendarMode.Week, now = previewNow)
}

@Preview(name = "Light")
@Composable
private fun CalendarWeekLightPreview() = CalendarWeekPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarWeekDarkPreview() = CalendarWeekPreview(dark = true)

@Preview
@Composable
private fun CalendarWeekThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarWeekPreview(dark = false) }

@Composable
private fun CalendarMonthPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarScreen(agenda = previewSampleAgenda(), initialMode = CalendarMode.Month, now = previewNow)
}

@Preview(name = "Light")
@Composable
private fun CalendarMonthLightPreview() = CalendarMonthPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarMonthDarkPreview() = CalendarMonthPreview(dark = true)

@Preview
@Composable
private fun CalendarMonthThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarMonthPreview(dark = false) }

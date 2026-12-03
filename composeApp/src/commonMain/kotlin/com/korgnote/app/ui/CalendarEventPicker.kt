package com.korgnote.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import kotlinx.datetime.LocalDateTime
import com.korgnote.app.capture.DeviceCalendar
import com.korgnote.app.capture.DeviceEvent
import com.korgnote.common.org.capture.CalendarEvent
import com.korgnote.common.org.capture.EventTime
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.capture_all_day
import korgnote.composeapp.generated.resources.capture_calendar_allow
import korgnote.composeapp.generated.resources.capture_calendar_allow_text
import korgnote.composeapp.generated.resources.capture_calendar_fetch
import korgnote.composeapp.generated.resources.capture_calendar_no_match
import korgnote.composeapp.generated.resources.capture_calendar_none
import korgnote.composeapp.generated.resources.capture_calendar_search
import korgnote.composeapp.generated.resources.capture_pick_event
import korgnote.composeapp.generated.resources.capture_reading_calendar
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * The phone's calendar, the past week and the next two months, to pick an event to capture: what
 * Google Calendar cannot share. A search looks two years ahead instead, for the event planned far
 * off, which a list that long would bury under each week's meetings. Asks for the calendar first when it may not be read yet, and on
 * Android for its account once, which a sync of it needs: see [CalendarAccountAccess].
 */
@Composable
fun CalendarEventPicker(
    calendar: DeviceCalendar,
    permission: PermissionAsk,
    onPick: (CalendarEvent) -> Unit,
    onDismiss: () -> Unit,
    accountAccess: CalendarAccountAccess? = null,
) {
    var granted by remember { mutableStateOf(permission.granted) }
    var events by remember { mutableStateOf<List<DeviceEvent>?>(null) }
    var query by remember { mutableStateOf("") }
    // A search reads much further ahead than the list shown before one.
    val far = query.isNotBlank()
    // Whether [events] was read that far: until it is, a search that finds nothing has not looked yet.
    var readFar by remember { mutableStateOf(false) }
    // Bumped to read the calendar again, once it is allowed.
    var reads by remember { mutableIntStateOf(0) }
    // Bumped once the account chooser closes, to ask for the sync again with what was picked.
    var picked by remember { mutableIntStateOf(0) }
    // A calendar's account is hidden from the app, so asking it to sync does nothing: the button offers the chooser.
    var hidden by remember { mutableStateOf(false) }
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }

    // A fetch from the accounts, for what was added in Google Calendar since the phone last fetched.
    // On Android, the chooser first, once: unasked if it never was, from the button after a no.
    LaunchedEffect(granted, picked) {
        if (!granted) return@LaunchedEffect
        hidden = accountAccess?.missing() == true
        if (hidden && accountAccess != null && !accountAccess.askedBefore) {
            accountAccess.request { picked++ }
            return@LaunchedEffect
        }
        calendar.refresh()
    }

    // Read now, then again each time the phone's calendar changes, as the fetch brings events in.
    LaunchedEffect(granted, reads, far) {
        if (!granted) return@LaunchedEffect
        calendar.changes.onStart { emit(Unit) }.conflate().collect {
            events = calendar.events(today.minus(DatePeriod(days = PAST_DAYS)), PAST_DAYS + if (far) SEARCH_DAYS else COMING_DAYS)
            readFar = far
        }
    }

    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.capture_pick_event)) },
        text = {
            Column {
                if (!granted) {
                    Text(stringResource(Res.string.capture_calendar_allow_text), style = MaterialTheme.typography.bodyMedium)
                    ThemedButton(
                        onClick = {
                            permission.request { ok ->
                                granted = ok
                                reads++
                            }
                        },
                        modifier = Modifier.padding(top = 12.dp),
                    ) { Text(stringResource(Res.string.capture_calendar_allow)) }
                    return@Column
                }
                val all = events
                if (all == null) {
                    Text(stringResource(Res.string.capture_reading_calendar), style = MaterialTheme.typography.bodyMedium)
                    return@Column
                }
                ThemedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.capture_calendar_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val shown = remember(all, query) {
                    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
                    all.filter { each ->
                        val haystack = "${each.event.summary} ${each.event.location.orEmpty()} ${each.calendar}".lowercase()
                        words.all { it in haystack }
                    }
                }
                if (shown.isEmpty()) {
                    val nothing = when {
                        !far -> Res.string.capture_calendar_none
                        readFar -> Res.string.capture_calendar_no_match
                        else -> Res.string.capture_reading_calendar
                    }
                    Text(
                        stringResource(nothing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                var lastDay: LocalDate? = null
                val rows = shown.map { each ->
                    val day = dayOf(each.event.start)
                    val header = day.takeIf { it != lastDay }
                    lastDay = day
                    header to each
                }
                // Opened at today: the past week is there, above, for the meeting just had. Not moved
                // again when a fetch brings events in, which would pull the list from under a finger.
                val list = rememberLazyListState()
                LaunchedEffect(rows.isEmpty(), query) {
                    val first = rows.indexOfFirst { (_, each) -> dayOf(each.event.start) >= today }
                    if (first > 0 && query.isBlank()) list.scrollToItem(first)
                }
                // Short enough that the buttons stay above a phone's keyboard, as in the link picker.
                LazyColumn(Modifier.heightIn(max = 320.dp).padding(top = 8.dp), state = list) {
                    items(rows) { (header, each) ->
                        if (header != null) DayHeader(header, today)
                        EventRow(each, onClick = { onPick(each.event) })
                    }
                }
            }
        },
        confirmButton = {
            if (hidden && accountAccess != null) {
                ThemedTextButton(onClick = { accountAccess.request { picked++ } }) { Text(stringResource(Res.string.capture_calendar_fetch)) }
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

@Composable
private fun DayHeader(day: LocalDate, today: LocalDate) {
    // The year only where a search reaches another one, which the same day and month would hide.
    val year = if (day.year != today.year) " ${day.year}" else ""
    val name = "${day.dayOfWeek.displayName().capitalised()} ${day.day} ${day.month.shortName()}$year"
    Text(
        name,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal,
        color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun EventRow(each: DeviceEvent, onClick: () -> Unit) {
    val event = each.event
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp)) {
        Text(
            timeOf(event) ?: stringResource(Res.string.capture_all_day),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.width(88.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(event.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val under = listOfNotNull(event.location, each.calendar.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (under.isNotEmpty()) {
                Text(under, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun dayOf(time: EventTime): LocalDate = when (time) {
    is EventTime.AllDay -> time.date
    is EventTime.At -> time.time.date
}

/** `14:00–15:30`, or null for an event that lasts all day. */
private fun timeOf(event: CalendarEvent): String? {
    val start = (event.start as? EventTime.At)?.time ?: return null
    fun hm(hour: Int, minute: Int) = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    val end = (event.end as? EventTime.At)?.time?.takeIf { it.date == start.date && it > start }
    return hm(start.hour, start.minute) + (end?.let { "–" + hm(it.hour, it.minute) } ?: "")
}

/** How far back the picker looks: a meeting just had is often what gets written down. */
private const val PAST_DAYS = 7

/** How far ahead it lists, before a search. */
private const val COMING_DAYS = 60

/** How far ahead a search looks: two years, within the four that EventKit reads at once. */
private const val SEARCH_DAYS = 730

// Previews
// -----------------------

// The picker itself is a dialog, which the preview renderer cannot capture: these are its rows.

private val previewEvents = listOf(
    DeviceEvent(
        CalendarEvent("Design review", EventTime.At(LocalDateTime(2025, 9, 15, 10, 0)), EventTime.At(LocalDateTime(2025, 9, 15, 11, 0)), location = "Room 4"),
        "Work",
    ),
    DeviceEvent(CalendarEvent("Dentist", EventTime.At(LocalDateTime(2025, 9, 15, 14, 30)), EventTime.At(LocalDateTime(2025, 9, 15, 15, 15))), "Personal"),
    DeviceEvent(CalendarEvent("Team lunch", EventTime.At(LocalDateTime(2025, 9, 17, 12, 0)), EventTime.At(LocalDateTime(2025, 9, 17, 13, 30))), "Work"),
    DeviceEvent(CalendarEvent("Holidays", EventTime.AllDay(LocalDate(2025, 9, 19)), EventTime.AllDay(LocalDate(2025, 9, 24))), "Family"),
)

/** A few days of a made-up phone calendar, today (15 September 2025) in bold, as the picker lists them. */
@Composable
private fun CalendarEventRowsPreview(dark: Boolean) = PreviewTheme(dark) {
    val today = LocalDate(2025, 9, 15)
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        var lastDay: LocalDate? = null
        for (each in previewEvents) {
            val day = dayOf(each.event.start)
            if (day != lastDay) DayHeader(day, today)
            lastDay = day
            EventRow(each, onClick = {})
        }
    }
}

@Preview(name = "Light")
@Composable
private fun CalendarEventRowsLightPreview() = CalendarEventRowsPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarEventRowsDarkPreview() = CalendarEventRowsPreview(dark = true)

@Preview
@Composable
private fun CalendarEventRowsThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarEventRowsPreview(dark = false) }

/** The made-up events as the phone's calendar. */
private object PreviewDeviceCalendar : DeviceCalendar {
    override suspend fun events(from: LocalDate, days: Int): List<DeviceEvent> = previewEvents
}

/** The calendar already allowed to be read. */
private object PreviewCalendarAllowed : PermissionAsk {
    override val granted = true
    override fun request(onDone: (Boolean) -> Unit) = onDone(true)
}

/** The whole picker, the calendar allowed and read. */
@Composable
private fun CalendarEventPickerPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarEventPicker(PreviewDeviceCalendar, PreviewCalendarAllowed, onPick = {}, onDismiss = {})
}

@Preview(name = "Light")
@Composable
private fun CalendarEventPickerLightPreview() = CalendarEventPickerPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarEventPickerDarkPreview() = CalendarEventPickerPreview(dark = true)

@Preview
@Composable
private fun CalendarEventPickerThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarEventPickerPreview(dark = false) }

/** The calendar not yet allowed: the picker asks for it first. */
private object PreviewCalendarNotAllowed : PermissionAsk {
    override val granted = false
    override fun request(onDone: (Boolean) -> Unit) = onDone(false)
}

@Composable
private fun CalendarEventPickerAskPreview(dark: Boolean) = PreviewTheme(dark) {
    CalendarEventPicker(PreviewDeviceCalendar, PreviewCalendarNotAllowed, onPick = {}, onDismiss = {})
}

@Preview(name = "Light")
@Composable
private fun CalendarEventPickerAskLightPreview() = CalendarEventPickerAskPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun CalendarEventPickerAskDarkPreview() = CalendarEventPickerAskPreview(dark = true)

@Preview
@Composable
private fun CalendarEventPickerAskThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { CalendarEventPickerAskPreview(dark = false) }

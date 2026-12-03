package com.korgnote.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.korgnote.app.viewmodel.ClockRecent
import com.korgnote.app.viewmodel.ClockRunning
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.clock_back_in
import korgnote.composeapp.generated.resources.clock_cancel
import korgnote.composeapp.generated.resources.clock_recent
import korgnote.composeapp.generated.resources.clock_stopped_at
import korgnote.composeapp.generated.resources.clock_switch
import korgnote.composeapp.generated.resources.clock_hours
import korgnote.composeapp.generated.resources.clock_hours_minutes
import korgnote.composeapp.generated.resources.clock_left_running
import korgnote.composeapp.generated.resources.clock_minutes
import korgnote.composeapp.generated.resources.clock_out
import korgnote.composeapp.generated.resources.clock_out_at
import korgnote.composeapp.generated.resources.clock_out_now
import korgnote.composeapp.generated.resources.clock_running_count
import korgnote.composeapp.generated.resources.clock_running_for
import korgnote.composeapp.generated.resources.ok
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How long a clock runs before the bar asks whether it was left on: a working day. */
const val CLOCK_LEFT_RUNNING_MINUTES = 8 * 60

/** Minutes [clock] has run at [now]; none for one that starts later, on a device whose clock runs ahead. */
fun ClockRunning.minutesAt(now: LocalDateTime): Int =
    ((now.toInstant(TimeZone.UTC) - start.toInstant(TimeZone.UTC)).inWholeMinutes).toInt().coerceAtLeast(0)

/**
 * The running clock, on every tab: the heading clocked, how long it has run, and a button to stop
 * it. A tap opens the heading. Several clocks running — two devices clocked in while apart — are
 * all listed from a tap, each to be opened or stopped.
 *
 * A clock running longer than [CLOCK_LEFT_RUNNING_MINUTES] turns the bar to a warning, and its
 * stop button asks when it should have stopped: the clock left on overnight.
 */
@Composable
fun RunningClockBar(
    clocks: List<ClockRunning>,
    now: LocalDateTime,
    onOpen: (ClockRunning) -> Unit,
    onClockOut: (ClockRunning, at: LocalDateTime?) -> Unit,
    onCancel: (ClockRunning) -> Unit,
    modifier: Modifier = Modifier,
    /** The headings clocked most recently, to switch to, or clock back into once stopped. */
    recent: List<ClockRecent> = emptyList(),
    onClockIn: (ClockRecent) -> Unit = {},
    onOpenRecent: (ClockRecent) -> Unit = {},
) {
    val newest = clocks.firstOrNull()
    if (newest == null) {
        // Stopped a moment ago: back in a tap, as after an interruption; otherwise nothing.
        recent.firstOrNull()?.takeIf { minutesBetween(it.end, now) in 0 until STOPPED_BAR_MINUTES }?.let { last ->
            StoppedClockBar(last, recent, now, onClockIn, onOpenRecent, modifier)
        }
        return
    }
    val minutes = newest.minutesAt(now)
    val leftRunning = minutes >= CLOCK_LEFT_RUNNING_MINUTES
    var listOpen by remember { mutableStateOf(false) }
    var stopMenuFor by remember { mutableStateOf<ClockRunning?>(null) }
    var pickingEndFor by remember { mutableStateOf<ClockRunning?>(null) }

    val container = if (leftRunning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (leftRunning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    ClockBarSurface(container, content, modifier) {
        Box {
            Row(
                modifier = Modifier
                    .clickable { if (clocks.size > 1) listOpen = true else onOpen(newest) }
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(
                        plainHeadingTitle(newest.title),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val elapsed = clockDuration(minutes)
                    val status = if (leftRunning) stringResource(Res.string.clock_left_running, elapsed) else stringResource(Res.string.clock_running_for, elapsed)
                    val more = if (clocks.size > 1) " · " + pluralStringResource(Res.plurals.clock_running_count, clocks.size, clocks.size) else ""
                    Text(status + more, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Onto another task, as after an interruption: clocking in there stops this one.
                if (recent.isNotEmpty()) {
                    var switching by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { switching = true }) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(Res.string.clock_switch))
                        }
                        RecentMenu(switching, recent, now, onDismiss = { switching = false }, onClockIn = onClockIn)
                    }
                }
                Box {
                    IconButton(onClick = { if (leftRunning) stopMenuFor = newest else onClockOut(newest, null) }) {
                        Icon(Icons.Filled.Stop, contentDescription = stringResource(Res.string.clock_out))
                    }
                    StopMenu(
                        clock = stopMenuFor?.takeIf { it == newest },
                        onDismiss = { stopMenuFor = null },
                        onClockOut = onClockOut,
                        onPickEnd = { pickingEndFor = it },
                        onCancel = onCancel,
                    )
                }
            }
            // Every clock, newest first, each to open or stop.
            ThemedDropdownMenu(expanded = listOpen, onDismissRequest = { listOpen = false }) {
                clocks.forEachIndexed { i, clock ->
                    val elapsed = clockDuration(clock.minutesAt(now))
                    if (i > 0) HorizontalDivider()
                    ThemedDropdownMenuItem(
                        text = { Text("${plainHeadingTitle(clock.title)}  $elapsed", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        onClick = { listOpen = false; onOpen(clock) },
                    )
                    ThemedDropdownMenuItem(
                        text = { Text(stringResource(Res.string.clock_out)) },
                        leadingIcon = { Icon(Icons.Filled.Stop, contentDescription = null) },
                        onClick = { listOpen = false; onClockOut(clock, null) },
                    )
                }
            }
        }
    }

    pickingEndFor?.let { clock ->
        ClockEndDialog(
            clock = clock,
            now = now,
            onPick = { at -> pickingEndFor = null; onClockOut(clock, at) },
            onDismiss = { pickingEndFor = null },
        )
    }
}

/** How long after its clock stopped the bar still offers to clock back in: an interruption's length. */
const val STOPPED_BAR_MINUTES = 60

/** Whether the bar shows something that changes with the minute: a clock running, or one just stopped. */
fun clockBarIsLive(running: List<ClockRunning>, recent: List<ClockRecent>, now: LocalDateTime): Boolean =
    running.isNotEmpty() || recent.firstOrNull()?.let { minutesBetween(it.end, now) in 0 until STOPPED_BAR_MINUTES } == true

/**
 * The bar just after a clock stopped: the heading, when it stopped, a button to clock back in, and
 * the other recent headings. A tap opens the heading. Gone [STOPPED_BAR_MINUTES] after the stop.
 */
/**
 * What a clock's bar is drawn on: across the foot of the screen, above the tabs — and for glass a
 * pane afloat like the tabs' own, where a strip from edge to edge was the one thing on the screen
 * that touched its sides.
 */
@Composable
private fun ClockBarSurface(color: Color, contentColor: Color, modifier: Modifier, content: @Composable () -> Unit) {
    if (LocalAppTheme.current == AppTheme.Glass) {
        val shape = RoundedCornerShape(22.dp)
        Surface(
            color = color.copy(alpha = 0.7f),
            contentColor = contentColor,
            shape = shape,
            border = BorderStroke(1.dp, GlassColors.edge),
            modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp),
            content = content,
        )
    } else {
        Surface(color = color, contentColor = contentColor, modifier = modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun StoppedClockBar(
    last: ClockRecent,
    recent: List<ClockRecent>,
    now: LocalDateTime,
    onClockIn: (ClockRecent) -> Unit,
    onOpen: (ClockRecent) -> Unit,
    modifier: Modifier,
) {
    var listOpen by remember { mutableStateOf(false) }
    ClockBarSurface(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, modifier) {
        Row(
            modifier = Modifier.clickable { onOpen(last) }.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.TimerOff, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.outline)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(plainHeadingTitle(last.title), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(Res.string.clock_stopped_at, last.end.time.hhmm()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            if (recent.size > 1) {
                Box {
                    IconButton(onClick = { listOpen = true }) {
                        Icon(Icons.Filled.History, contentDescription = stringResource(Res.string.clock_recent))
                    }
                    RecentMenu(listOpen, recent, now, onDismiss = { listOpen = false }, onClockIn = onClockIn)
                }
            }
            IconButton(onClick = { onClockIn(last) }) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(Res.string.clock_back_in))
            }
        }
    }
}

/** The recently clocked headings, the latest first, each with when it stopped; a tap clocks it in. */
@Composable
private fun RecentMenu(expanded: Boolean, recent: List<ClockRecent>, now: LocalDateTime, onDismiss: () -> Unit, onClockIn: (ClockRecent) -> Unit) {
    ThemedDropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        for (task in recent) {
            val stopped = if (task.end.date == now.date) task.end.time.hhmm() else "${task.end.day} ${task.end.month.shortName()}"
            ThemedDropdownMenuItem(
                text = { Text(plainHeadingTitle(task.title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                trailingIcon = { Text(stopped, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline) },
                onClick = { onDismiss(); onClockIn(task) },
            )
        }
    }
}

private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Long =
    (to.toInstant(TimeZone.UTC) - from.toInstant(TimeZone.UTC)).inWholeMinutes

/** What stopping a clock left running offers: now, at a time of day, or not at all. */
@Composable
private fun StopMenu(
    clock: ClockRunning?,
    onDismiss: () -> Unit,
    onClockOut: (ClockRunning, LocalDateTime?) -> Unit,
    onPickEnd: (ClockRunning) -> Unit,
    onCancel: (ClockRunning) -> Unit,
) {
    ThemedDropdownMenu(expanded = clock != null, onDismissRequest = onDismiss) {
        if (clock == null) return@ThemedDropdownMenu
        ThemedDropdownMenuItem(text = { Text(stringResource(Res.string.clock_out_now)) }, onClick = { onDismiss(); onClockOut(clock, null) })
        ThemedDropdownMenuItem(text = { Text(stringResource(Res.string.clock_out_at)) }, onClick = { onDismiss(); onPickEnd(clock) })
        ThemedDropdownMenuItem(text = { Text(stringResource(Res.string.clock_cancel)) }, onClick = { onDismiss(); onCancel(clock) })
    }
}

/**
 * When a clock left running should have stopped: a time of day, taken as its latest moment between
 * the clock's start and now — last night's 18:00, not tonight's.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClockEndDialog(clock: ClockRunning, now: LocalDateTime, onPick: (LocalDateTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = clock.start.hour, initialMinute = clock.start.minute, is24Hour = true)
    ThemedAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.clock_out_at)) },
        text = { DialogCentered { TimePicker(state = state) } },
        confirmButton = {
            ThemedTextButton(onClick = { onPick(clockEndAt(clock.start, now, LocalTime(state.hour, state.minute))) }) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

/** The latest moment at [time] of day that is not after [now], and not before [start]. */
internal fun clockEndAt(start: LocalDateTime, now: LocalDateTime, time: LocalTime): LocalDateTime {
    var at = LocalDateTime(now.date, time)
    if (at > now) at = LocalDateTime(now.date.minus(1, DateTimeUnit.DAY), time)
    return if (at < start) start else at
}

/**
 * A time clocked as the app shows it: `1 min`, `45 min`, `2 h`, `1 h 05`. The notes keep Emacs's
 * `1:05`, which on screen read as minutes and seconds.
 */
@Composable
fun clockDuration(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> stringResource(Res.string.clock_minutes, rest)
        rest == 0 -> stringResource(Res.string.clock_hours, hours)
        else -> stringResource(Res.string.clock_hours_minutes, hours, rest.toString().padStart(2, '0'))
    }
}

/** A heading's title as it reads: its links' descriptions, without the brackets around them. */
private fun plainHeadingTitle(title: String): String = buildOrgInlineString(title, viewMode = true).text

// Previews
// -----------------------

private val previewRecent = listOf(
    ClockRecent("work.org", 0, "Review pull requests", LocalDateTime(2025, 9, 15, 11, 5)),
    ClockRecent("home.org", 120, "Pay invoices", LocalDateTime(2025, 9, 12, 18, 40)),
)

/** A clock running for an hour and twenty minutes, with recent headings to switch to. */
@Composable
private fun RunningClockBarPreview(dark: Boolean) = PreviewTheme(dark) {
    RunningClockBar(
        clocks = listOf(ClockRunning("work.org", 200, "Quarterly report", LocalDateTime(2025, 9, 15, 10, 0))),
        now = calendarPreviewNow,
        onOpen = {},
        onClockOut = { _, _ -> },
        onCancel = {},
        recent = previewRecent,
    )
}

@Preview(name = "Light")
@Composable
private fun RunningClockBarLightPreview() = RunningClockBarPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun RunningClockBarDarkPreview() = RunningClockBarPreview(dark = true)

@Preview
@Composable
private fun RunningClockBarThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { RunningClockBarPreview(dark = false) }

/** A clock left running overnight, and a second one from another device: the warning. */
@Composable
private fun RunningClockBarLeftOnPreview(dark: Boolean) = PreviewTheme(dark) {
    RunningClockBar(
        clocks = listOf(
            ClockRunning("work.org", 200, "Quarterly report", LocalDateTime(2025, 9, 14, 17, 30)),
            ClockRunning("home.org", 80, "Plan the trip", LocalDateTime(2025, 9, 14, 16, 0)),
        ),
        now = calendarPreviewNow,
        onOpen = {},
        onClockOut = { _, _ -> },
        onCancel = {},
    )
}

@Preview(name = "Light")
@Composable
private fun RunningClockBarLeftOnLightPreview() = RunningClockBarLeftOnPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun RunningClockBarLeftOnDarkPreview() = RunningClockBarLeftOnPreview(dark = true)

@Preview
@Composable
private fun RunningClockBarLeftOnThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { RunningClockBarLeftOnPreview(dark = false) }

/** Stopped a quarter of an hour ago: back in with a tap. */
@Composable
private fun RunningClockBarStoppedPreview(dark: Boolean) = PreviewTheme(dark) {
    RunningClockBar(
        clocks = emptyList(),
        now = calendarPreviewNow,
        onOpen = {},
        onClockOut = { _, _ -> },
        onCancel = {},
        recent = previewRecent,
    )
}

@Preview(name = "Light")
@Composable
private fun RunningClockBarStoppedLightPreview() = RunningClockBarStoppedPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun RunningClockBarStoppedDarkPreview() = RunningClockBarStoppedPreview(dark = true)

@Preview
@Composable
private fun RunningClockBarStoppedThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { RunningClockBarStoppedPreview(dark = false) }

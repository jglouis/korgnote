package com.korgnote.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.notes_sync_age_days
import korgnote.composeapp.generated.resources.notes_sync_age_hours
import korgnote.composeapp.generated.resources.notes_sync_age_minutes
import korgnote.composeapp.generated.resources.notes_sync_age_now
import korgnote.composeapp.generated.resources.notes_sync_why
import korgnote.composeapp.generated.resources.notes_sync_ago_day
import korgnote.composeapp.generated.resources.notes_sync_ago_days
import korgnote.composeapp.generated.resources.notes_sync_ago_hours
import korgnote.composeapp.generated.resources.notes_sync_ago_minutes
import korgnote.composeapp.generated.resources.notes_sync_ago_now
import korgnote.composeapp.generated.resources.notes_sync_last
import korgnote.composeapp.generated.resources.notes_sync_never
import korgnote.composeapp.generated.resources.notes_sync_running
import korgnote.composeapp.generated.resources.notes_sync_tap
import korgnote.composeapp.generated.resources.settings_sync_never
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

/**
 * The server's state, for the top bar, as one cloud: turning arrows while a sync runs, a ticked
 * cloud with how long ago it last got through once it has, a crossed-out one while the server does
 * not answer. A tap syncs now; a long press says when the last sync was, and why the last attempt
 * failed when it did.
 *
 * Quiet on purpose: offline, notes still open and edits are kept, so this is a state to glance at,
 * not an error to read.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerStatusIcon(
    unreachable: String?,
    syncing: Boolean,
    lastSynced: Instant?,
    onRetry: () -> Unit,
) {
    // A save's sync takes a blink; held a moment, the arrows are seen to turn rather than flicker.
    var spinning by remember { mutableStateOf(syncing) }
    LaunchedEffect(syncing) {
        if (syncing) {
            spinning = true
        } else if (spinning) {
            delay(MIN_SPIN)
            spinning = false
        }
    }
    // The age under the cloud counts on by itself, without a sync to recompose it.
    val now = rememberNow(lastSynced)
    val state = when {
        spinning -> SyncState.SYNCING
        unreachable != null -> SyncState.OFFLINE
        lastSynced != null -> SyncState.SYNCED
        else -> SyncState.NEVER
    }
    val description = syncDescription(state, unreachable, lastSynced, now)

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(description) } },
        state = rememberTooltipState(),
    ) {
        if (LocalAppTheme.current.hasTray) {
            TrayStatus(state, description, lastSynced, now, onRetry)
            return@TooltipBox
        }
        IconButton(onClick = onRetry) {
            AnimatedContent(
                targetState = state,
                // The tick lands with a small pop, so the end of a sync is seen as well as its run.
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith fadeOut() },
                label = "sync state",
            ) { shown ->
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    // A terminal says it in a character: in step, working, cut off, or not yet known.
                    if (LocalAppTheme.current == AppTheme.Terminal) {
                        Text(
                            when (shown) {
                                SyncState.SYNCING -> "~"
                                SyncState.OFFLINE -> "!"
                                SyncState.NEVER -> "?"
                                SyncState.SYNCED -> "✓"
                            },
                            fontSize = 13.sp,
                            color = if (shown == SyncState.OFFLINE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { contentDescription = description },
                        )
                        return@Box
                    }
                    when (shown) {
                        SyncState.SYNCING -> SpinningSync(description)
                        SyncState.OFFLINE -> Icon(Icons.Filled.CloudOff, contentDescription = description)
                        SyncState.NEVER -> Icon(Icons.Outlined.CloudQueue, contentDescription = description)
                        SyncState.SYNCED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.CloudDone, contentDescription = description, modifier = Modifier.size(20.dp))
                            Text(
                                syncAgeOf(lastSynced!!, now).label(),
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalContentColor.current,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * What [ServerStatusIcon] says on a long press, written out, for Settings: that is where one goes to
 * see whether the notes are in step with the server, so the answer should not need a gesture.
 *
 * When the last sync was is on a line of its own. Why the server can't be reached opens under it
 * from an information button at the line's end, as a setting's explanation does: being offline is
 * expected, the app works without the server, and the reason is only there for whoever wonders why
 * the time is old. Written out under the line by itself, it came and went with every try at
 * reaching the server, a line or three at a time, and all of Settings below it moved up and down.
 * The line is as tall with the button as without, for the same reason.
 *
 * A sync under way is only mentioned before the first one has got through: a save's push takes a
 * blink, and the line would flicker with every edit.
 */
@Composable
fun SyncStatusText(unreachable: String?, syncing: Boolean, lastSynced: Instant?, modifier: Modifier = Modifier) {
    val now = rememberNow(lastSynced)
    val status = when {
        lastSynced != null -> stringResource(Res.string.notes_sync_last, syncAgeOf(lastSynced, now).sentence(), clockTime(lastSynced))
        syncing -> stringResource(Res.string.notes_sync_running)
        else -> stringResource(Res.string.settings_sync_never)
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Kept open through the tries that follow: only a tap closes it, or the server answering.
    var explained by rememberSaveable { mutableStateOf(false) }
    // Closed for good once the server answers: left open, it opened by itself at the next outage.
    LaunchedEffect(unreachable == null) { if (unreachable == null) explained = false }
    Column(modifier) {
        Row(Modifier.heightIn(min = SYNC_LINE_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.weight(1f))
            if (unreachable != null) {
                val why = stringResource(Res.string.notes_sync_why)
                IconButton(onClick = { explained = !explained }, modifier = Modifier.size(SYNC_LINE_HEIGHT).semantics { contentDescription = why }) {
                    Icon(
                        if (explained) Icons.Filled.Info else Icons.Outlined.Info,
                        contentDescription = null,
                        tint = if (explained) MaterialTheme.colorScheme.primary else muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        AnimatedVisibility(visible = explained && unreachable != null) {
            // The last reason there was, while it folds away once the server answers.
            val reason = remember { mutableStateOf(unreachable.orEmpty()) }
            if (unreachable != null) reason.value = unreachable
            Text(
                reason.value,
                style = MaterialTheme.typography.labelSmall,
                color = muted.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** The height of the line the sync's state is written on, with or without its information button. */
private val SYNC_LINE_HEIGHT = 32.dp

/** The time now, brought up to date every [AGE_TICK] and whenever [lastSynced] changes. */
@Composable
private fun rememberNow(lastSynced: Instant?): Instant {
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(lastSynced) {
        while (true) {
            now = Clock.System.now()
            delay(AGE_TICK)
        }
    }
    return now
}

private enum class SyncState { SYNCING, OFFLINE, SYNCED, NEVER }

/**
 * The state as a taskbar's notification area shows it, for the desktop themes: a small cloud and,
 * once a sync has got through, how long ago, side by side as the tray's clock is written.
 */
@Composable
private fun TrayStatus(state: SyncState, description: String, lastSynced: Instant?, now: Instant, onRetry: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxHeight()
            .widthIn(min = TRAY_HEIGHT)
            .trayPress(pressed)
            .clickable(source, indication = null, role = Role.Button, onClick = onRetry)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 8.dp)
            .pressedShift(pressed),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        val icon = Modifier.size(16.dp)
        when (state) {
            SyncState.SYNCING -> SpinningSync(null, icon)
            SyncState.OFFLINE -> Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = icon)
            SyncState.NEVER -> Icon(Icons.Outlined.CloudQueue, contentDescription = null, modifier = icon)
            SyncState.SYNCED -> Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = icon)
        }
        if (state == SyncState.SYNCED) {
            Text(syncAgeOf(lastSynced!!, now).label(), fontSize = 12.sp, lineHeight = 12.sp, maxLines = 1, color = LocalContentColor.current)
        }
    }
}

@Composable
private fun SpinningSync(description: String?, modifier: Modifier = Modifier) {
    val angle by rememberInfiniteTransition(label = "sync spin").animateFloat(
        initialValue = 0f,
        // Counter-clockwise, the way the arrows of the icon point.
        targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1000, easing = LinearEasing), RepeatMode.Restart),
        label = "sync angle",
    )
    Icon(
        Icons.Filled.Sync,
        contentDescription = description,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.rotate(angle),
    )
}

/** The shortest a sync is shown turning, however quickly it ended. */
private val MIN_SPIN = 700.milliseconds

/** How often the age under the cloud is brought up to date. */
private val AGE_TICK = 20.seconds

@Composable
private fun syncDescription(state: SyncState, unreachable: String?, lastSynced: Instant?, now: Instant): String {
    val last = lastSynced?.let { stringResource(Res.string.notes_sync_last, syncAgeOf(it, now).sentence(), clockTime(it)) }
    return when (state) {
        SyncState.SYNCING -> stringResource(Res.string.notes_sync_running)
        SyncState.OFFLINE -> listOfNotNull(unreachable, last).joinToString(" ")
        SyncState.SYNCED -> "$last ${stringResource(Res.string.notes_sync_tap)}"
        SyncState.NEVER -> stringResource(Res.string.notes_sync_never)
    }
}

/** How long ago the last sync was, in the largest whole unit it has reached. */
internal data class SyncAge(val span: Span, val count: Long) {
    enum class Span { NOW, MINUTES, HOURS, DAYS }
}

internal fun syncAgeOf(lastSynced: Instant, now: Instant): SyncAge {
    val age = (now - lastSynced).coerceAtLeast(Duration.ZERO)
    return when {
        age < 1.minutes -> SyncAge(SyncAge.Span.NOW, 0)
        age < 1.hours -> SyncAge(SyncAge.Span.MINUTES, age.inWholeMinutes)
        age < 1.days -> SyncAge(SyncAge.Span.HOURS, age.inWholeHours)
        else -> SyncAge(SyncAge.Span.DAYS, age.inWholeDays)
    }
}

/** The age as the cloud shows it: `now`, `5m`, `3h`, `2d`. */
@Composable
private fun SyncAge.label(): String = when (span) {
    SyncAge.Span.NOW -> stringResource(Res.string.notes_sync_age_now)
    SyncAge.Span.MINUTES -> stringResource(Res.string.notes_sync_age_minutes, count)
    SyncAge.Span.HOURS -> stringResource(Res.string.notes_sync_age_hours, count)
    SyncAge.Span.DAYS -> stringResource(Res.string.notes_sync_age_days, count)
}

/** The same in words, for the tooltip and screen readers: `just now`, `5 min ago`, `3 h ago`. */
@Composable
private fun SyncAge.sentence(): String = when (span) {
    SyncAge.Span.NOW -> stringResource(Res.string.notes_sync_ago_now)
    SyncAge.Span.MINUTES -> stringResource(Res.string.notes_sync_ago_minutes, count)
    SyncAge.Span.HOURS -> stringResource(Res.string.notes_sync_ago_hours, count)
    SyncAge.Span.DAYS -> if (count == 1L) stringResource(Res.string.notes_sync_ago_day) else stringResource(Res.string.notes_sync_ago_days, count)
}

private fun clockTime(at: Instant): String {
    val time = at.toLocalDateTime(TimeZone.currentSystemDefault()).time
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

// Previews

private const val PREVIEW_UNREACHABLE = "notes.example.com does not answer."

/** The cloud in its resting states, side by side: synced a while ago, offline, never synced. */
@Composable
private fun ServerStatusIconPreview(dark: Boolean) = PreviewTheme(dark) {
    val now = Clock.System.now()
    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ServerStatusIcon(unreachable = null, syncing = false, lastSynced = now - 5.minutes, onRetry = {})
        ServerStatusIcon(unreachable = PREVIEW_UNREACHABLE, syncing = false, lastSynced = now - 3.hours, onRetry = {})
        ServerStatusIcon(unreachable = null, syncing = false, lastSynced = null, onRetry = {})
    }
}

@Preview(name = "Light")
@Composable
private fun ServerStatusIconLightPreview() = ServerStatusIconPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun ServerStatusIconDarkPreview() = ServerStatusIconPreview(dark = true)

@Preview
@Composable
private fun ServerStatusIconThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { ServerStatusIconPreview(dark = false) }

/** In step a few minutes ago, then offline with the reason under the time. */
@Composable
private fun SyncStatusTextPreview(dark: Boolean) = PreviewTheme(dark) {
    val now = Clock.System.now()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SyncStatusText(unreachable = null, syncing = false, lastSynced = now - 5.minutes)
        SyncStatusText(unreachable = PREVIEW_UNREACHABLE, syncing = false, lastSynced = now - 2.days)
    }
}

@Preview(name = "Light")
@Composable
private fun SyncStatusTextLightPreview() = SyncStatusTextPreview(dark = false)

@Preview(name = "Dark")
@Composable
private fun SyncStatusTextDarkPreview() = SyncStatusTextPreview(dark = true)

@Preview
@Composable
private fun SyncStatusTextThemesPreview(@PreviewParameter(DesignedThemes::class) theme: AppTheme) =
    InPreviewTheme(theme) { SyncStatusTextPreview(dark = false) }

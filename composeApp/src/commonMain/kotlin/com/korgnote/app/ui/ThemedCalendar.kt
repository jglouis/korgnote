package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.korgnote.common.org.agenda.AgendaKind
import com.korgnote.common.org.agenda.AgendaOccurrence
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.cal_filter
import korgnote.composeapp.generated.resources.cal_filter_by
import korgnote.composeapp.generated.resources.cal_filter_on
import korgnote.composeapp.generated.resources.cal_go_to_date
import korgnote.composeapp.generated.resources.cal_range_to
import korgnote.composeapp.generated.resources.cal_next
import korgnote.composeapp.generated.resources.cal_previous
import korgnote.composeapp.generated.resources.cal_today
import korgnote.composeapp.generated.resources.calendar
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/*
 * The calendar as the themes other than the standard one draw it: what is above the days — the
 * period, the way through it, the views — the frame the days sit in, and the agenda's rows. Each
 * after its design ("Korgnote Terminal Theme"); the standard theme's are in CalendarScreen and
 * AgendaListView, untouched.
 */

/** A hairline in dashes, as a terminal rules things off. */
internal fun Modifier.dashedBottom(color: Color): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
}

/** A hairline along the bottom. */
internal fun Modifier.bottomLine(color: Color, dotted: Boolean = false): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    val effect = if (dotted) PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 2.dp.toPx())) else null
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = effect)
}

/** A hairline along the top. */
internal fun Modifier.topLine(color: Color): Modifier = drawBehind {
    drawLine(color, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
}

/**
 * What is above the calendar's days in a theme of its own: the period, which a tap goes to a date
 * from; today, back and on; the filter, which done entries are part of; the sync's state ([actions]);
 * and the views. Padded at the top by [insets], since the bar it starts with reaches the top of the
 * screen, under the status bar.
 */
@Composable
internal fun ThemedCalendarHeader(
    title: String,
    modes: List<String>,
    selectedMode: Int,
    filterActive: Boolean,
    insets: WindowInsets,
    onToday: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onMode: (Int) -> Unit,
    onPickDate: () -> Unit,
    onFilter: () -> Unit,
    actions: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = stringResource(Res.string.cal_today)
    val previous = stringResource(Res.string.cal_previous)
    val next = stringResource(Res.string.cal_next)
    val filterLabel = stringResource(if (filterActive) Res.string.cal_filter_on else Res.string.cal_filter)
    val pickDate = Modifier.clickable(onClickLabel = stringResource(Res.string.cal_go_to_date), onClick = onPickDate)
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Unit

        // A prompt and what was typed at it, then the keys: no boxes, as a terminal has none.
        AppTheme.Terminal -> Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceContainer).windowInsetsPadding(insets).height(52.dp).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.primary)) { append("$ ") }
                        append(title)
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).then(pickDate).padding(vertical = 12.dp),
                )
                TerminalKey(today.lowercase(), colors.primary, null, Modifier.clickable(onClick = onToday), bold = true)
                TerminalKey("<", colors.onSurface, previous, Modifier.clickable(onClick = onPrevious))
                TerminalKey(">", colors.onSurface, next, Modifier.clickable(onClick = onNext))
                TerminalKey("[/]", if (filterActive) colors.primary else colors.onSurfaceVariant, filterLabel, Modifier.clickable(onClick = onFilter), bold = filterActive)
                actions()
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
            ThemedModeTabs(modes, selectedMode, onMode, Modifier.fillMaxWidth().dashedBottom(colors.outlineVariant).padding(horizontal = 12.dp, vertical = 10.dp))
        }

        // One frosted bar for the period and the way through it, another for the views.
        AppTheme.Glass -> Column(Modifier.fillMaxWidth().windowInsetsPadding(insets).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).glass(RoundedCornerShape(26.dp)).padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).then(pickDate).padding(vertical = 8.dp),
                )
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(colors.primary.copy(alpha = GlassColors.chosenAlpha)).clickable(onClick = onToday).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(today, color = colors.onPrimaryContainer, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                GlassIcon(Icons.Filled.ChevronLeft, previous, onPrevious)
                GlassIcon(Icons.Filled.ChevronRight, next, onNext)
                GlassIcon(Icons.Filled.FilterAlt, filterLabel, onFilter, tint = if (filterActive) colors.primary else colors.onSurface, small = true)
                actions()
            }
            ThemedModeTabs(modes, selectedMode, onMode, Modifier.fillMaxWidth())
        }

        // A window: its title bar, a toolbar under it, then the tabs of what the window shows.
        AppTheme.Millennium -> Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().background(MillenniumColors.titleBar).windowInsetsPadding(insets).height(48.dp).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    windowTitle(title),
                    color = Color.White,
                    style = TextStyle(shadow = Shadow(MillenniumColors.titleShadow, Offset(2f, 2f))),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).then(pickDate).padding(vertical = 12.dp),
                )
                // The same tray as over a note, so the sync's state is the same size on both screens.
                ThemedTray { actions() }
            }
            Row(
                Modifier.fillMaxWidth().bottomLine(MillenniumColors.toolbarLine).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChromeButton(onClick = onToday, modifier = Modifier.height(32.dp)) { Text(today, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                ChromeButton(onClick = onPrevious, modifier = Modifier.size(width = 36.dp, height = 32.dp), contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowLeft, contentDescription = previous)
                }
                ChromeButton(onClick = onNext, modifier = Modifier.size(width = 36.dp, height = 32.dp), contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowRight, contentDescription = next)
                }
                Spacer(Modifier.weight(1f))
                ChromeButton(onClick = onFilter, modifier = Modifier.size(width = 36.dp, height = 32.dp), prominent = filterActive, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.Filled.FilterAlt, contentDescription = filterLabel, modifier = Modifier.size(18.dp))
                }
            }
            ThemedModeTabs(modes, selectedMode, onMode, Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp))
        }

        AppTheme.Classic -> Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().background(ClassicColors.titleBar).windowInsetsPadding(insets).height(44.dp).padding(start = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    windowTitle(title),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).then(pickDate).padding(vertical = 12.dp),
                )
                ThemedTray { actions() }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ChromeButton(onClick = onToday, modifier = Modifier.height(34.dp), prominent = true) { Text(today, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                ChromeButton(onClick = onPrevious, modifier = Modifier.size(width = 36.dp, height = 34.dp), contentPadding = PaddingValues(0.dp)) {
                    Text("<", fontSize = 12.sp, modifier = Modifier.semantics { contentDescription = previous })
                }
                ChromeButton(onClick = onNext, modifier = Modifier.size(width = 36.dp, height = 34.dp), contentPadding = PaddingValues(0.dp)) {
                    Text(">", fontSize = 12.sp, modifier = Modifier.semantics { contentDescription = next })
                }
                Spacer(Modifier.weight(1f))
                ChromeButton(onClick = onFilter, modifier = Modifier.size(width = 36.dp, height = 34.dp), prominent = filterActive, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.Filled.FilterAlt, contentDescription = filterLabel, modifier = Modifier.size(18.dp))
                }
            }
            ThemedModeTabs(modes, selectedMode, onMode, Modifier.fillMaxWidth().padding(horizontal = 6.dp))
        }
    }
}

/** `Calendar – 2 to 8 Dec`: a window's title, the range in words, as title bars of the time had it. */
@Composable
private fun windowTitle(period: String): String {
    val to = stringResource(Res.string.cal_range_to)
    return "${stringResource(Res.string.calendar)} – ${period.replace(" – ", " $to ").replace("–", " $to ")}"
}

/** A key of the terminal's header: text alone, with room around it to tap. */
@Composable
private fun TerminalKey(text: String, color: Color, description: String?, modifier: Modifier, bold: Boolean = false) {
    Box(
        modifier.heightIn(min = 44.dp).widthIn(min = 32.dp).padding(horizontal = 5.dp).semantics { if (description != null) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}

/** A round button of the glass header: an icon, nothing behind it until pressed. */
@Composable
private fun GlassIcon(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface, small: Boolean = false) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(if (small) 20.dp else 26.dp))
    }
}

/**
 * The frame the calendar's days sit in, under [ThemedCalendarHeader]: a white well in the window's
 * face for the desktop themes, a frosted pane for glass — but for its agenda, where each day is a
 * pane of its own — and margins alone for the terminal.
 */
internal fun Modifier.calendarWell(theme: AppTheme, agenda: Boolean): Modifier = when (theme) {
    AppTheme.Standard -> this
    AppTheme.Terminal -> padding(horizontal = 12.dp)
    AppTheme.Glass ->
        if (agenda) padding(horizontal = 12.dp)
        else padding(start = 12.dp, end = 12.dp, bottom = 10.dp).glass(RoundedCornerShape(24.dp), alpha = 0.5f).padding(horizontal = 8.dp, vertical = 6.dp)
    AppTheme.Millennium -> padding(start = 8.dp, end = 8.dp, bottom = 8.dp).background(MillenniumColors.well).border(1.dp, MillenniumColors.frame).padding(1.dp)
    AppTheme.Classic ->
        padding(start = 4.dp, end = 4.dp, bottom = 4.dp).background(ClassicColors.face).bevel(Bevel.Raised).padding(8.dp)
            .background(ClassicColors.well).bevel(Bevel.Field).padding(2.dp)
}

// --- The agenda ----------------------------------------------------------------------------------

/** Which part of a day's group of rows this is, for the themes that draw a day as one pane. */
internal enum class GroupPart { Top, Middle, Bottom }

/**
 * A day's pane, in pieces: the list draws a day as a header and rows, each its own item. The header
 * has the pane's top corners and the last row its bottom ones, each tall enough for the whole
 * curve: a foot of a few dp under the rows had its corners cut down to its height.
 */
internal fun Modifier.agendaGroup(theme: AppTheme, part: GroupPart): Modifier {
    if (theme != AppTheme.Glass) return this
    val shape = when (part) {
        GroupPart.Top -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        GroupPart.Middle -> RoundedCornerShape(0.dp)
        GroupPart.Bottom -> RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    }
    return background(GlassColors.sheet(0.5f), shape).padding(horizontal = 16.dp)
}

/** The line a day starts with in the agenda: its date, today's set apart, as each design has it. */
@Composable
internal fun ThemedAgendaDayHeader(text: String, isToday: Boolean, overdue: Boolean, first: Boolean) {
    val colors = MaterialTheme.colorScheme
    val todayWord = stringResource(Res.string.cal_today)
    when (val theme = LocalAppTheme.current) {
        AppTheme.Standard -> Unit
        AppTheme.Terminal -> Row(Modifier.padding(top = if (first) 12.dp else 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (overdue) colors.error else if (isToday) colors.primary else colors.onSurface,
            )
            if (isToday) {
                Text(
                    todayWord.lowercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary,
                    modifier = Modifier.padding(start = 8.dp).background(colors.primary).padding(horizontal = 4.dp),
                )
            }
        }
        AppTheme.Glass -> Text(
            if (isToday) "$text · $todayWord" else text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (overdue) colors.error else if (isToday) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = if (first) 4.dp else 12.dp).agendaGroup(theme, GroupPart.Top).padding(top = 14.dp, bottom = 6.dp),
        )
        AppTheme.Millennium -> Row(
            Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = if (first) 10.dp else 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (isToday) "$text · $todayWord" else text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (overdue) colors.error else MillenniumColors.paneTitle,
            )
            Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(MillenniumColors.dayRule, Color.Transparent))))
        }
        AppTheme.Classic -> Text(
            if (isToday) "$text (${todayWord.lowercase()})" else text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isToday) Color.White else if (overdue) colors.error else ClassicColors.ink,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isToday) Modifier.background(ClassicColors.accent) else Modifier.background(ClassicColors.face).bevel(Bevel.ThinRaised))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

/** Whether the agenda's rows are a theme's own, for the list to draw [ThemedAgendaRow] and its like. */
internal val AppTheme.ownsAgendaRows: Boolean get() = this != AppTheme.Standard

/**
 * One entry of the agenda as a theme's design draws it: when, in a column of its own, then the
 * keyword, the title and the tags. A deadline's warning stands where the time would, in the
 * colour of one.
 */
@Composable
internal fun ThemedAgendaRow(
    occurrence: AgendaOccurrence,
    today: LocalDate,
    keywordColor: Color?,
    onKeyword: ((String) -> Unit)?,
    onTag: ((String) -> Unit)?,
    onOpen: () -> Unit,
    /** The last row of its day: it closes the day's pane, where the theme draws one. */
    last: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    val entry = occurrence.entry
    var menu by remember { mutableStateOf(false) }
    val status = occurrence.status(today)
    val warning = entry.kind == AgendaKind.Deadline
    val time = occurrence.timeLabel()
    val tagLabel: @Composable (String) -> String = { stringResource(Res.string.cal_filter_by, it) }
    val row = Modifier.fillMaxWidth().openOrMenu(onOpen) { menu = true }.dimmedIfDone(occurrence)
    @Composable
    fun Menu() = EntryMenu(entry.file, entry.headingOffset, entry.todo, menu, onDismiss = { menu = false }, entry = entry)
    when (theme) {
        AppTheme.Standard -> Unit

        AppTheme.Terminal -> Row(row.padding(vertical = 4.dp)) {
            Menu()
            val whenStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
            Text(
                terminalWhen(occurrence, status),
                style = whenStyle,
                color = if (warning) colors.error else colors.onSurfaceVariant,
                fontWeight = if (warning) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(terminalWhenWidth(whenStyle)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                buildAnnotatedString {
                    append(occurrence.headline(keywordColor = keywordColor, onKeyword = onKeyword))
                    if (entry.tags.isNotEmpty()) {
                        append(' ')
                        appendColonTags(entry.tags, colors.onSurfaceVariant)
                    }
                },
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
                modifier = Modifier.weight(1f),
            )
        }

        AppTheme.Glass -> Row(
            row.agendaGroup(theme, if (last) GroupPart.Bottom else GroupPart.Middle).topLine(GlassColors.hairline).padding(top = 10.dp, bottom = if (last) 16.dp else 10.dp),
        ) {
            Menu()
            WhenColumn(time, status, 76.dp, TextStyle(fontSize = 12.sp, color = colors.onSurfaceVariant), TextStyle(fontSize = 12.sp, color = colors.error, fontWeight = FontWeight.SemiBold), warning)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val dot = keywordColor ?: entry.kind.accent()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.padding(top = 3.dp).size(14.dp).border(2.dp, dot, CircleShape))
                    Text(
                        occurrence.headline(titleOnly = true).withPriority(entry.priority?.text),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 20.sp,
                    )
                }
                if (entry.todo != null || entry.tags.isNotEmpty()) {
                    FlowRow(Modifier.padding(start = 22.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        entry.todo?.let { todo ->
                            Text(
                                todo,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.04.em,
                                color = keywordColor ?: colors.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically).then(if (onKeyword != null) Modifier.clickable { onKeyword(todo) } else Modifier),
                            )
                        }
                        for (tag in entry.tags) {
                            ThemedTag(tag, TagPlace.Row, onClick = onTag?.let { { it(tag) } }, clickLabel = tagLabel(tag))
                        }
                    }
                }
            }
        }

        AppTheme.Millennium -> Row(
            row
                .padding(horizontal = 9.dp)
                .then(if (warning) Modifier.background(MillenniumColors.wellWarned) else Modifier)
                .bottomLine(MillenniumColors.rowLine)
                .padding(4.dp),
        ) {
            Menu()
            WhenColumn(time, status, 78.dp, TextStyle(fontSize = 11.sp, color = MillenniumColors.inkMuted), TextStyle(fontSize = 11.sp, color = MillenniumColors.warning, fontWeight = FontWeight.Bold), warning)
            Spacer(Modifier.width(8.dp))
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(occurrence.headline(keywordColor = keywordColor, onKeyword = onKeyword).boldKeyword(entry.todo), fontSize = 12.sp, lineHeight = 17.4.sp)
                for (tag in entry.tags) {
                    ThemedTag(tag, TagPlace.Row, Modifier.align(Alignment.CenterVertically), onClick = onTag?.let { { it(tag) } }, clickLabel = tagLabel(tag))
                }
            }
        }

        AppTheme.Classic -> Row(row.bottomLine(ClassicColors.face, dotted = true).padding(horizontal = 6.dp, vertical = 5.dp)) {
            Menu()
            WhenColumn(
                time, status, 78.dp,
                TextStyle(fontSize = 11.sp, color = ClassicColors.ink, fontFamily = FontFamily.Monospace),
                TextStyle(fontSize = 11.sp, color = colors.error, fontWeight = FontWeight.Bold),
                warning,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                buildAnnotatedString {
                    append(occurrence.headline(keywordColor = keywordColor, onKeyword = onKeyword).boldKeyword(entry.todo))
                    if (entry.tags.isNotEmpty()) {
                        append(' ')
                        appendBracketTags(entry.tags)
                    }
                },
                fontSize = 12.sp,
                lineHeight = 16.8.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The column an entry's time stands in; a status — a deadline's warning, a range's day — under or instead of it. */
@Composable
private fun WhenColumn(time: String?, status: AgendaStatus?, width: Dp, plain: TextStyle, warned: TextStyle, warning: Boolean) {
    Column(Modifier.width(width)) {
        if (time != null) Text(time, style = plain, maxLines = 1, softWrap = false)
        if (status != null) Text(status.label(), style = if (warning) warned else plain)
    }
}

/** The title with its priority cookie before it, where the keyword is written apart. */
private fun AnnotatedString.withPriority(priority: String?): AnnotatedString =
    if (priority == null) this else buildAnnotatedString { append("[#$priority] "); append(this@withPriority) }

/** The headline with its keyword in bold, as the desktop designs have it. */
private fun AnnotatedString.boldKeyword(keyword: String?): AnnotatedString {
    if (keyword == null || !text.startsWith(keyword)) return this
    return buildAnnotatedString {
        append(this@boldKeyword)
        addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, keyword.length)
    }
}

/** The longest [terminalWhen] gives, a range of hours and minutes: what the column is as wide as. */
private const val TERMINAL_WHEN_WIDEST = "00:00-00:00"

/**
 * The width of the terminal's time column: [TERMINAL_WHEN_WIDEST] set in [style], in bold as a
 * deadline's is, so that every row's column is the same and none is cut short.
 */
@Composable
private fun terminalWhenWidth(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(style, density) {
        val width = measurer.measure(TERMINAL_WHEN_WIDEST, style.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false).size.width
        with(density) { width.toDp() }
    }
}

/**
 * When an entry is, in the column a terminal gives it: `09:30`, `10-13` for hours on the hour,
 * `9:30-9:45`, `!! +7d` for a deadline a week off.
 */
private fun terminalWhen(occurrence: AgendaOccurrence, status: AgendaStatus?): String {
    when (status) {
        is AgendaStatus.DueIn -> return "!! +${status.days}d"
        is AgendaStatus.Overdue -> return "!! -${status.days}d"
        is AgendaStatus.ScheduledAgo -> return "<< ${status.days}d"
        else -> Unit
    }
    val start = occurrence.time
    val end = occurrence.endTime
    fun short(hour: Int, minute: Int) = if (minute == 0) "$hour" else "$hour:${minute.toString().padStart(2, '0')}"
    return when {
        start != null && end != null -> "${short(start.hour, start.minute)}-${short(end.hour, end.minute)}"
        start != null -> start.hhmm()
        status == AgendaStatus.Deadline -> "!!"
        status == AgendaStatus.Closed -> "[x]"
        status == AgendaStatus.Starts -> "|--"
        status == AgendaStatus.Continues -> "---"
        status == AgendaStatus.Ends -> "--|"
        else -> "--:--"
    }
}

// --- Chips and cells: the week and the month ------------------------------------------------------

/** How a theme paints an entry's chip in a month cell, the all-day strip or the hour grid. */
internal class ChipPaint(
    val background: Color,
    val content: Color,
    val bold: Boolean = false,
    /** A line around it, where the background alone would not set it apart. */
    val outline: Color? = null,
    val corner: Dp = 0.dp,
)

/**
 * The paint of [occurrence]'s chip in a theme of its own, after its design: a deadline, a range
 * over several days and a plain appointment each have theirs, and an entry with a keyword takes
 * the keyword's colour ([keywordColor]) the theme's way — a tint for the terminal and for glass, a
 * pastel for Millennium, a solid dark colour for Classic. Null for the standard theme, which paints
 * its chips itself.
 */
@Composable
internal fun themedChipPaint(occurrence: AgendaOccurrence, keywordColor: Color?): ChipPaint? {
    val deadline = occurrence.entry.kind == AgendaKind.Deadline
    val range = occurrence.span != com.korgnote.common.org.agenda.DaySpan.Single
    val colors = MaterialTheme.colorScheme
    val dark = OrgColors.dark
    return when (LocalAppTheme.current) {
        AppTheme.Standard -> null
        // A tint of the text's own colour; fainter on paper, where the text is the darker of the two.
        AppTheme.Terminal -> (if (dark) 0.16f else 0.1f).let { tint ->
            when {
                deadline -> ChipPaint(colors.error.copy(alpha = tint), colors.error)
                range -> ChipPaint(colors.tertiary.copy(alpha = tint), colors.tertiary)
                keywordColor != null -> ChipPaint(keywordColor.copy(alpha = tint), keywordColor)
                else -> ChipPaint(colors.onSurface.copy(alpha = tint * 0.6f), colors.onSurface)
            }
        }
        AppTheme.Glass -> when {
            deadline ->
                if (dark) ChipPaint(Color(0x2EFF6E62), Color(0xFFFFBAB3), bold = true, corner = 5.dp)
                else ChipPaint(Color(0x26C0261B), Color(0xFFA01D14), bold = true, corner = 5.dp)
            range ->
                if (dark) ChipPaint(Color(0x38A587FF), Color(0xFFE0D2FF), corner = 5.dp)
                else ChipPaint(Color(0x2E7850D2), Color(0xFF4B2A9A), corner = 5.dp)
            keywordColor != null ->
                if (dark) ChipPaint(keywordColor.copy(alpha = 0.2f), keywordColor.mixed(Color.White, 0.35f), corner = 5.dp)
                else ChipPaint(keywordColor.copy(alpha = 0.16f), keywordColor.mixed(Color.Black, 0.35f), corner = 5.dp)
            else -> ChipPaint(if (dark) Color(0x24FFFFFF) else Color(0xBFFFFFFF), colors.onSurface, corner = 5.dp)
        }
        // A pastel of the colour by day; by night the colour sunk into the well, under a light text.
        AppTheme.Millennium -> when {
            deadline ->
                if (dark) ChipPaint(Color(0xFF55201C), Color(0xFFFF9A90), bold = true, outline = Color(0xFF99423C), corner = 2.dp)
                else ChipPaint(Color(0xFFFFD9D6), Color(0xFFA30000), bold = true, outline = Color(0xFFE08A84), corner = 2.dp)
            range -> ChipPaint(MillenniumColors.selection, Color.White, corner = 2.dp)
            keywordColor != null ->
                if (dark) ChipPaint(
                    keywordColor.mixed(MillenniumColors.well, 0.72f), keywordColor.mixed(Color.White, 0.4f), outline = keywordColor.mixed(MillenniumColors.well, 0.4f), corner = 2.dp,
                ) else ChipPaint(
                    keywordColor.mixed(Color.White, 0.72f), keywordColor.mixed(Color.Black, 0.5f), outline = keywordColor.mixed(Color.White, 0.3f), corner = 2.dp,
                )
            else ->
                if (dark) ChipPaint(Color(0xFF3A3934), Color(0xFFE2DFD4), outline = MillenniumColors.toolbarLine, corner = 2.dp)
                else ChipPaint(Color(0xFFECE9D8), Color(0xFF222222), outline = MillenniumColors.toolbarLine, corner = 2.dp)
        }
        AppTheme.Classic -> when {
            deadline -> ChipPaint(ClassicColors.noteBackground, colors.error, bold = true, outline = ClassicColors.noteLine)
            range -> ChipPaint(Color(0xFF008080), Color.White)
            keywordColor != null -> ChipPaint(keywordColor.mixed(Color.Black, 0.45f), Color.White)
            else -> ChipPaint(ClassicColors.face, ClassicColors.ink)
        }
    }
}

/** [paint] behind this, in its shape and with its outline. */
internal fun Modifier.chipPainted(paint: ChipPaint): Modifier {
    val shape = RoundedCornerShape(paint.corner)
    return clip(shape).background(paint.background).then(if (paint.outline != null) Modifier.border(1.dp, paint.outline, shape) else Modifier)
}

/** Whether a theme writes a day's number at the start of its cell, as desktop calendars did, not centred. */
internal val AppTheme.dayNumberAtStart: Boolean get() = this == AppTheme.Terminal || this == AppTheme.Millennium || this == AppTheme.Classic

/**
 * A month's cell in a theme of its own: ruled off from the next, and tinted for today or for a day
 * of another month, where the design has that.
 */
internal fun Modifier.monthCell(theme: AppTheme, isToday: Boolean, inMonth: Boolean, outline: Color): Modifier = when (theme) {
    AppTheme.Standard -> this
    AppTheme.Terminal -> drawBehind {
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
        drawLine(outline, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = dash)
        drawLine(outline, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = dash)
    }
    AppTheme.Glass -> topLine(GlassColors.hairline)
    AppTheme.Millennium -> background(if (isToday) MillenniumColors.wellToday else if (inMonth) MillenniumColors.well else MillenniumColors.wellDim).gridLines(MillenniumColors.gridLine)
    AppTheme.Classic -> background(if (inMonth) ClassicColors.well else ClassicColors.wellDim).gridLines(ClassicColors.face)
}

/** A line down the end and along the bottom: a cell of a grid. */
private fun Modifier.gridLines(color: Color): Modifier = drawBehind {
    drawLine(color, Offset(size.width - 0.5.dp.toPx(), 0f), Offset(size.width - 0.5.dp.toPx(), size.height), 1.dp.toPx())
    drawLine(color, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
}

/** The name of a weekday over its column of the month or the week, as a theme's design heads its columns. */
@Composable
internal fun ThemedWeekdayHeader(name: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Unit
        AppTheme.Terminal -> Text(name.take(2), fontSize = 11.sp, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = modifier.padding(vertical = 6.dp))
        AppTheme.Glass -> Text(name, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = modifier.padding(top = 2.dp, bottom = 4.dp))
        AppTheme.Millennium -> Text(
            name,
            fontSize = 11.sp,
            color = MillenniumColors.ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = modifier
                .background(MillenniumColors.columnHeader)
                .drawBehind {
                    drawLine(MillenniumColors.columnLine, Offset(size.width - 0.5.dp.toPx(), 0f), Offset(size.width - 0.5.dp.toPx(), size.height), 1.dp.toPx())
                    drawLine(MillenniumColors.rule, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx())
                }
                .padding(vertical = 3.dp),
        )
        AppTheme.Classic -> Text(
            name,
            fontSize = 11.sp,
            color = ClassicColors.ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = modifier.background(ClassicColors.face).bevel(Bevel.ThinRaised).padding(vertical = 2.dp),
        )
    }
}

/** A day of the week over its column of hours: the weekday and the date in one cell, today's lit. */
@Composable
internal fun ThemedWeekDayCell(text: String, isToday: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    val frame = when {
        theme == AppTheme.Terminal -> if (isToday) Modifier.background(colors.primary) else Modifier
        theme == AppTheme.Millennium && isToday -> Modifier.background(MillenniumColors.selection).bottomLine(MillenniumColors.rule)
        theme == AppTheme.Millennium -> Modifier
            .background(MillenniumColors.columnHeader)
            .drawBehind { drawLine(MillenniumColors.columnLine, Offset(size.width - 0.5.dp.toPx(), 0f), Offset(size.width - 0.5.dp.toPx(), size.height), 1.dp.toPx()) }
            .bottomLine(MillenniumColors.rule)
        isToday -> Modifier.background(ClassicColors.accent)
        else -> Modifier.background(ClassicColors.face).bevel(Bevel.ThinRaised)
    }
    Text(
        text,
        fontSize = 11.sp,
        maxLines = 1,
        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
        color = when {
            theme == AppTheme.Terminal -> if (isToday) colors.onPrimary else colors.onSurfaceVariant
            isToday -> Color.White
            theme == AppTheme.Millennium -> MillenniumColors.ink
            else -> ClassicColors.ink
        },
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier.then(frame).padding(vertical = 4.dp),
    )
}

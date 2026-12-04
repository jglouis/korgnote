package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * The side panel — the notes to open, the searches saved — in the theme's own look. The designs
 * have no panel, so each is made of what its theme already has: a terminal's listing, a sheet of
 * glass floating over the screen, a pane on the Millennium desktop, a grey window with a title bar
 * and its list in a white well. What the panel holds and does is the same in all of them.
 */

private val DRAWER_WIDTH = 280.dp

/**
 * The side panel's sheet: [actions] — the buttons above everything — then [content], which starts
 * with the panel's [DrawerTitle]. The desktop themes write [title] themselves, in a title bar or a
 * pane's band, where their windows have it.
 */
@Composable
fun ThemedDrawerSheet(
    title: String,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    when (LocalAppTheme.current) {
        AppTheme.Standard -> ModalDrawerSheet(modifier = Modifier.width(DRAWER_WIDTH)) {
            Column(Modifier.padding(8.dp)) {
                actions?.invoke()
                content()
            }
        }

        // The screen's own black, ruled off from what it slid over.
        AppTheme.Terminal -> ModalDrawerSheet(
            modifier = Modifier.width(DRAWER_WIDTH).drawWithContent {
                drawContent()
                val px = 1.dp.toPx()
                drawLine(colors.outline, Offset(size.width - px / 2, 0f), Offset(size.width - px / 2, size.height), px)
            },
            drawerShape = RectangleShape,
            drawerContainerColor = colors.background,
            drawerTonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                actions?.invoke()
                content()
            }
        }

        // A sheet of glass off the screen's edges, with the backdrop's glows of its own under the
        // frost: nothing here blurs what is behind, and a list has to read over a note.
        AppTheme.Glass -> {
            val shape = RoundedCornerShape(28.dp)
            ModalDrawerSheet(
                modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars).padding(8.dp).width(DRAWER_WIDTH),
                drawerShape = shape,
                drawerContainerColor = Color.Transparent,
                // Said, as nothing can be told from a container that is not there: the text was black on any ground.
                drawerContentColor = colors.onSurface,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .themeBackdrop(AppTheme.Glass)
                        .background(GlassColors.sheet(0.5f))
                        .border(1.dp, GlassColors.edge, shape)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    actions?.invoke()
                    content()
                }
            }
        }

        // The blue desktop the note's panes lie on, its buttons on the desktop and the rest in a pane.
        AppTheme.Millennium -> ModalDrawerSheet(
            modifier = Modifier.width(DRAWER_WIDTH),
            drawerShape = RectangleShape,
            drawerContainerColor = Color.Transparent,
            // Said, as nothing can be told from a container that is not there: the text was black on any ground.
            drawerContentColor = colors.onSurface,
            drawerTonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(MillenniumColors.desktop)
                    .drawWithContent {
                        drawContent()
                        val px = 1.dp.toPx()
                        drawLine(MillenniumColors.taskDark, Offset(size.width - px / 2, 0f), Offset(size.width - px / 2, size.height), px)
                    }
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                    .padding(8.dp),
            ) {
                actions?.invoke()
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        .background(MillenniumColors.well)
                        .border(1.dp, MillenniumColors.bandStart, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
                ) {
                    Text(
                        title,
                        color = MillenniumColors.paneTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = PANE_BAND)
                            .background(MillenniumColors.paneHeader)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .semantics { heading() },
                    )
                    Column(Modifier.padding(6.dp)) { content() }
                }
            }
        }

        // A window: raised from the screen, its name in a title bar, its face grey.
        AppTheme.Classic -> ModalDrawerSheet(
            modifier = Modifier.width(DRAWER_WIDTH),
            drawerShape = RectangleShape,
            drawerContainerColor = ClassicColors.face,
            drawerTonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            Column(Modifier.fillMaxSize().bevel(Bevel.Raised).padding(3.dp)) {
                Text(
                    title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ClassicColors.titleBar)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .semantics { heading() },
                )
                Column(Modifier.weight(1f).windowInsetsPadding(WindowInsets.navigationBars).padding(6.dp)) {
                    actions?.invoke()
                    content()
                }
            }
        }
    }
}

/**
 * What the panel lists, said above the list: [text], or for a terminal the [command] that would list
 * it. Nothing for the desktop themes, whose [ThemedDrawerSheet] has it in a bar.
 */
@Composable
fun DrawerTitle(text: String, command: String, modifier: Modifier = Modifier) {
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier)
        AppTheme.Terminal -> Text(
            "$ $command",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.semantics { contentDescription = text },
        )
        AppTheme.Glass -> Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(start = 4.dp))
        AppTheme.Millennium, AppTheme.Classic -> Unit
    }
}

/** One of the panel's actions: an icon and what it does, as a button of the theme's. */
@Composable
fun DrawerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Standard) {
        FilledTonalButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
        return
    }
    ChromeButton(onClick, Modifier.heightIn(min = 36.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
        // A terminal's buttons are words.
        if (theme == AppTheme.Terminal) {
            Text(label.lowercase())
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label)
        }
    }
}

/** The line between the panel's parts: the pinned notes and the rest. */
@Composable
fun DrawerDivider(modifier: Modifier = Modifier) {
    when (LocalAppTheme.current) {
        AppTheme.Standard -> HorizontalDivider(modifier)
        AppTheme.Terminal -> HorizontalDivider(modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        AppTheme.Glass -> HorizontalDivider(modifier.padding(vertical = 4.dp), color = GlassColors.divider)
        AppTheme.Millennium -> HorizontalDivider(modifier.padding(vertical = 4.dp), color = MillenniumColors.paneEdge)
        // Etched into the face: a dark line over a light one.
        AppTheme.Classic -> Column(modifier.padding(vertical = 4.dp)) {
            HorizontalDivider(color = ClassicColors.shadow)
            HorizontalDivider(color = ClassicColors.light)
        }
    }
}

/** The well a list of the panel's sits in, where the theme's windows have one: white, sunk into the grey face. */
@Composable
fun Modifier.drawerWell(): Modifier =
    if (LocalAppTheme.current == AppTheme.Classic) background(ClassicColors.well).bevel(Bevel.Field).padding(3.dp) else this

/** A row of the panel's, as far as its shape goes: glass rounds what is pressed. */
@Composable
fun Modifier.drawerRow(): Modifier =
    if (LocalAppTheme.current == AppTheme.Glass) clip(RoundedCornerShape(12.dp)) else this

/** Whether folders are ruled off from what is under them: the standard theme's way; the others keep the list clear. */
@Composable
internal fun drawerRulesFolders(): Boolean = LocalAppTheme.current == AppTheme.Standard

/** Whether a folder says it is open with a chevron at its end; not where its mark says so already. */
@Composable
internal fun drawerFoldersHaveChevron(): Boolean = LocalAppTheme.current.let { it != AppTheme.Terminal && it != AppTheme.Classic }

/** What stands before a row of the panel's. */
enum class DrawerMark { Folder, FolderOpen, Note, Conflict, ConflictCopy, Pin, Search }

/**
 * The mark before a row of the panel's: Material's icons in the standard theme's colours; a
 * character for a terminal; and for the others the icons in the theme's colours — a desktop's
 * yellow folders, and for Classic the tree's box before them, a plus to open and a minus to close.
 */
@Composable
fun DrawerMarkIcon(mark: DrawerMark, contentDescription: String?) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Terminal) {
        val (glyph, color) = when (mark) {
            DrawerMark.Folder -> "▸" to colors.primary
            DrawerMark.FolderOpen -> "▾" to colors.primary
            DrawerMark.Note -> "·" to colors.outline
            DrawerMark.Conflict -> "!" to colors.error
            DrawerMark.ConflictCopy -> "!" to colors.outline
            DrawerMark.Pin -> "*" to colors.primary
            DrawerMark.Search -> "/" to colors.primary
        }
        Text(
            glyph,
            color = color,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(14.dp).then(
                if (contentDescription == null) Modifier else Modifier.semantics { this.contentDescription = contentDescription },
            ),
        )
        return
    }
    val icon = when (mark) {
        DrawerMark.Folder -> Icons.Filled.Folder
        DrawerMark.FolderOpen -> Icons.Filled.FolderOpen
        DrawerMark.Note -> Icons.Filled.Description
        DrawerMark.Conflict, DrawerMark.ConflictCopy -> Icons.Filled.SyncProblem
        DrawerMark.Pin -> Icons.Filled.PushPin
        DrawerMark.Search -> Icons.Filled.Bookmark
    }
    val folder = mark == DrawerMark.Folder || mark == DrawerMark.FolderOpen
    val tint = when (mark) {
        DrawerMark.Conflict -> colors.error
        DrawerMark.ConflictCopy -> colors.outline
        else -> when (theme) {
            AppTheme.Standard, AppTheme.Terminal -> if (mark == DrawerMark.Pin || mark == DrawerMark.Search) colors.primary else LocalContentColor.current
            AppTheme.Glass -> if (mark == DrawerMark.Note) colors.onSurfaceVariant else colors.primary
            AppTheme.Millennium -> when {
                folder -> DESKTOP_FOLDER
                mark == DrawerMark.Pin -> MillenniumColors.accent
                else -> MillenniumColors.mark
            }
            AppTheme.Classic -> when {
                folder -> DESKTOP_FOLDER.mixed(Color.Black, 0.12f)
                mark == DrawerMark.Note -> ClassicColors.line
                else -> ClassicColors.mark
            }
        }
    }
    if (theme == AppTheme.Classic && folder) {
        TreeBox(open = mark == DrawerMark.FolderOpen)
        Spacer(Modifier.width(5.dp))
    }
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = if (theme == AppTheme.Standard) Modifier else Modifier.size(20.dp))
}

/** The yellow of a desktop's folders. */
private val DESKTOP_FOLDER = Color(0xFFE2AE2B)

/** The box before a folder in a 90s tree: a plus while it is closed, a minus while open. */
@Composable
private fun TreeBox(open: Boolean) {
    Box(
        Modifier
            .size(11.dp)
            .background(ClassicColors.well)
            .border(1.dp, ClassicColors.line)
            .drawWithContent {
                val px = 1.dp.toPx()
                val arm = 2.5.dp.toPx()
                val centre = Offset(size.width / 2, size.height / 2)
                drawLine(ClassicColors.ink, centre.copy(x = centre.x - arm), centre.copy(x = centre.x + arm), px)
                if (!open) drawLine(ClassicColors.ink, centre.copy(y = centre.y - arm), centre.copy(y = centre.y + arm), px)
            },
    )
}

/** How a row of the panel's lines up its mark and its words: by the middle, where the marks are the themes' own sizes. */
@Composable
internal fun drawerRowAlignment(): Alignment.Vertical =
    if (LocalAppTheme.current == AppTheme.Standard) Alignment.Top else Alignment.CenterVertically

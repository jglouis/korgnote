package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import korgnote.composeapp.generated.resources.Res
import korgnote.composeapp.generated.resources.new_item
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/*
 * The parts of the app whose look is more than colour, type and shape: the bars, the tabs, the
 * floating buttons and the panels. The standard theme draws Material's own; the others draw their
 * designs' (see [AppTheme]). Each piece keeps the same semantics in every theme: a tab is a tab, a
 * button a button, whatever it looks like.
 */

/** [this] with [fraction] of [other] mixed in. */
internal fun Color.mixed(other: Color, fraction: Float): Color = Color(
    red = red + (other.red - red) * fraction,
    green = green + (other.green - green) * fraction,
    blue = blue + (other.blue - blue) * fraction,
    alpha = 1f,
)

/*
 * Each theme's own colours, beyond Material's roles. Every one has an accent, and the accent may be
 * the wallpaper's (Settings, Android 12 and on): [KorgNoteTheme] sets it here before anything is
 * drawn, and composes the content afresh when it changes, as for [OrgColors]. Null is the design's.
 */

/** The 90s palette: a grey face, lit from the top left, and one colour for title bars and what is chosen. */
internal object ClassicColors {
    val face = Color(0xFFC0C0C0)
    val light = Color.White
    val highlight = Color(0xFFDFDFDF)
    val shadow = Color(0xFF808080)
    val dark = Color(0xFF0A0A0A)

    /** The wallpaper's accent, or null for the design's navy. */
    var wallpaper: Color? = null

    /** Title bars' dark end, and what is chosen: navy, or the wallpaper's accent as dark. */
    val accent: Color get() = wallpaper?.mixed(Color.Black, 0.3f) ?: Color(0xFF000080)
    val titleBar: Brush get() = Brush.horizontalGradient(listOf(accent, wallpaper?.mixed(Color.White, 0.2f) ?: Color(0xFF1084D0)))
}

/** The palette of desktops around 2000: bars in the accent — blue, or the wallpaper's — beige windows, an orange mark. */
internal object MillenniumColors {
    /** The wallpaper's accent, or null for the design's blues. */
    var wallpaper: Color? = null

    val titleBar: Brush
        get() = wallpaper?.let { base ->
            Brush.verticalGradient(
                0f to base.mixed(Color.White, 0.4f), 0.08f to base, 0.4f to base.mixed(Color.Black, 0.04f),
                0.88f to base.mixed(Color.White, 0.1f), 0.95f to base, 1f to base.mixed(Color.Black, 0.25f),
            )
        } ?: Brush.verticalGradient(
            0f to Color(0xFF0997FF), 0.08f to Color(0xFF0053EE), 0.4f to Color(0xFF0050EE),
            0.88f to Color(0xFF0066FF), 0.95f to Color(0xFF005BFF), 1f to Color(0xFF003DD7),
        )
    val taskbar: Brush
        get() = wallpaper?.let { base ->
            Brush.verticalGradient(0f to base, 0.09f to base.mixed(Color.White, 0.3f), 0.18f to base, 0.92f to base, 1f to base.mixed(Color.Black, 0.3f))
        } ?: Brush.verticalGradient(
            0f to Color(0xFF245EDB), 0.09f to Color(0xFF3F8CF3), 0.18f to Color(0xFF245EDB),
            0.92f to Color(0xFF245EDB), 1f to Color(0xFF1941A5),
        )

    /** The taskbar on its side, for a wide window's rail. */
    val rail: Brush
        get() = wallpaper?.let { base -> Brush.horizontalGradient(listOf(base, base.mixed(Color.White, 0.3f), base.mixed(Color.Black, 0.3f))) }
            ?: Brush.horizontalGradient(listOf(Color(0xFF245EDB), Color(0xFF3F8CF3), Color(0xFF1941A5)))
    val button = Brush.verticalGradient(0f to Color.White, 0.85f to Color(0xFFECEBE6), 1f to Color(0xFFD6D0C5))

    /** A button held down: shaded, darkest at the top, where the lit one is brightest. */
    val buttonPressed = Brush.verticalGradient(0f to Color(0xFFCDCAC3), 0.15f to Color(0xFFDDDAD2), 0.85f to Color(0xFFE3E2DA), 1f to Color(0xFFEAE8E1))
    val tab = Brush.verticalGradient(listOf(Color.White, Color(0xFFECEBE6)))
    val buttonBorder = Color(0xFF003C74)
    val frame = Color(0xFF919B9C)
    val accent = Color(0xFFE68B2C)
    val focus = Color(0xFFF8B335)
    val task: Color get() = wallpaper?.mixed(Color.White, 0.12f) ?: Color(0xFF2F6FE0)
    val taskPressed: Color get() = wallpaper?.mixed(Color.Black, 0.22f) ?: Color(0xFF1E52B7)
    val taskLight: Color get() = wallpaper?.mixed(Color.White, 0.45f) ?: Color(0xFF7AA9F8)
    val taskDark: Color get() = wallpaper?.mixed(Color.Black, 0.3f) ?: Color(0xFF1A4BB5)

    /** What is chosen: today in a calendar, a range's bar. */
    val selection: Color get() = wallpaper ?: Color(0xFF316AC5)

    /** A task pane: the far end of its band and its edge, its body, and its title. */
    val paneEdge: Color get() = wallpaper?.mixed(Color.White, 0.72f) ?: Color(0xFFC6D3F7)
    val paneBody: Color get() = wallpaper?.mixed(Color.White, 0.8f) ?: Color(0xFFD6DFF7)
    val paneHeader: Brush get() = Brush.horizontalGradient(listOf(Color.White, paneEdge))
    val paneTitle: Color get() = wallpaper?.mixed(Color.Black, 0.25f) ?: Color(0xFF1A4AA8)

    /** The desktop a note's panes lie on. */
    val desktop: Brush
        get() = Brush.verticalGradient(
            listOf(wallpaper?.mixed(Color.White, 0.4f) ?: Color(0xFF7BA2E7), wallpaper?.mixed(Color.White, 0.22f) ?: Color(0xFF6375D6)),
        )
}

/** Glass: white, partly see-through, edged with a brighter white, over glows of soft colour. */
internal object GlassColors {
    val pane = Color.White.copy(alpha = 0.55f)
    val edge = Color.White.copy(alpha = 0.8f)

    /** The four glows of the backdrop — top left, right, bottom left, top right — the design's unless the wallpaper's. */
    var glows: List<Color> = DESIGN_GLOWS

    val DESIGN_GLOWS get() = listOf(Color(0xFF9CC8FF), Color(0xFFFFBE98), Color(0xFFCDB2FF), Color(0xFF95E6CC))
}

/** How a 90s edge is lit: out of the screen, into it, or as the deeper well a field sits in. */
enum class Bevel { Raised, Pressed, Field, ThinRaised, ThinSunken }

/** Draws [style]'s edges over this, one or two pixels deep, as 90s windows and buttons had them. */
fun Modifier.bevel(style: Bevel): Modifier = drawWithContent {
    drawContent()
    val px = max(1f, 1.dp.toPx().let { kotlin.math.round(it) })
    if (size.minDimension < 4 * px) return@drawWithContent
    when (style) {
        Bevel.Raised -> {
            edges(0f, px, ClassicColors.light, ClassicColors.dark)
            edges(px, px, ClassicColors.highlight, ClassicColors.shadow)
        }
        Bevel.Pressed -> {
            edges(0f, px, ClassicColors.dark, ClassicColors.light)
            edges(px, px, ClassicColors.shadow, ClassicColors.highlight)
        }
        Bevel.Field -> {
            edges(0f, px, ClassicColors.shadow, ClassicColors.light)
            edges(px, px, ClassicColors.dark, ClassicColors.highlight)
        }
        Bevel.ThinRaised -> edges(0f, px, ClassicColors.light, ClassicColors.shadow)
        Bevel.ThinSunken -> edges(0f, px, ClassicColors.shadow, ClassicColors.light)
    }
}

/** A frame [inset] in from the edges, [topLeft] along the top and left, [bottomRight] the others. */
internal fun DrawScope.edges(inset: Float, width: Float, topLeft: Color, bottomRight: Color, bottom: Boolean = true) {
    val w = size.width - 2 * inset
    val h = size.height - 2 * inset
    drawRect(topLeft, Offset(inset, inset), Size(w, width))
    drawRect(topLeft, Offset(inset, inset), Size(width, h))
    if (bottom) drawRect(bottomRight, Offset(inset, inset + h - width), Size(w, width))
    drawRect(bottomRight, Offset(inset + w - width, inset), Size(width, h))
}

/** A frosted pane: see-through white in [shape], with a bright edge. */
fun Modifier.glass(shape: Shape, alpha: Float = 0.55f): Modifier = this
    .clip(shape)
    .background(Color.White.copy(alpha = alpha))
    .border(1.dp, GlassColors.edge, shape)

/** What the whole screen is drawn on: for glass, soft colour for the panes to float over. */
fun Modifier.themeBackdrop(theme: AppTheme): Modifier =
    if (theme != AppTheme.Glass) this else drawBehind {
        drawRect(Color(0xFFEEF1F8))
        val reach = max(size.width, size.height)
        fun glow(color: Color, x: Float, y: Float, radius: Float) = drawRect(
            Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), Offset(size.width * x, size.height * y), reach * radius),
        )
        val (first, second, third, fourth) = GlassColors.glows
        glow(first, 0.1f, 0.15f, 0.45f)
        glow(second, 0.95f, 0.45f, 0.42f)
        glow(third, 0.2f, 0.85f, 0.45f)
        glow(fourth, 0.85f, 0.05f, 0.38f)
    }

/**
 * The frame around a screen's content: a white well in the window's face for the desktop themes, a
 * frosted pane for glass, and nothing for the others, whose content is on the background itself.
 *
 * A [note] is framed element by element where the design has that (see [elementFrames]): each on
 * a pane of its own, over the backdrop for glass and over a blue desktop for Millennium.
 */
fun Modifier.contentWell(theme: AppTheme, note: Boolean = false): Modifier = when (theme) {
    AppTheme.Standard, AppTheme.Terminal -> this
    AppTheme.Glass -> if (note) this else padding(horizontal = 12.dp, vertical = 4.dp).glass(RoundedCornerShape(24.dp), alpha = 0.5f)
    AppTheme.Millennium ->
        if (note) background(MillenniumColors.desktop)
        else padding(6.dp).background(Color.White).border(1.dp, MillenniumColors.frame)
    AppTheme.Classic -> padding(4.dp).background(Color.White).bevel(Bevel.Field).padding(2.dp)
}

/** Whether a screen paints its own background, or leaves the theme's backdrop to show. */
@Composable
fun screenBackground(): Color =
    if (LocalAppTheme.current == AppTheme.Glass) Color.Transparent else MaterialTheme.colorScheme.surface

/**
 * Paints the status bar's strip in the title bar's colour, for the desktop themes, whose title bars
 * are dark: their light status icons need it on the screens that have no bar of their own. As a
 * scaffold's top bar it is as tall as the status bar, so the screen starts below it as without.
 */
@Composable
fun StatusBarStrip(modifier: Modifier = Modifier) {
    val brush = when (LocalAppTheme.current) {
        AppTheme.Millennium -> MillenniumColors.titleBar
        AppTheme.Classic -> ClassicColors.titleBar
        else -> return
    }
    Box(modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(brush))
}

/** The bar above the note: [title], the drawer's button before it and [actions] after. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedTopBar(
    title: String,
    windowInsets: WindowInsets,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    /** What a terminal writes before the title: a note's is a path under home, a screen's a command at the prompt. */
    prompt: String = "~/",
) {
    val colors = MaterialTheme.colorScheme
    val titleStyle = MaterialTheme.typography.titleMedium
    when (LocalAppTheme.current) {
        AppTheme.Standard -> TopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            windowInsets = windowInsets,
            navigationIcon = navigationIcon,
            actions = actions,
        )
        // A shell's prompt: where the note is, in the accent.
        AppTheme.Terminal -> Column(Modifier.fillMaxWidth().background(colors.surfaceContainer).windowInsetsPadding(windowInsets)) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalContentColor provides colors.primary) { navigationIcon() }
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.onSurfaceVariant)) { append(prompt) }
                        withStyle(SpanStyle(color = colors.primary)) { append(title) }
                    },
                    style = titleStyle,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                actions()
            }
            HorizontalDivider(color = colors.outlineVariant)
        }
        AppTheme.Glass -> Box(Modifier.fillMaxWidth().windowInsetsPadding(windowInsets).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).glass(RoundedCornerShape(26.dp)).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navigationIcon()
                Text(
                    title,
                    style = titleStyle,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                actions()
            }
        }
        // A window's title bar; what it holds sits in a light tray, where its colours read.
        AppTheme.Millennium -> Row(
            Modifier.fillMaxWidth().background(MillenniumColors.titleBar).windowInsetsPadding(windowInsets).height(54.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) { navigationIcon() }
            Text(
                title,
                color = Color.White,
                style = titleStyle.copy(shadow = Shadow(Color(0xFF0A246A), Offset(2f, 2f))),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            ThemedTray(actions)
        }
        AppTheme.Classic -> Row(
            Modifier.fillMaxWidth().background(ClassicColors.titleBar).windowInsetsPadding(windowInsets).height(52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) { navigationIcon() }
            Text(
                title,
                color = Color.White,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            ThemedTray(actions)
        }
    }
}

/** The height of the desktop themes' tray, where the top bar's actions sit. */
internal val TRAY_HEIGHT = 36.dp

/** Whether the theme draws the top bar's actions in a taskbar's notification area. */
internal val AppTheme.hasTray: Boolean get() = this == AppTheme.Millennium || this == AppTheme.Classic

/**
 * The desktop themes' notification area, at the end of any title bar: the note's and the
 * calendar's, so the sync's state is the same size in both. Millennium's is a light well, Classic's
 * a grey one sunk into the bar; nothing for the other themes, whose bars hold [actions] as they are.
 */
@Composable
internal fun ThemedTray(actions: @Composable RowScope.() -> Unit) {
    when (LocalAppTheme.current) {
        AppTheme.Millennium -> {
            val tray = RoundedCornerShape(3.dp)
            Tray(Modifier.clip(tray).background(Color(0xFFE8F0FF)).border(1.dp, MillenniumColors.taskDark, tray), actions)
        }
        AppTheme.Classic -> Tray(Modifier.background(ClassicColors.face).bevel(Bevel.ThinSunken), actions)
        else -> Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * The desktop themes' notification area: [actions] in a [well], held off the bar's end. Nothing at
 * all when there is nothing in it, as with notes in a folder that can be read: an empty well
 * showed as a sliver at the bar's end.
 */
@Composable
// Not the tray's own modifier, which lint would have it called: what draws the well inside it.
@Suppress("ModifierParameter")
private fun Tray(well: Modifier, actions: @Composable RowScope.() -> Unit) {
    Layout(
        content = {
            Box(well)
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        },
    ) { (wellMeasurable, rowMeasurable), constraints ->
        val inner = 2.dp.roundToPx()
        val margin = 4.dp.roundToPx()
        val height = TRAY_HEIGHT.roundToPx()
        val row = rowMeasurable.measure(
            Constraints(maxWidth = (constraints.maxWidth - 2 * inner - margin).coerceAtLeast(0), minHeight = height, maxHeight = height),
        )
        if (row.width == 0) return@Layout layout(0, 0) {}
        val width = row.width + 2 * inner
        val drawn = wellMeasurable.measure(Constraints.fixed(width, height))
        layout(width + margin, height) {
            drawn.place(0, 0)
            row.place(inner, 0)
        }
    }
}

/**
 * Something in the tray held down: shaded in Millennium's light well, and in Classic's grey one
 * sunk in, with its bevel, as a 90s button is. Nothing while not [pressed].
 */
@Composable
internal fun Modifier.trayPress(pressed: Boolean): Modifier = if (!pressed) this else when (LocalAppTheme.current) {
    AppTheme.Millennium -> background(MillenniumColors.taskDark.copy(alpha = 0.18f))
    AppTheme.Classic -> bevel(Bevel.ThinSunken)
    else -> this
}

/** One of the app's tabs, for [ThemedNavigationBar]. */
class NavigationTab(val label: String, val icon: ImageVector)

/** The tabs along the foot of the screen, [selected] among them; each is a tab to accessibility. */
@Composable
fun ThemedNavigationBar(tabs: List<NavigationTab>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = MaterialTheme.typography.labelLarge
    fun Modifier.tab(index: Int) = selectable(selected = index == selected, role = Role.Tab, onClick = { onSelect(index) })
    when (LocalAppTheme.current) {
        AppTheme.Standard -> NavigationBar {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    alwaysShowLabel = true,
                )
            }
        }
        // A terminal multiplexer's windows: numbered, the current one marked and lit.
        AppTheme.Terminal -> Column(Modifier.fillMaxWidth().background(colors.surfaceContainer)) {
            HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(56.dp).selectableGroup()) {
                tabs.forEachIndexed { index, tab ->
                    val on = index == selected
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(if (on) colors.primary else Color.Transparent).tab(index),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$index:${tab.label.terminalName()}" + if (on) "*" else "",
                            style = label,
                            fontSize = 12.sp,
                            color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        AppTheme.Glass -> Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp, vertical = 8.dp)) {
            SlidingPill(
                Modifier.fillMaxWidth().height(64.dp).glass(RoundedCornerShape(32.dp), alpha = 0.62f).padding(horizontal = 6.dp),
                count = tabs.size, selected = selected, gap = 4.dp, height = 52.dp, color = colors.primary.copy(alpha = 0.14f),
            ) {
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { index, tab ->
                    val on = index == selected
                    val tint = if (on) colors.primary else colors.onSurfaceVariant
                    Column(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .tab(index),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            }
        }
        // A taskbar, its buttons the tabs.
        AppTheme.Millennium -> Row(
            Modifier.fillMaxWidth().background(MillenniumColors.taskbar).windowInsetsPadding(WindowInsets.navigationBars).height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).padding(horizontal = 6.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { index, tab ->
                    TaskButton(tab, index == selected, Modifier.weight(1f).height(40.dp)) { source ->
                        selectable(index == selected, source, null, role = Role.Tab, onClick = { onSelect(index) })
                    }
                }
            }
        }
        AppTheme.Classic -> {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(ClassicColors.face)
                    .drawBehind { drawRect(ClassicColors.light, size = Size(size.width, 2.dp.toPx())) }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(52.dp)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(Modifier.weight(1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    tabs.forEachIndexed { index, tab ->
                        TaskButton(tab, index == selected, Modifier.weight(1f).height(42.dp)) { source ->
                            selectable(index == selected, source, null, role = Role.Tab, onClick = { onSelect(index) })
                        }
                    }
                }
            }
        }
    }
}

/**
 * The tabs down the side of a wide window, [selected] among them, and only switching while
 * [enabled]: the bottom bar's look turned on its side.
 */
@Composable
fun ThemedNavigationRail(
    tabs: List<NavigationTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    windowInsets: WindowInsets,
) {
    val colors = MaterialTheme.colorScheme
    fun Modifier.tab(index: Int) =
        selectable(selected = index == selected, enabled = enabled, role = Role.Tab, onClick = { onSelect(index) })
    val theme = LocalAppTheme.current
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    if (theme == AppTheme.Standard) {
        NavigationRail(windowInsets = windowInsets) {
            tabs.forEachIndexed { index, tab ->
                NavigationRailItem(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    enabled = enabled,
                    alwaysShowLabel = true,
                )
            }
        }
        return
    }
    val frame = when (theme) {
        AppTheme.Terminal -> Modifier.background(colors.surfaceContainer).drawBehind {
            drawRect(colors.outlineVariant, Offset(size.width - 1.dp.toPx(), 0f), Size(1.dp.toPx(), size.height))
        }
        AppTheme.Millennium -> Modifier.background(MillenniumColors.rail)
        AppTheme.Classic -> Modifier.background(ClassicColors.face).drawBehind {
            drawRect(ClassicColors.light, Offset(size.width - 2.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
            // Under the status bar, the title bars' colour: the theme's status icons are light, for
            // the bar beside this, and on the rail's grey they could not be read.
            drawRect(ClassicColors.accent, size = Size(size.width, statusBar))
        }
        else -> Modifier
    }
    Column(
        Modifier.fillMaxHeight().width(92.dp).then(frame).windowInsetsPadding(windowInsets).padding(6.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val body = if (theme == AppTheme.Glass) Modifier.glass(RoundedCornerShape(30.dp), alpha = 0.62f).padding(4.dp) else Modifier
        Column(body, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { index, tab ->
                val on = index == selected
                val cell = Modifier.fillMaxWidth().height(if (theme == AppTheme.Terminal) 48.dp else 56.dp)
                when (theme) {
                    AppTheme.Terminal -> Box(
                        cell.background(if (on) colors.primary else Color.Transparent).tab(index),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$index:${tab.label.terminalName()}" + if (on) "*" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AppTheme.Glass -> Column(
                        cell.clip(RoundedCornerShape(26.dp)).background(if (on) colors.primary.copy(alpha = 0.14f) else Color.Transparent).tab(index),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val tint = if (on) colors.primary else colors.onSurfaceVariant
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    AppTheme.Millennium, AppTheme.Classic -> TaskButton(tab, on, cell) { source ->
                        selectable(on, source, null, enabled = enabled, role = Role.Tab, onClick = { onSelect(index) })
                    }
                    AppTheme.Standard -> Unit
                }
            }
        }
    }
}

/**
 * The pill behind the one chosen of [count] cells in a row, [gap] apart: it slides to the cell
 * chosen and settles with a small bounce, as glass does, rather than going out in one place and
 * coming on in another. The cells themselves are [content], drawn over it.
 */
@Composable
private fun SlidingPill(
    modifier: Modifier,
    count: Int,
    selected: Int,
    gap: Dp,
    height: Dp,
    color: Color,
    shadow: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val cell = (maxWidth - gap * (count - 1)) / count
        val x by animateDpAsState(
            (cell + gap) * selected,
            spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "pill",
        )
        val shape = RoundedCornerShape(height / 2)
        Box(Modifier.offset(x = x).size(cell, height).shadow(shadow, shape).background(color, shape))
        content()
    }
}

/** A tab's name as a terminal's status line has room for it: `cal` for Calendar, `set` for Settings. */
private fun String.terminalName(): String = lowercase().let { if (it.length > 6) it.take(3) else it }

/**
 * A taskbar button, for the desktop themes: the tab's label, bold while [on]. No icon, as in the
 * designs: four tabs' labels are what fits a phone's width. It is down while [on] and while held:
 * Millennium's in a darker blue, sunk in at the top; Classic's with its bevel turned inside out, the
 * chosen one's face dithered as the taskbar's active button was. [select] makes it a tab, with the
 * source its press is followed through.
 */
@Composable
private fun TaskButton(tab: NavigationTab, on: Boolean, modifier: Modifier, select: Modifier.(MutableInteractionSource) -> Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val down = on || pressed
    val classic = LocalAppTheme.current == AppTheme.Classic
    val frame = if (classic) {
        Modifier
            .background(if (on) rememberDither() else SolidColor(ClassicColors.face))
            .bevel(if (down) Bevel.Pressed else Bevel.Raised)
    } else {
        Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(
                when {
                    on && pressed -> MillenniumColors.taskPressed.mixed(Color.Black, 0.15f)
                    down -> MillenniumColors.taskPressed
                    else -> MillenniumColors.task
                },
            )
            .drawWithContent {
                drawContent()
                val px = 1.dp.toPx()
                if (down) edges(0f, 1.5f * px, Color.Black.copy(alpha = 0.45f), Color.Transparent)
                else edges(0f, px, MillenniumColors.taskLight, MillenniumColors.taskDark)
            }
    }
    Box(modifier.then(frame).select(source).padding(horizontal = 4.dp).pressedShift(pressed), contentAlignment = Alignment.Center) {
        Text(
            tab.label,
            color = if (classic) Color.Black else Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A pressed 90s button's face: grey and white pixels in a checkerboard, a pixel being a dp. */
@Composable
private fun rememberDither(): Brush {
    val density = LocalDensity.current
    return remember(density) {
        val cell = with(density) { 1.dp.roundToPx() }.coerceAtLeast(1)
        val image = ImageBitmap(cell * 2, cell * 2)
        val canvas = Canvas(image)
        val paint = Paint()
        paint.color = ClassicColors.face
        canvas.drawRect(0f, 0f, cell * 2f, cell * 2f, paint)
        paint.color = ClassicColors.light
        canvas.drawRect(0f, 0f, cell.toFloat(), cell.toFloat(), paint)
        canvas.drawRect(cell.toFloat(), cell.toFloat(), cell * 2f, cell * 2f, paint)
        ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
    }
}

/**
 * A floating button, such as the note's "add a heading"; [small] for the lesser one above it.
 * [content] is its icon, handed the button's own colour for a badge to be cut out of it.
 *
 * [adds] is what the button adds, in words, when it is the plain plus: the themes whose designs
 * write it — `[+]` at a prompt, `+ New` on a window's button — do so, and it is still read out.
 */
@Composable
fun ThemedFab(onClick: () -> Unit, small: Boolean = false, adds: String? = null, content: @Composable (container: Color) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Standard) {
        val container = FloatingActionButtonDefaults.containerColor
        if (small) SmallFloatingActionButton(onClick = onClick) { content(container) }
        else FloatingActionButton(onClick = onClick) { content(container) }
        return
    }
    val face = adds?.let {
        when (theme) {
            AppTheme.Terminal -> "[+]"
            AppTheme.Millennium -> "+ ${stringResource(Res.string.new_item)}"
            AppTheme.Classic -> "${stringResource(Res.string.new_item)}…"
            else -> null
        }
    }
    if (face != null) {
        ChromeButton(
            onClick = onClick,
            modifier = (if (theme == AppTheme.Terminal) Modifier.size(width = 56.dp, height = 48.dp) else Modifier.height(44.dp))
                .semantics { contentDescription = adds },
            prominent = true,
            contentPadding = PaddingValues(horizontal = if (theme == AppTheme.Terminal) 0.dp else 16.dp),
        ) {
            Text(face, fontSize = if (theme == AppTheme.Terminal) 15.sp else 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        return
    }
    ChromeButton(
        onClick = onClick,
        modifier = when {
            small -> Modifier.size(44.dp)
            theme == AppTheme.Glass -> Modifier.size(56.dp)
            else -> Modifier.size(width = 60.dp, height = 52.dp)
        },
        prominent = !small,
        contentPadding = PaddingValues(0.dp),
    ) {
        content(
            when (theme) {
                AppTheme.Terminal, AppTheme.Glass -> if (small) colors.surfaceContainer else colors.primary
                AppTheme.Millennium -> Color(0xFFECEBE6)
                else -> ClassicColors.face
            },
        )
    }
}

/**
 * A button in the theme's own style, for the themes other than the standard one, which uses
 * Material's: [prominent] for the one a screen is about, such as adding a heading.
 */
@Composable
fun ChromeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp),
    /** Whether it can be pressed; faded when not. */
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val theme = LocalAppTheme.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val (frame, contentColor) = when (theme) {
        AppTheme.Standard, AppTheme.Terminal ->
            if (prominent) Modifier.background(colors.primary) to colors.onPrimary
            else Modifier.background(colors.surfaceContainer).border(1.dp, colors.outlineVariant) to colors.primary
        AppTheme.Glass -> {
            val shape = RoundedCornerShape(50)
            if (prominent) Modifier.clip(shape).background(colors.primary) to colors.onPrimary
            else Modifier.glass(shape, alpha = 0.7f) to colors.primary
        }
        // Pressed, the face goes from lit to shaded, darkest at the top, as if pushed in.
        AppTheme.Millennium -> {
            val shape = RoundedCornerShape(3.dp)
            Modifier
                .clip(shape)
                .background(if (pressed) MillenniumColors.buttonPressed else MillenniumColors.button)
                .border(1.dp, MillenniumColors.buttonBorder, shape)
                .then(
                    if (!prominent) Modifier else Modifier.drawBehind {
                        val line = 2.dp.toPx()
                        drawRect(MillenniumColors.focus, Offset(0f, size.height - line - 1.dp.toPx()), Size(size.width, line))
                    },
                ) to Color.Black
        }
        // Pressed, the bevel is turned inside out and the face sinks into the screen.
        AppTheme.Classic ->
            (if (prominent) Modifier.border(1.dp, Color.Black) else Modifier)
                .background(ClassicColors.face)
                .bevel(if (pressed) Bevel.Pressed else Bevel.Raised) to Color.Black
    }
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier
                .alpha(if (enabled) 1f else 0.5f)
                .then(frame)
                .clickable(source, if (theme.isDesktop) null else LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(contentPadding)
                .pressedShift(pressed),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            // A button's words, in a button's type, unless it says otherwise.
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}

/**
 * What a 90s button's face does when pushed in: it moves a pixel down and to the right, with its
 * bevel turned inside out. Nothing for the other themes, or while not [pressed].
 */
@Composable
internal fun Modifier.pressedShift(pressed: Boolean): Modifier =
    if (pressed && LocalAppTheme.current == AppTheme.Classic) offset(1.dp, 1.dp) else this

/**
 * Choosing one of a few views, as the calendar's modes: chips for the standard theme, and for the
 * others what their designs have, from a terminal's lit cell to a window's tabs.
 */
@Composable
fun ThemedModeTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge
    fun Modifier.tab(index: Int) = selectable(selected = index == selected, role = Role.Tab, onClick = { onSelect(index) })
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { index, text ->
                FilterChip(selected = index == selected, onClick = { onSelect(index) }, label = { Text(text) })
            }
        }
        AppTheme.Terminal -> Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { index, text ->
                val on = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .then(if (on) Modifier.background(colors.primary) else Modifier.border(1.dp, colors.outlineVariant))
                        .tab(index),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text.lowercase(),
                        style = style,
                        fontSize = 12.sp,
                        color = if (on) colors.onPrimary else colors.onSurface,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
        AppTheme.Glass -> SlidingPill(
            modifier.glass(RoundedCornerShape(22.dp), alpha = 0.4f).padding(4.dp),
            count = labels.size, selected = selected, gap = 0.dp, height = 36.dp, color = Color.White, shadow = 3.dp,
        ) {
        Row(Modifier.selectableGroup()) {
            labels.forEachIndexed { index, text ->
                val on = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .tab(index),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text,
                        style = style,
                        fontSize = 13.sp,
                        color = if (on) colors.onSurface else colors.onSurfaceVariant,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
        }
        // A window's tabs, the open one in front of the others and joined to what is below them.
        AppTheme.Millennium -> Column(modifier) {
            Row(
                Modifier.padding(horizontal = 4.dp).horizontalScroll(rememberScrollState()).selectableGroup(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                labels.forEachIndexed { index, text ->
                    val on = index == selected
                    Box(
                        Modifier
                            .height(if (on) 34.dp else 30.dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .then(if (on) Modifier.background(Color.White) else Modifier.background(MillenniumColors.tab))
                            .drawWithContent {
                                drawContent()
                                val px = 1.dp.toPx()
                                edges(0f, px, MillenniumColors.frame, MillenniumColors.frame, bottom = false)
                                if (on) drawRect(MillenniumColors.accent, size = Size(size.width, 3.dp.toPx()))
                            }
                            .tab(index)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text, style = style, fontSize = 12.sp, color = Color.Black, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }
        AppTheme.Classic -> Column(modifier) {
            Row(
                Modifier.padding(horizontal = 4.dp).horizontalScroll(rememberScrollState()).selectableGroup(),
                verticalAlignment = Alignment.Bottom,
            ) {
                labels.forEachIndexed { index, text ->
                    val on = index == selected
                    Box(
                        Modifier
                            .height(if (on) 34.dp else 28.dp)
                            .background(ClassicColors.face)
                            .drawWithContent {
                                drawContent()
                                val px = 1.dp.toPx()
                                edges(0f, px, ClassicColors.light, ClassicColors.dark, bottom = false)
                                edges(px, px, ClassicColors.highlight, ClassicColors.shadow, bottom = false)
                            }
                            .tab(index)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text, style = style, fontSize = 12.sp, color = Color.Black, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(ClassicColors.light))
        }
    }
}

/** A panel of settings, or anything else grouped: a card, a frosted pane, a 90s group box. */
fun Modifier.themedPanel(theme: AppTheme, colors: androidx.compose.material3.ColorScheme, shape: Shape): Modifier = when (theme) {
    AppTheme.Standard -> clip(shape).background(colors.surfaceContainerLow)
    AppTheme.Terminal -> background(colors.surfaceContainerLow).border(1.dp, colors.outlineVariant)
    AppTheme.Glass -> glass(RoundedCornerShape(24.dp))
    AppTheme.Millennium -> RoundedCornerShape(4.dp).let { clip(it).background(Color.White).border(1.dp, MillenniumColors.frame, it) }
    AppTheme.Classic -> background(ClassicColors.face).bevel(Bevel.Raised)
}

/** The header of a [themedPanel], where the design gives it one: a task pane's band of colour. */
fun Modifier.themedPanelHeader(theme: AppTheme): Modifier =
    if (theme.hasPanelBand) background(MillenniumColors.paneHeader) else this

/** Whether a [themedPanelHeader] is a band of colour, which what is under it must be held off. */
internal val AppTheme.hasPanelBand: Boolean get() = this == AppTheme.Millennium

/** The colour of a panel's title, where the theme has one of its own. */
@Composable
fun panelTitleColor(): Color = when (LocalAppTheme.current) {
    AppTheme.Millennium -> MillenniumColors.paneTitle
    AppTheme.Terminal -> MaterialTheme.colorScheme.primary
    else -> LocalContentColor.current
}

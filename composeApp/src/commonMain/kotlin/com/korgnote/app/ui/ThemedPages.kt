package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/*
 * What is outside the tabs' own screens, in the themes other than the standard one: a screen that
 * takes the place of them all — the calendar's TODO list, the welcome, a table being edited — the
 * bar under an element being edited, and the chips. Each was Material's own in every theme, in the
 * theme's colours; here they are the theme's, made of what its other screens are made of.
 */

/**
 * A screen of its own in the theme's frame: its bar at the top, [title] in it with the way back
 * ([navigationIcon]) and what the screen does ([actions]), over [content] in the theme's well —
 * or on the screen itself when not [framed], for content that frames its own parts.
 *
 * The bar is under the status bar, as the note's is: Millennium's and Classic's are dark, which is
 * what their light status icons are read against. Without it they were white on a white page.
 * [backdrop] unless the screen is drawn inside the app's own, which has painted it already.
 */
@Composable
internal fun ThemedPage(
    title: String,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets.safeDrawing,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    framed: Boolean = true,
    backdrop: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalAppTheme.current
    val colors = MaterialTheme.colorScheme
    val ground = if (theme == AppTheme.Glass) Color.Transparent else colors.background
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        Column(modifier.fillMaxSize().then(if (backdrop) Modifier.themeBackdrop(theme) else Modifier).background(ground)) {
            ThemedTopBar(title, insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal), navigationIcon, actions, prompt = "$ ")
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .then(if (framed) Modifier.contentWell(theme) else Modifier),
                content = content,
            )
        }
    }
}

/**
 * The bar at the foot of the screen while an element is edited, in place of the tabs: what the
 * theme's own bar there is made of — a terminal's ruled strip, a pane of glass afloat, a window's
 * face. [clearOfNavigationBar] as the tabs are, at the foot of the screen; not inside a dialog.
 */
@Composable
internal fun ThemedToolbar(modifier: Modifier = Modifier, clearOfNavigationBar: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val clear = if (clearOfNavigationBar) Modifier.navigationBarsPadding() else Modifier
    val row = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    when (LocalAppTheme.current) {
        AppTheme.Standard -> Surface(modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), color = colors.surfaceContainer, tonalElevation = 3.dp) {
            Row(clear, verticalAlignment = Alignment.CenterVertically, content = content)
        }
        AppTheme.Terminal -> Column(modifier.fillMaxWidth().background(colors.surfaceContainer)) {
            HorizontalDivider(color = colors.outlineVariant)
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                Row(row.then(clear), verticalAlignment = Alignment.CenterVertically, content = content)
            }
        }
        AppTheme.Glass -> Box(modifier.fillMaxWidth().then(clear).padding(horizontal = 6.dp, vertical = 6.dp)) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                Row(row.glass(RoundedCornerShape(26.dp), alpha = 0.7f).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, content = content)
            }
        }
        AppTheme.Millennium -> CompositionLocalProvider(LocalContentColor provides Color.Black) {
            Row(modifier.background(MILLENNIUM_FACE).topLine(MillenniumColors.frame).then(row).then(clear), verticalAlignment = Alignment.CenterVertically, content = content)
        }
        AppTheme.Classic -> CompositionLocalProvider(LocalContentColor provides Color.Black) {
            Row(modifier.background(ClassicColors.face).bevel(Bevel.Raised).then(row).then(clear).padding(2.dp), verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

/** A Millennium window's face, where its buttons sit. */
private val MILLENNIUM_FACE = Color(0xFFECEBE6)

/** The button that saves what is being edited: the one the bar is for, so the theme's prominent one. */
@Composable
internal fun ThemedSaveButton(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    if (LocalAppTheme.current == AppTheme.Standard) {
        FilledIconButton(onClick = onClick, modifier = modifier) { Icon(Icons.Filled.Save, contentDescription = contentDescription) }
        return
    }
    ChromeButton(onClick = onClick, modifier = modifier.size(40.dp), prominent = true, contentPadding = PaddingValues(0.dp)) {
        Icon(Icons.Filled.Save, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
    }
}

// --- Chips --------------------------------------------------------------------------------------
//
// Material's own, in the theme's colours and shapes, read well enough in every theme but Classic:
// there a chip not chosen had no edge at all, and was taken for a word. Classic's are its buttons,
// raised, and pressed in when chosen.

/** A chip that is chosen or not, as a filter's are. */
@Composable
fun ThemedFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    if (LocalAppTheme.current == AppTheme.Classic) ClassicChip(selected, onClick, modifier, leadingIcon, null, label, toggles = true)
    else FilterChip(selected = selected, onClick = onClick, label = label, modifier = modifier, leadingIcon = leadingIcon)
}

/** A chip that does something when tapped, as a suggestion's does; [selected] is the one the keyboard is on. */
@Composable
fun ThemedAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    selected: Boolean = false,
) {
    if (LocalAppTheme.current == AppTheme.Classic) {
        ClassicChip(selected, onClick, modifier, leadingIcon, null, label, toggles = false)
        return
    }
    AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        leadingIcon = leadingIcon,
        colors = if (selected) {
            AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        } else {
            AssistChipDefaults.assistChipColors()
        },
    )
}

/** A chip for something chosen, taken away with a tap, as a filter in force is. */
@Composable
fun ThemedInputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    if (LocalAppTheme.current == AppTheme.Classic) ClassicChip(selected, onClick, modifier, null, trailingIcon, label, toggles = false)
    else InputChip(selected = selected, onClick = onClick, label = label, modifier = modifier, trailingIcon = trailingIcon)
}

@Composable
private fun ClassicChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    leading: @Composable (() -> Unit)?,
    trailing: @Composable (() -> Unit)?,
    label: @Composable () -> Unit,
    toggles: Boolean,
) {
    // Held down, it is pushed in as a chosen one is, its face a pixel further down and right.
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        modifier
            // The room Material's chips keep around themselves, which the rows of them count on.
            .padding(vertical = 4.dp)
            .heightIn(min = 30.dp)
            .background(if (selected) Color.White else ClassicColors.face)
            .bevel(if (selected || pressed) Bevel.Pressed else Bevel.Raised)
            .then(
                if (toggles) Modifier.toggleable(value = selected, interactionSource = source, indication = null, role = Role.Checkbox, onValueChange = { onClick() })
                else Modifier.clickable(source, indication = null, role = Role.Button, onClick = onClick),
            )
            .padding(horizontal = 10.dp)
            .pressedShift(pressed),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.Black) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                leading?.invoke()
                label()
                trailing?.invoke()
            }
        }
    }
}

package com.korgnote.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties

/*
 * The controls and the dialogs of the app in each theme's look: Material's for the standard theme,
 * and for the others what belongs with their windows — a check box where a desktop had one for
 * what is on or off, push buttons, a dialog that is a small window with a title bar. Each stands in
 * for the Material one of the same name, takes what it takes, and is the same thing to a screen
 * reader.
 */

internal val AppTheme.isDesktop: Boolean get() = this == AppTheme.Millennium || this == AppTheme.Classic

// --- On and off, one of several -----------------------------------------------------------------

/** A check box's square as desktops drew it: a white well, ticked, dashed for "some", greyed when it cannot be changed. */
@Composable
private fun DeskCheckBox(state: ToggleableState, enabled: Boolean, modifier: Modifier = Modifier) {
    val classic = LocalAppTheme.current == AppTheme.Classic
    Box(
        modifier
            .size(14.dp)
            .background(if (!enabled) ClassicColors.highlight else if (classic) ClassicColors.well else MillenniumColors.well)
            .then(if (classic) Modifier.bevel(Bevel.Field) else Modifier.border(1.dp, MillenniumColors.checkEdge))
            .drawBehind {
                val mark = when {
                    !enabled -> ClassicColors.shadow
                    classic -> ClassicColors.ink
                    else -> MillenniumColors.check
                }
                val stroke = 1.8.dp.toPx()
                when (state) {
                    ToggleableState.On -> {
                        drawLine(mark, Offset(size.width * 0.24f, size.height * 0.52f), Offset(size.width * 0.44f, size.height * 0.72f), stroke, StrokeCap.Square)
                        drawLine(mark, Offset(size.width * 0.44f, size.height * 0.72f), Offset(size.width * 0.78f, size.height * 0.28f), stroke, StrokeCap.Square)
                    }
                    ToggleableState.Indeterminate -> drawRect(mark, Offset(size.width * 0.28f, size.height * 0.28f), Size(size.width * 0.44f, size.height * 0.44f))
                    ToggleableState.Off -> Unit
                }
            },
    )
}

/** What a terminal writes for a box: `[x]`, `[ ]`, `[-]`. */
@Composable
private fun TerminalBox(state: ToggleableState, enabled: Boolean, modifier: Modifier = Modifier, round: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val mark = when (state) {
        ToggleableState.On -> if (round) "*" else "x"
        ToggleableState.Indeterminate -> "-"
        ToggleableState.Off -> " "
    }
    Text(
        if (round) "($mark)" else "[$mark]",
        fontFamily = ThemeFonts.monospace,
        fontSize = 13.sp,
        fontWeight = if (state == ToggleableState.Off) FontWeight.Normal else FontWeight.Bold,
        color = when {
            !enabled -> colors.outline
            state == ToggleableState.Off -> colors.onSurfaceVariant
            else -> colors.primary
        },
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * Something on or off. A switch for the standard theme and for glass; a check box in the desktop
 * themes, which had no switches; `[x]` at a terminal. With no [onCheckedChange] it only shows the
 * state, for a row that is the control itself.
 */
@Composable
fun ThemedSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Standard || theme == AppTheme.Glass) {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    val state = if (checked) ToggleableState.On else ToggleableState.Off
    Box(
        modifier
            .then(if (onCheckedChange != null) Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange) else Modifier)
            .size(width = 44.dp, height = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (theme == AppTheme.Terminal) TerminalBox(state, enabled) else DeskCheckBox(state, enabled)
    }
}

/** A box ticked, empty, or partly ticked, as an Org list's `[X]`, `[ ]` and `[-]`. */
@Composable
fun ThemedTriStateCheckbox(state: ToggleableState, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Standard || theme == AppTheme.Glass) {
        TriStateCheckbox(state = state, onClick = onClick, modifier = modifier, enabled = enabled)
        return
    }
    Box(
        modifier
            .then(if (onClick != null) Modifier.triStateToggleable(state, enabled = enabled, role = Role.Checkbox, onClick = onClick) else Modifier)
            .size(width = 40.dp, height = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (theme == AppTheme.Terminal) TerminalBox(state, enabled) else DeskCheckBox(state, enabled)
    }
}

/** One of several, chosen or not: a round well with a dot in the desktop themes, `(*)` at a terminal. */
@Composable
fun ThemedRadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val theme = LocalAppTheme.current
    if (theme == AppTheme.Standard || theme == AppTheme.Glass) {
        RadioButton(selected = selected, onClick = onClick, modifier = modifier, enabled = enabled)
        return
    }
    Box(
        modifier
            .then(if (onClick != null) Modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick) else Modifier)
            .size(width = 40.dp, height = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (theme == AppTheme.Terminal) {
            TerminalBox(if (selected) ToggleableState.On else ToggleableState.Off, enabled, round = true)
        } else {
            val classic = theme == AppTheme.Classic
            Box(
                Modifier
                    .size(14.dp)
                    .background(if (classic) ClassicColors.well else MillenniumColors.well, CircleShape)
                    .border(1.dp, if (classic) ClassicColors.shadow else MillenniumColors.checkEdge, CircleShape)
                    .drawBehind {
                        if (selected) drawCircle(if (classic) ClassicColors.ink else MillenniumColors.check, radius = size.minDimension * 0.22f)
                    },
            )
        }
    }
}

/** The shape a row of choices is cut from: Material's pill, or the theme's own corners. */
@Composable
fun segmentBaseShape(): androidx.compose.foundation.shape.CornerBasedShape =
    if (LocalAppTheme.current == AppTheme.Standard) SegmentedButtonDefaults.baseShape else MaterialTheme.shapes.small

// --- Buttons ------------------------------------------------------------------------------------

/** The button a screen or a dialog is about: filled, or the theme's own with its mark of being the one. */
@Composable
fun ThemedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    if (LocalAppTheme.current == AppTheme.Standard) Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    else ChromeButton(onClick, modifier.heightIn(min = 36.dp), prominent = true, contentPadding = PaddingValues(horizontal = 14.dp), enabled = enabled, content = content)
}

/** A button beside the main one. */
@Composable
fun ThemedOutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    if (LocalAppTheme.current == AppTheme.Standard) OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    else ChromeButton(onClick, modifier.heightIn(min = 36.dp), contentPadding = PaddingValues(horizontal = 14.dp), enabled = enabled, content = content)
}

/**
 * A button that is only its words, as a dialog's are. The desktop themes had none: there it is a
 * push button like any other.
 */
@Composable
fun ThemedTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    if (LocalAppTheme.current.isDesktop) ChromeButton(onClick, modifier.heightIn(min = 32.dp), contentPadding = PaddingValues(horizontal = 12.dp), enabled = enabled, content = content)
    else TextButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
}

// --- Dialogs ------------------------------------------------------------------------------------

/**
 * A dialog: what it asks or says ([title], [text]) and its buttons. Material's for the standard
 * theme; for the others a small window of the theme's — ruled at a terminal, a pane of glass, a
 * title bar over a window's face for the desktops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    if (LocalAppTheme.current == AppTheme.Standard) {
        AlertDialog(onDismissRequest, confirmButton, modifier, dismissButton, icon, title, text, properties = properties)
        return
    }
    BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier, properties = properties) {
        DialogWindow(title) {
            if (text != null) {
                Box(Modifier.weight(1f, fill = false).padding(bottom = 16.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                }
            }
            DialogButtons(dismissButton, confirmButton)
        }
    }
}

/** The dialog a date is picked in: Material's, or the theme's window around the same calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedDatePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    /** What the date is for, in the window's title bar, in a theme whose dialogs have one. */
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalAppTheme.current == AppTheme.Standard) {
        DatePickerDialog(onDismissRequest = onDismissRequest, confirmButton = confirmButton, modifier = modifier, dismissButton = dismissButton, content = content)
        return
    }
    // As wide as the calendar needs, which is more than a dialog is given by itself.
    BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier.widthIn(max = 380.dp), properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogWindow(title = title?.let { { Text(it) } }, padded = false) {
            Column(Modifier.weight(1f, fill = false), content = content)
            Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) { DialogButtons(dismissButton, confirmButton) }
        }
    }
}

/** Several buttons where a dialog has its one to dismiss it: side by side, and wrapped when they do not fit. */
@Composable
fun DismissButtons(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
}

/**
 * A dialog's buttons, at its end. Onto another line when they do not fit in one, as Material's own
 * dialog lays them: in a row, the last — the one that confirms — was squeezed to a sliver, or to
 * nothing, by three before it in a language of long words.
 */
@Composable
private fun DialogButtons(dismissButton: @Composable (() -> Unit)?, confirmButton: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        dismissButton?.invoke()
        confirmButton()
    }
}

/**
 * The window a themed dialog is: its [title] where the theme's windows have theirs — a bar, for the
 * desktops, the app's name in it when the dialog has none — over what it holds. [padded] unless
 * what it holds brings its own margins.
 */
@Composable
internal fun DialogWindow(title: @Composable (() -> Unit)?, padded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val inner = if (padded) 16.dp else 0.dp
    @Composable
    fun Titled(style: TextStyle, color: Color, fallback: Boolean = false) {
        CompositionLocalProvider(LocalContentColor provides color) {
            ProvideTextStyle(style) { if (title != null) title() else if (fallback) Text("KorgNote") }
        }
    }
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        when (LocalAppTheme.current) {
            AppTheme.Standard -> Column(content = content)
            AppTheme.Terminal -> Column(Modifier.background(colors.surfaceContainerHigh).border(1.dp, colors.primary).padding(inner)) {
                if (title != null) {
                    Row(Modifier.padding(start = if (padded) 0.dp else 16.dp, top = if (padded) 0.dp else 12.dp, bottom = 12.dp)) {
                        Text("$ ", color = colors.primary, style = type.titleMedium, fontWeight = FontWeight.Bold)
                        Titled(type.titleMedium.copy(fontWeight = FontWeight.Bold), colors.onSurface)
                    }
                }
                content()
            }
            AppTheme.Glass -> RoundedCornerShape(28.dp).let { shape ->
                Column(Modifier.clip(shape).background(colors.surfaceContainerHigh.copy(alpha = 0.97f)).border(1.dp, GlassColors.edge, shape).padding(if (padded) 24.dp else 0.dp)) {
                    if (title != null) {
                        Box(Modifier.padding(start = if (padded) 0.dp else 24.dp, top = if (padded) 0.dp else 20.dp, bottom = 14.dp)) {
                            Titled(type.titleLarge.copy(fontWeight = FontWeight.SemiBold), colors.onSurface)
                        }
                    }
                    content()
                }
            }
            AppTheme.Millennium -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp).let { shape ->
                Column(Modifier.clip(shape).background(colors.surfaceContainerHigh).border(2.dp, MillenniumColors.taskDark, shape)) {
                    Row(Modifier.fillMaxWidth().background(MillenniumColors.titleBar).padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Titled(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, shadow = Shadow(MillenniumColors.titleShadow, Offset(2f, 2f))), Color.White, fallback = true)
                    }
                    Column(Modifier.padding(if (padded) 14.dp else 2.dp), content = content)
                }
            }
            AppTheme.Classic -> Column(Modifier.background(ClassicColors.face).bevel(Bevel.Raised).padding(3.dp)) {
                Row(Modifier.fillMaxWidth().background(ClassicColors.titleBar).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Titled(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold), Color.White, fallback = true)
                }
                Column(Modifier.padding(if (padded) 12.dp else 0.dp), content = content)
            }
        }
    }
}

// --- Fields -------------------------------------------------------------------------------------

/** A field's colours: Material's own, or for the desktop themes a white well in the window's face, edged as theirs were. */
@Composable
private fun themedFieldColors(): TextFieldColors {
    val theme = LocalAppTheme.current
    if (!theme.isDesktop) return OutlinedTextFieldDefaults.colors()
    val classic = theme == AppTheme.Classic
    val well = if (classic) ClassicColors.well else MillenniumColors.well
    val ink = if (classic) ClassicColors.ink else MillenniumColors.ink
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = well,
        unfocusedContainerColor = well,
        errorContainerColor = well,
        disabledContainerColor = ClassicColors.highlight,
        unfocusedBorderColor = if (classic) ClassicColors.line else MillenniumColors.fieldEdge,
        focusedTextColor = ink,
        unfocusedTextColor = ink,
    )
}

/** A field to type in, in the theme's look; everything else as Material's outlined field has it. */
@Composable
fun ThemedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = themedFieldColors(),
) = OutlinedTextField(
    value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled, readOnly = readOnly, textStyle = textStyle,
    label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, prefix = prefix, suffix = suffix,
    supportingText = supportingText, isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    singleLine = singleLine, maxLines = maxLines, minLines = minLines, interactionSource = interactionSource, shape = shape, colors = colors,
)

/** [ThemedTextField] for a value that carries its selection. */
@Composable
fun ThemedTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = themedFieldColors(),
) = OutlinedTextField(
    value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled, readOnly = readOnly, textStyle = textStyle,
    label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, prefix = prefix, suffix = suffix,
    supportingText = supportingText, isError = isError, keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
    singleLine = singleLine, maxLines = maxLines, minLines = minLines, interactionSource = interactionSource, shape = shape, colors = colors,
)

/**
 * [ThemedTextField] for a password: one line, every character hidden as soon as it is typed, and
 * not to be copied out. What is typed is read from [state].
 */
@Composable
fun ThemedSecureTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
) = OutlinedSecureTextField(
    state = state,
    modifier = modifier,
    label = label?.let { { it() } },
    textObfuscationMode = TextObfuscationMode.Hidden,
    colors = themedFieldColors(),
)

/**
 * Something a dialog holds that has a width of its own, as a clock to pick a time on: in the middle
 * of a themed dialog's window, which is as wide as dialogs go. Material's dialog is only as wide as
 * what it holds, and needs nothing done.
 */
@Composable
fun DialogCentered(content: @Composable () -> Unit) {
    if (LocalAppTheme.current == AppTheme.Standard) content()
    else Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}

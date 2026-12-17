package com.korgnote.app.ui

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * A field's [TextFieldState] for a text and caret that are held somewhere else — by what works the
 * suggestions out from them, continues a list on Enter, or writes an accepted suggestion back.
 *
 * What is typed is handed to [onValueChange] as it is typed, before the field shows it: through
 * [input], which the field has to be given. What the holder makes of it — or puts there unasked —
 * comes back as the value this is next composed with, and is written to [state] when it is not what
 * the field last said. An edit made that way is one more step of the field's undo history.
 */
internal class ControlledTextField(initial: TextFieldValue, private var onValueChange: (TextFieldValue) -> Unit) {
    val state = TextFieldState(initial.text, initial.selection)

    /** What the field last told the holder, or was last told by it. */
    private var known = initial

    /** The field's text and caret as they are now. */
    val current: TextFieldValue get() = TextFieldValue(state.text.toString(), state.selection)

    /** Hands every edit and every move of the caret to the holder, while it is being made. */
    val input = InputTransformation { tell(TextFieldValue(asCharSequence().toString(), selection)) }

    /** Tells the holder what the field holds, changed or not: a field just focused, say. */
    fun report() {
        known = current
        onValueChange(known)
    }

    private fun tell(value: TextFieldValue) {
        if (value.sameAs(known)) return
        known = value
        onValueChange(value)
    }

    /** Called on every composition, with what the holder holds and where it wants to hear of changes. */
    fun update(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit) {
        this.onValueChange = onValueChange
        if (value.sameAs(known)) return
        known = value
        state.edit { show(value) }
    }

    /** What reaches the state without being typed — undo and redo — told to the holder as well. */
    suspend fun followState() {
        snapshotFlow { current }.collect(::tell)
    }
}

private fun TextFieldValue.sameAs(other: TextFieldValue) = text == other.text && selection == other.selection

/** This buffer made to hold [value]; only what differs is replaced, so that undo steps over that alone. */
private fun TextFieldBuffer.show(value: TextFieldValue) {
    val old = asCharSequence()
    val new = value.text
    val prefix = old.commonPrefixWith(new).length
    val suffix = old.commonSuffixWith(new).length.coerceAtMost(minOf(old.length, new.length) - prefix)
    if (old.length != new.length || prefix != old.length) {
        replace(prefix, old.length - suffix, new.substring(prefix, new.length - suffix))
    }
    selection = TextRange(value.selection.start.coerceIn(0, length), value.selection.end.coerceIn(0, length))
}

/**
 * A [ControlledTextField] showing [value], kept for as long as the field is and [key] is the same:
 * with another, it is a new field, whose undo does not reach back into what the last one held.
 */
@Composable
internal fun rememberControlledTextField(
    value: TextFieldValue,
    key: Any? = Unit,
    onValueChange: (TextFieldValue) -> Unit,
): ControlledTextField {
    val field = remember(key) { ControlledTextField(value, onValueChange) }
    SideEffect { field.update(value, onValueChange) }
    LaunchedEffect(field) { field.followState() }
    return field
}

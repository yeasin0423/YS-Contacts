package com.ys.contacts.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import com.ys.contacts.ui.theme.LocalYsColors

/**
 * A bare text field that keeps its own selection.
 *
 * `BasicTextField(String)` resets the caret to the end on every change, which
 * makes editing the middle of a sentence impossible. Holding a TextFieldValue
 * here and only syncing when the outside value actually differs fixes that
 * without dragging in the whole Material TextField decoration.
 */
@Composable
fun BasicInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 6,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    textColor: androidx.compose.ui.graphics.Color = LocalYsColors.current.ink,
    placeholderColor: androidx.compose.ui.graphics.Color = LocalYsColors.current.inkFaint,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {},
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    val c = LocalYsColors.current
    val state = remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(value) {
        if (value != state.value.text) {
            state.value = TextFieldValue(value, TextRange(value.length.coerceAtMost(value.length)))
        }
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus) runCatching { focusRequester.requestFocus() }
    }

    BasicTextField(
        value = state.value,
        onValueChange = {
            state.value = it
            onValueChange(it.text)
        },
        modifier = modifier.focusRequester(focusRequester),
        textStyle = textStyle.copy(color = textColor),
        singleLine = singleLine,
        maxLines = maxLines,
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
            capitalization = capitalization,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        decorationBox = { inner ->
            if (state.value.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = placeholderColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            inner()
        },
    )
}

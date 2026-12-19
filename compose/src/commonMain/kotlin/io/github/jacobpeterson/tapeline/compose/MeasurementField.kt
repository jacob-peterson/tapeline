package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.spoken

@Composable
public fun MeasurementField(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    useKeypad: Boolean = true,
    onCommit: (Length?) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val currentOnCommit by rememberUpdatedState(onCommit)
    DisposableEffect(state) {
        state.onCommitted = { currentOnCommit(it) }
        onDispose { state.onCommitted = {} }
    }
    val errorColor = MaterialTheme.colorScheme.error
    val underline = remember(state, errorColor) { ErrorUnderline(state, errorColor) }
    val focus = remember { FocusEdge() }
    val rounded = state.roundedText
    val spoken = state.value?.spoken(state.format)

    WithoutSoftKeyboard(enabled = useKeypad) {
        OutlinedTextField(
            state = state.text,
            modifier = modifier
                .onFocusChanged {
                    if (focus.lost(it.isFocused)) state.commit()
                }
                .semantics { if (spoken != null) stateDescription = spoken },
            label = label?.let { { it() } },
            isError = state.error != null,
            supportingText = rounded?.let { { Text("≈ $it") } },
            outputTransformation = underline,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
                showKeyboardOnFocus = !useKeypad,
            ),
            onKeyboardAction = { focusManager.clearFocus() },
        )
    }
}

private class FocusEdge {
    private var focused = false

    fun lost(isFocused: Boolean): Boolean = (focused && !isFocused).also { focused = isFocused }
}

private class ErrorUnderline(
    private val state: MeasurementFieldState,
    private val color: Color,
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val index = state.error?.index ?: return
        val start = index.coerceAtMost(length - 1)
        if (start >= 0) addStyle(SpanStyle(color = color, textDecoration = TextDecoration.Underline), start, length)
    }
}

@Preview(widthDp = 320)
@Composable
private fun MeasurementFieldPreview() {
    MaterialTheme {
        Surface {
            Column {
                MeasurementField(rememberMeasurementFieldState(Length.feetAndInches(8, 3, 5, 8)), label = { Text("Width") })
                MeasurementField(
                    remember { MeasurementFieldState().apply { text.edit { append("8' 2 mm") } } },
                    label = { Text("Height") },
                )
            }
        }
    }
}

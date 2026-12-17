package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp

@Composable
public fun FractionKeypad(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(KeySpacing)) {
        KeyRow {
            for (digit in "123") Key(digit.toString()) { state.text.insert(digit.toString()) }
            Key("'") { state.text.insert("' ") }
        }
        KeyRow {
            for (digit in "456") Key(digit.toString()) { state.text.insert(digit.toString()) }
            Key("\"") { state.text.insert("\"") }
        }
        KeyRow {
            for (digit in "789") Key(digit.toString()) { state.text.insert(digit.toString()) }
            Key("⌫") { state.text.deleteBackward() }
        }
        KeyRow {
            Key("Space") { state.text.insert(" ") }
            Key("0") { state.text.insert("0") }
            Key("Done", weight = 2f) {
                state.commit()
                focusManager.clearFocus()
                onDone()
            }
        }
    }
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KeySpacing), content = content)
}

@Composable
private fun RowScope.Key(label: String, weight: Float = 1f, onClick: () -> Unit) {
    Key(label, Modifier.weight(weight), onClick)
}

@Composable
private fun Key(label: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.focusProperties { canFocus = false },
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Text(label, maxLines = 1)
    }
}

internal fun TextFieldState.insert(keys: String) {
    edit {
        val start = selection.min
        replace(start, selection.max, keys)
        selection = TextRange(start + keys.length)
    }
}

internal fun TextFieldState.deleteBackward() {
    edit {
        val start = if (selection.collapsed) (selection.start - 1).coerceAtLeast(0) else selection.min
        replace(start, selection.max, "")
        selection = TextRange(start)
    }
}

private val KeySpacing = 6.dp

package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.UnitSystem

@Composable
public fun FractionKeypad(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(KeySpacing)) {
        KeyRow {
            for (digit in "123") DigitKey(state, digit)
            Key("'") { state.text.insert("' ") }
        }
        KeyRow {
            for (digit in "456") DigitKey(state, digit)
            Key("\"") { state.text.insert("\"") }
        }
        KeyRow {
            for (digit in "789") DigitKey(state, digit)
            Key("⌫") { state.text.deleteBackward() }
        }
        KeyRow {
            Key("Space") { state.text.insert(" ") }
            DigitKey(state, '0')
            Key("Done", weight = 2f) {
                state.commit()
                focusManager.clearFocus()
                onDone()
            }
        }
        UnitToggle(state)
        when (state.format.system) {
            UnitSystem.Imperial -> FractionRows(state)
            UnitSystem.Metric -> MetricRow(state)
        }
    }
}

@Composable
private fun FractionRows(state: MeasurementFieldState) {
    val fractions = fractionKeys(state.format.precision.denominator)
    KeyRow {
        for (fraction in fractions.front) {
            Key(fraction.label) { state.text.insertAfterSpace(fraction.label) }
        }
    }
    if (fractions.scrolling.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(KeySpacing)) {
            items(fractions.scrolling, key = { it.label }) { fraction ->
                Key(fraction.label, Modifier) { state.text.insertAfterSpace(fraction.label) }
            }
        }
    }
}

@Composable
private fun MetricRow(state: MeasurementFieldState) {
    KeyRow {
        Key(".") { state.text.insert(".") }
        for (unit in MetricUnitKeys) Key(unit) { state.text.insertAfterSpace(unit) }
    }
}

@Composable
private fun UnitToggle(state: MeasurementFieldState) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        UnitChoices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = state.format.system == choice.system,
                onClick = { state.switchTo(choice.system) },
                shape = SegmentedButtonDefaults.itemShape(index, UnitChoices.size),
                modifier = Modifier.focusProperties { canFocus = false },
            ) {
                Text(choice.label, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RowScope.DigitKey(state: MeasurementFieldState, digit: Char) {
    Key(digit.toString()) { state.text.insert(digit.toString()) }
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

internal fun TextFieldState.insertAfterSpace(keys: String) {
    val before = text.getOrNull(selection.min - 1)
    insert(if (before != null && before.isDigit()) " $keys" else keys)
}

internal fun TextFieldState.deleteBackward() {
    edit {
        val start = if (selection.collapsed) (selection.start - 1).coerceAtLeast(0) else selection.min
        replace(start, selection.max, "")
        selection = TextRange(start)
    }
}

internal data class FractionKey(val numerator: Int, val denominator: Int) {
    val label: String get() = "$numerator/$denominator"
}

internal class FractionKeys(val front: List<FractionKey>, val scrolling: List<FractionKey>)

internal fun fractionKeys(denominator: Int): FractionKeys {
    val all = (1 until denominator).map { reduced(it, denominator) }
    val (front, scrolling) = all.partition { it.denominator <= FRONT_DENOMINATOR }
    return FractionKeys(front, scrolling)
}

private fun reduced(numerator: Int, denominator: Int): FractionKey {
    var n = numerator
    var d = denominator
    while (n % 2 == 0 && d % 2 == 0) {
        n /= 2
        d /= 2
    }
    return FractionKey(n, d)
}

private val MetricUnitKeys = listOf("mm", "cm", "m")

private class UnitChoice(val system: UnitSystem, val label: String)

private val UnitChoices = listOf(
    UnitChoice(UnitSystem.Imperial, "ft-in"),
    UnitChoice(UnitSystem.Metric, "mm"),
)

private const val FRONT_DENOMINATOR = 8

private val KeySpacing = 6.dp

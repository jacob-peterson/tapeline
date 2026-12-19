package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.jacobpeterson.tapeline.spoken

@Composable
public fun FractionKeypad(
    state: MeasurementFieldState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues(
        start = contentPadding.calculateStartPadding(direction),
        end = contentPadding.calculateEndPadding(direction),
    )
    Column(
        modifier.padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(KeySpacing),
    ) {
        KeyRow(sides) {
            for (digit in "123") DigitKey(state, digit)
            Key("'", spoken = "feet") { state.text.insert("' ") }
        }
        KeyRow(sides) {
            for (digit in "456") DigitKey(state, digit)
            Key("\"", spoken = "inches") { state.text.insert("\"") }
        }
        KeyRow(sides) {
            for (digit in "789") DigitKey(state, digit)
            Key("⌫", spoken = "backspace") { state.text.deleteBackward() }
        }
        KeyRow(sides) {
            Key("Space", spoken = "space") { state.text.insert(" ") }
            DigitKey(state, '0')
            Key("Done", weight = 2f, spoken = "done") {
                state.commit()
                focusManager.clearFocus()
                onDone()
            }
        }
        UnitToggle(state, sides)
        when (state.format.system) {
            UnitSystem.Imperial -> FractionRows(state, sides)
            UnitSystem.Metric -> MetricRow(state, sides)
        }
    }
}

@Composable
private fun FractionRows(state: MeasurementFieldState, sides: PaddingValues) {
    val fractions = fractionKeys(state.format.precision.denominator)
    KeyRow(sides) {
        for (fraction in fractions.front) {
            Key(fraction.label, spoken = fraction.spoken) { state.text.insertAfterSpace(fraction.label) }
        }
    }
    if (fractions.scrolling.isNotEmpty()) {
        LazyRow(contentPadding = sides, horizontalArrangement = Arrangement.spacedBy(KeySpacing)) {
            items(fractions.scrolling, key = { it.label }) { fraction ->
                Key(fraction.label, fraction.spoken, Modifier) { state.text.insertAfterSpace(fraction.label) }
            }
        }
    }
}

@Composable
private fun MetricRow(state: MeasurementFieldState, sides: PaddingValues) {
    KeyRow(sides) {
        Key(".", spoken = "point") { state.text.insert(".") }
        for (unit in MetricUnitKeys) Key(unit.label, spoken = unit.spoken) { state.text.insertAfterSpace(unit.label) }
    }
}

@Composable
private fun UnitToggle(state: MeasurementFieldState, sides: PaddingValues) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(sides)) {
        UnitChoices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = state.format.system == choice.system,
                onClick = { state.switchTo(choice.system) },
                shape = SegmentedButtonDefaults.itemShape(index, UnitChoices.size),
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .semantics { contentDescription = choice.spoken },
            ) {
                Text(choice.label, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RowScope.DigitKey(state: MeasurementFieldState, digit: Char) {
    Key(digit.toString(), spoken = digit.toString()) { state.text.insert(digit.toString()) }
}

@Composable
private fun KeyRow(sides: PaddingValues, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(sides), horizontalArrangement = Arrangement.spacedBy(KeySpacing), content = content)
}

@Composable
private fun RowScope.Key(label: String, weight: Float = 1f, spoken: String, onClick: () -> Unit) {
    Key(label, spoken, Modifier.weight(weight), onClick)
}

@Composable
private fun Key(label: String, spoken: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .focusProperties { canFocus = false }
            .semantics { contentDescription = spoken },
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

    val spoken: String get() = Length.inches(0, numerator.toLong(), denominator.toLong()).spoken(SixtyFourths)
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

private class UnitKey(val label: String, val spoken: String)

private val MetricUnitKeys = listOf(
    UnitKey("mm", "millimetres"),
    UnitKey("cm", "centimetres"),
    UnitKey("m", "metres"),
)

private class UnitChoice(val system: UnitSystem, val label: String, val spoken: String)

private val UnitChoices = listOf(
    UnitChoice(UnitSystem.Imperial, "ft-in", "feet and inches"),
    UnitChoice(UnitSystem.Metric, "mm", "millimetres"),
)

private val SixtyFourths = MeasurementFormat(precision = Precision.Fraction(64))

private const val FRONT_DENOMINATOR = 8

private val KeySpacing = 6.dp

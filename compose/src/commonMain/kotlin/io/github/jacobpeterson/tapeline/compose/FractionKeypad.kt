package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    unitSwitch: Boolean = true,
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
        when (state.format.system) {
            UnitSystem.Imperial -> FractionRows(state, sides)
            UnitSystem.Metric -> MetricRow(state, sides)
        }
        KeyRow(sides) {
            for (digit in "123") DigitKey(state, digit)
            Key("'", spoken = "feet", large = true) { state.text.insert("' ") }
        }
        KeyRow(sides) {
            for (digit in "456") DigitKey(state, digit)
            Key("\"", spoken = "inches", large = true) { state.text.insert("\"") }
        }
        KeyRow(sides) {
            for (digit in "789") DigitKey(state, digit)
            Key("⌫", spoken = "backspace", icon = BackspaceIcon) { state.text.deleteBackward() }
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
        if (unitSwitch) UnitSwitch(state, Modifier.fillMaxWidth().padding(sides))
    }
}

@Composable
private fun FractionRows(state: MeasurementFieldState, sides: PaddingValues) {
    val fractions = fractionKeys(state.format.precision.denominator)
    KeyRow(sides) {
        for (fraction in fractions.front) {
            Key(fraction.label, spoken = fraction.spoken) { state.text.insertAfterSpace(fraction.label) }
        }
        if (fractions.more.isNotEmpty()) MoreFractions(state, fractions.more)
    }
}

@Composable
private fun RowScope.MoreFractions(state: MeasurementFieldState, fractions: List<FractionKey>) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.weight(1f)) {
        Key("⋮", spoken = "more fractions", Modifier.fillMaxWidth(), icon = MoreIcon) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Column(
                Modifier.padding(horizontal = KeySpacing),
                verticalArrangement = Arrangement.spacedBy(KeySpacing),
            ) {
                for (row in fractions.chunked(MORE_COLUMNS)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(KeySpacing)) {
                        for (fraction in row) {
                            Key(fraction.label, fraction.spoken, Modifier.width(MoreKeyWidth)) {
                                state.text.insertAfterSpace(fraction.label)
                                open = false
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricRow(state: MeasurementFieldState, sides: PaddingValues) {
    KeyRow(sides) {
        Key(".", spoken = "point", icon = DecimalPointIcon) { state.text.insert(".") }
        for (unit in MetricUnitKeys) Key(unit.label, spoken = unit.spoken) { state.text.insertAfterSpace(unit.label) }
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
private fun RowScope.Key(
    label: String,
    weight: Float = 1f,
    spoken: String,
    large: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Key(label, spoken, Modifier.weight(weight), large, icon, onClick)
}

@Composable
private fun Key(
    label: String,
    spoken: String,
    modifier: Modifier,
    large: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .height(KeyHeight)
            .focusProperties { canFocus = false }
            .semantics { contentDescription = spoken },
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(IconSize))
        } else {
            Text(label, maxLines = 1, fontSize = if (large) LargeKeyText else TextUnit.Unspecified)
        }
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

internal class FractionKeys(val front: List<FractionKey>, val more: List<FractionKey>)

internal fun fractionKeys(denominator: Int): FractionKeys {
    val all = (1 until denominator).map { reduced(it, denominator) }
    val (front, more) = all.partition { it.denominator <= FRONT_DENOMINATOR }
    return FractionKeys(front, more)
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

private val SixtyFourths = MeasurementFormat(precision = Precision.Fraction(64))

private const val FRONT_DENOMINATOR = 8

private const val MORE_COLUMNS = 4

private val MoreKeyWidth = 64.dp

private val KeySpacing = 6.dp

private val LargeKeyText = 24.sp

private val KeyHeight = 40.dp

private val IconSize = 22.dp

@Preview(widthDp = 360)
@Composable
private fun FractionKeypadPreview() {
    MaterialTheme {
        Surface { FractionKeypad(rememberMeasurementFieldState(Length.feetAndInches(8, 3, 5, 8))) }
    }
}

@Preview(widthDp = 360)
@Composable
private fun MetricKeypadPreview() {
    MaterialTheme {
        Surface { FractionKeypad(rememberMeasurementFieldState(Length.millimetres(2445), MeasurementFormat(system = UnitSystem.Metric))) }
    }
}

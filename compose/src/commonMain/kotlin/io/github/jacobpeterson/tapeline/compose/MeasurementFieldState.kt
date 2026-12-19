package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.LengthParser
import io.github.jacobpeterson.tapeline.LengthUnit
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.ParseOptions
import io.github.jacobpeterson.tapeline.ParseResult
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.jacobpeterson.tapeline.format

@Stable
public class MeasurementFieldState private constructor(
    initialText: String,
    format: MeasurementFormat,
) {
    public constructor(
        initial: Length? = null,
        format: MeasurementFormat = MeasurementFormat(),
    ) : this(initial?.format(format).orEmpty(), format)

    public val text: TextFieldState = TextFieldState(initialText)

    public var format: MeasurementFormat by mutableStateOf(format)

    internal var onCommitted: (Length?) -> Unit = {}

    private var committedText: String = initialText

    private val result: ParseResult? by derivedStateOf {
        val typed = text.text
        if (typed.isBlank()) null else LengthParser.parse(typed.toString(), this.format.parseOptions())
    }

    public val value: Length? get() = (result as? ParseResult.Valid)?.length

    public val wasRounded: Boolean get() = (result as? ParseResult.Valid)?.wasRounded == true

    public val roundedText: String? get() = value?.takeIf { wasRounded }?.format(format)

    public val error: ParseResult.Invalid? get() = result as? ParseResult.Invalid

    public fun setValue(length: Length?) {
        show(length)
        committedText = text.text.toString()
    }

    public fun switchTo(system: UnitSystem) {
        val current = value
        val wasCommitted = text.text.toString() == committedText
        format = format.copy(system = system)
        if (current != null) show(current)
        if (wasCommitted) committedText = text.text.toString()
    }

    public fun commit() {
        val committed = when (val current = result) {
            null -> null
            is ParseResult.Valid -> current.length
            is ParseResult.Invalid -> return
        }
        show(committed)
        val shown = text.text.toString()
        if (shown == committedText) return
        committedText = shown
        onCommitted(committed)
    }

    private fun show(length: Length?) {
        if (length == null) text.clearText() else text.setTextAndPlaceCursorAtEnd(length.format(format))
    }

    internal companion object {
        fun saver(format: MeasurementFormat): Saver<MeasurementFieldState, Any> = listSaver(
            save = { listOf(it.text.text.toString(), it.format.system.name) },
            restore = { (text, system) -> MeasurementFieldState(text, format.copy(system = UnitSystem.valueOf(system))) },
        )
    }
}

@Composable
public fun rememberMeasurementFieldState(
    initial: Length? = null,
    format: MeasurementFormat = MeasurementFormat(),
): MeasurementFieldState {
    val state = rememberSaveable(saver = MeasurementFieldState.saver(format)) {
        MeasurementFieldState(initial, format)
    }
    val passed = remember { FormatEdge(format) }
    SideEffect { if (passed.changed(format)) state.format = format }
    return state
}

private class FormatEdge(private var last: MeasurementFormat) {
    fun changed(format: MeasurementFormat): Boolean = (format != last).also { last = format }
}

private fun MeasurementFormat.parseOptions(): ParseOptions = ParseOptions(
    precision = precision,
    metricPrecision = metricPrecision,
    bareUnit = if (system == UnitSystem.Metric) LengthUnit.Millimetres else LengthUnit.Inches,
)

@Preview
@Composable
private fun RememberedStatePreview() {
    val state = rememberMeasurementFieldState(Length.feetAndInches(8, 3, 5, 8))
    MaterialTheme {
        Surface { Text(state.text.text.toString()) }
    }
}

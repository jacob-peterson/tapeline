package io.github.jacobpeterson.tapeline.sample

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.ImperialStyle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.MetricUnit
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.MeasurementFieldState
import io.github.jacobpeterson.tapeline.compose.RulerPicker
import io.github.jacobpeterson.tapeline.compose.rememberMeasurementFieldState
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.tapeline.spoken

@Composable
fun SampleApp() {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SampleScreen(Modifier.widthIn(max = 480.dp).fillMaxWidth())
            }
        }
    }
}

@Composable
fun SampleScreen(modifier: Modifier = Modifier) {
    val state = rememberMeasurementFieldState(initial = Length.feetAndInches(8, 3, 5, 8))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tapeline", style = MaterialTheme.typography.headlineMedium)
        MeasurementField(state, Modifier.fillMaxWidth(), label = { Text("Length") })
        FractionKeypad(state)
        Ruler(state)
        Readout(state)
        Setting("Units") { Choices(SystemChoices, state.format.system) { state.switchTo(it) } }
        when (state.format.system) {
            UnitSystem.Imperial -> {
                Setting("Precision") {
                    Choices(FractionChoices, state.format.precision) { state.update { copy(precision = it) } }
                }
                Setting("Style") {
                    Choices(ImperialStyleChoices, state.format.imperialStyle) { state.update { copy(imperialStyle = it) } }
                }
            }
            UnitSystem.Metric -> {
                Setting("Precision") {
                    Choices(MillimetreChoices, state.format.metricPrecision) { state.update { copy(metricPrecision = it) } }
                }
                Setting("Style") {
                    Choices(MetricUnitChoices, state.format.metricUnit) { state.update { copy(metricUnit = it) } }
                }
            }
        }
    }
}

@Composable
internal fun Ruler(state: MeasurementFieldState) {
    var lastValid by remember { mutableStateOf(state.value ?: Length.Zero) }
    LaunchedEffect(state.value) { state.value?.let { lastValid = it } }
    RulerPicker(
        value = (state.value ?: lastValid).coerceIn(RulerRange),
        onValueChange = state::setValue,
        range = RulerRange,
        format = state.format,
    )
}

@Composable
private fun Readout(state: MeasurementFieldState) {
    val value = state.value
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Formatted: ${value?.format(state.format) ?: "–"}")
        Text("Spoken: ${value?.spoken(state.format) ?: "–"}")
        Text("Ticks: ${value?.ticks ?: "–"}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Setting(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
private fun <T> Choices(choices: List<Choice<T>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        choices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice.value == selected,
                onClick = { onSelect(choice.value) },
                shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                icon = {},
            ) {
                Text(choice.label, maxLines = 1)
            }
        }
    }
}

private fun MeasurementFieldState.update(change: MeasurementFormat.() -> MeasurementFormat) {
    format = format.change()
}

private val RulerRange = Length.Zero..Length.feetAndInches(20)

private class Choice<T>(val value: T, val label: String)

private val SystemChoices = listOf(
    Choice(UnitSystem.Imperial, "Imperial"),
    Choice(UnitSystem.Metric, "Metric"),
)

private val FractionChoices = listOf(2, 4, 8, 16, 32, 64).map { Choice(Precision.Fraction(it), "1/$it") }

private val MillimetreChoices = listOf(1, 5, 10).map { Choice(Precision.Millimetres(it), "$it mm") }

private val ImperialStyleChoices = listOf(
    Choice(ImperialStyle.FeetAndInches, "8' 3 5/8\""),
    Choice(ImperialStyle.DecimalInches, "99.625\""),
)

private val MetricUnitChoices = listOf(
    Choice(MetricUnit.Millimetres, "mm"),
    Choice(MetricUnit.Centimetres, "cm"),
    Choice(MetricUnit.Metres, "m"),
)

@Preview(widthDp = 420, heightDp = 900)
@Composable
private fun SampleAppPreview() = SampleApp()

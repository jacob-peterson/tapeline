package io.github.jacobpeterson.tapeline.compose

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.tapeline.UnitSystem

@Composable
public fun UnitSwitch(state: MeasurementFieldState, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier) {
        UnitChoices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = state.format.system == choice.system,
                onClick = { state.switchTo(choice.system) },
                shape = SegmentedButtonDefaults.itemShape(index, UnitChoices.size),
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .semantics { contentDescription = choice.spoken },
                icon = {},
            ) {
                Text(choice.label, maxLines = 1)
            }
        }
    }
}

private class UnitChoice(val system: UnitSystem, val label: String, val spoken: String)

private val UnitChoices = listOf(
    UnitChoice(UnitSystem.Imperial, "ft-in", "feet and inches"),
    UnitChoice(UnitSystem.Metric, "mm", "millimetres"),
)

@Preview
@Composable
private fun UnitSwitchPreview() {
    MaterialTheme {
        Surface { UnitSwitch(rememberMeasurementFieldState()) }
    }
}

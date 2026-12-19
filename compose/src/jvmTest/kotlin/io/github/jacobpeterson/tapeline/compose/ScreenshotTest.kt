package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScreenshotTest {
    @Test
    fun fieldLight() = capture("field-light", dark = false) { Fields() }

    @Test
    fun fieldDark() = capture("field-dark", dark = true) { Fields() }

    @Test
    fun keypadLight() = capture("keypad-light", dark = false) { Keypad(UnitSystem.Imperial) }

    @Test
    fun keypadDark() = capture("keypad-dark", dark = true) { Keypad(UnitSystem.Imperial) }

    @Test
    fun metricKeypadLight() = capture("keypad-metric-light", dark = false) { Keypad(UnitSystem.Metric) }

    @Test
    fun metricKeypadDark() = capture("keypad-metric-dark", dark = true) { Keypad(UnitSystem.Metric) }

    @Test
    fun rulerLight() = capture("ruler-light", dark = false) { Rulers() }

    @Test
    fun rulerDark() = capture("ruler-dark", dark = true) { Rulers() }

    @Composable
    private fun Rulers() {
        RulerPicker(Length.inches(32, 3, 8), {}, Length.Zero..Length.feetAndInches(8))
        RulerPicker(
            Length.millimetres(812),
            {},
            Length.Zero..Length.millimetres(2440),
            format = MeasurementFormat(system = UnitSystem.Metric),
        )
    }

    @Composable
    private fun Fields() {
        MeasurementField(
            state = typed("3 21/32"),
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Width") },
        )
        MeasurementField(
            state = typed("8' 2 mm"),
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Height") },
        )
    }

    @Composable
    private fun Keypad(system: UnitSystem) {
        val state = rememberMeasurementFieldState(
            initial = Length.feetAndInches(8, 3, 5, 8),
            format = MeasurementFormat(system = system),
        )
        MeasurementField(state, Modifier.fillMaxWidth(), label = { Text("Length") })
        FractionKeypad(state)
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) =
        runDesktopComposeUiTest(width = 2 * WIDTH, height = 2 * HEIGHT) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                        Surface(Modifier.testTag(SHOT)) {
                            Column(
                                Modifier.width(WIDTH.dp).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) { content() }
                        }
                    }
                }
            }
            onNodeWithTag(SHOT).captureRoboImage("screenshots/$name.png")
        }

    @Composable
    private fun typed(text: String) = remember {
        MeasurementFieldState().apply { this.text.setTextAndPlaceCursorAtEnd(text) }
    }

    private companion object {
        const val SHOT = "shot"
        const val WIDTH = 360
        const val HEIGHT = 720
    }
}

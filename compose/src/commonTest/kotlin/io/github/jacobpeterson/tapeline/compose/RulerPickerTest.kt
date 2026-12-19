package io.github.jacobpeterson.tapeline.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RulerPickerTest {
    private val start = Length.inches(32)
    private val sixteenth = Length.inches(0, 1, 16)

    private fun ComposeUiTest.showRuler(
        initial: Length = start,
        range: ClosedRange<Length> = Length.Zero..Length.feetAndInches(8),
        format: MeasurementFormat = MeasurementFormat(),
    ): () -> Length {
        var value by mutableStateOf(initial)
        setContent { RulerPicker(value, { value = it }, range, Modifier.testTag(RULER), format) }
        waitForIdle()
        return { value }
    }

    @Test
    fun draggingTheTapeLeftRaisesTheValueOntoTheGrid() = runComposeUiTest {
        val value = showRuler()

        onNodeWithTag(RULER).performTouchInput {
            down(center)
            moveBy(center.copy(x = -137f, y = 0f), delayMillis = 400)
            up()
        }
        waitForIdle()

        assertTrue(value() > start)
        assertEquals(0L, value().ticks % sixteenth.ticks)
    }

    @Test
    fun theTapeStopsAtTheEndOfItsRange() = runComposeUiTest {
        val end = Length.inches(33)
        val value = showRuler(range = Length.Zero..end)

        onNodeWithTag(RULER).performTouchInput {
            down(center)
            moveBy(center.copy(x = -width.toFloat(), y = 0f), delayMillis = 400)
            up()
        }
        waitForIdle()

        assertEquals(end, value())
    }

    private companion object {
        const val RULER = "ruler"
    }
}

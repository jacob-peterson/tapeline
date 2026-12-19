package io.github.jacobpeterson.tapeline.compose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RulerPickerTest {
    private val start = Length.inches(32)
    private val sixteenth = Length.inches(0, 1, 16)

    private val haptics = RecordingHaptics()

    private fun ComposeUiTest.showRuler(
        initial: Length = start,
        range: ClosedRange<Length> = Length.Zero..Length.feetAndInches(8),
        format: MeasurementFormat = MeasurementFormat(),
    ): () -> Length {
        var value by mutableStateOf(initial)
        setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                RulerPicker(value, { value = it }, range, Modifier.testTag(RULER), format)
            }
        }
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

    @Test
    fun eachWholeInchCrossedTicksOnce() = runComposeUiTest {
        val value = showRuler(initial = Length.inches(32, 1, 2))
        val threeInches = with(density) { 3 * 96.dp.toPx() }

        onNodeWithTag(RULER).performTouchInput {
            down(center)
            moveBy(Offset(-viewConfiguration.touchSlop - 1f, 0f))
            repeat(30) { moveBy(Offset(-threeInches / 30, 0f), delayMillis = 100) }
            advanceEventTime(1000)
            up()
        }
        waitForIdle()

        assertEquals(Length.inches(35, 1, 2), value())
        assertEquals(List(3) { HapticFeedbackType.SegmentTick }, haptics.performed)
    }

    @Test
    fun aValueSetFromOutsideDoesNotTick() = runComposeUiTest {
        var value by mutableStateOf(Length.inches(32))
        setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                RulerPicker(value, { value = it }, Length.Zero..Length.feetAndInches(8))
            }
        }
        runOnIdle { value = Length.inches(40) }
        waitForIdle()

        assertTrue(haptics.performed.isEmpty())
    }

    @Test
    fun aFlingCarriesPastTheFingerAndSettlesOnAStep() = runComposeUiTest {
        val value = showRuler()
        val oneInch = with(density) { 96.dp.toPx() }

        onNodeWithTag(RULER).performTouchInput { swipeLeft(startX = centerX + oneInch / 2, endX = centerX - oneInch / 2, durationMillis = 60) }
        waitForIdle()

        assertTrue(value() > start + Length.inches(1))
        assertEquals(0L, value().ticks % sixteenth.ticks)
        assertEquals(value().ticks.toFloat(), onNodeWithTag(RULER).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current)
    }

    @Test
    fun aMetricTapeSettlesOnAWholeMillimetre() = runComposeUiTest {
        val value = showRuler(initial = Length.millimetres(800), format = MeasurementFormat(system = UnitSystem.Metric))

        onNodeWithTag(RULER).performTouchInput { swipeRight(startX = centerX - 37f, endX = centerX + 37f, durationMillis = 80) }
        waitForIdle()

        assertTrue(value() < Length.millimetres(800))
        assertEquals(0L, value().ticks % Length.TICKS_PER_MM)
    }

    @Test
    fun screenReadersSeeTheRangeAndHearTheValue() = runComposeUiTest {
        showRuler(range = Length.Zero..Length.feetAndInches(8))

        val node = onNodeWithTag(RULER).fetchSemanticsNode()
        val info = node.config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(start.ticks.toFloat(), info.current)
        assertEquals(0f..Length.feetAndInches(8).ticks.toFloat(), info.range)
        assertEquals(96 * 16 - 1, info.steps)
        onNodeWithTag(RULER).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 feet 8 inches"))
    }

    @Test
    fun settingProgressLandsOnTheNearestStepInRange() = runComposeUiTest {
        val value = showRuler(range = Length.Zero..Length.inches(40))

        onNodeWithTag(RULER).performSemanticsAction(SemanticsActions.SetProgress) { it(Length.inches(12, 3, 32).ticks.toFloat()) }
        assertEquals(Length.inches(12, 1, 8), value())

        onNodeWithTag(RULER).performSemanticsAction(SemanticsActions.SetProgress) { it(Length.inches(90).ticks.toFloat()) }
        assertEquals(Length.inches(40), value())
        onNodeWithTag(RULER).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "3 feet 4 inches"))
    }

    private class RecordingHaptics : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private companion object {
        const val RULER = "ruler"
    }
}

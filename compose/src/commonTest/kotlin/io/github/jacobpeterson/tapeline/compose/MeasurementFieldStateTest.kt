package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.MetricUnit
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.tapeline.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeasurementFieldStateTest {
    private val wall = Length.feetAndInches(8, 3, 5, 8)

    private fun MeasurementFieldState.type(keys: String) {
        for (key in keys) text.edit { append(key) }
    }

    private fun MeasurementFieldState.backspace() {
        text.edit { delete(length - 1, length) }
    }

    private val MeasurementFieldState.shown: String get() = text.text.toString()

    @Test
    fun startsEmptyWithNoError() {
        val state = MeasurementFieldState()
        assertEquals("", state.shown)
        assertNull(state.value)
        assertNull(state.error)
        assertFalse(state.wasRounded)
    }

    @Test
    fun startsFromAnInitialValueInCanonicalForm() {
        val state = MeasurementFieldState(wall)
        assertEquals("8' 3 5/8\"", state.shown)
        assertEquals(wall, state.value)
    }

    @Test
    fun readsTheLengthAfterEveryKey() {
        val state = MeasurementFieldState()
        state.type("8")
        assertEquals(Length.inches(8), state.value)
        state.type("'")
        assertEquals(Length.feetAndInches(8), state.value)
        state.type(" 3 5")
        assertNull(state.value)
        assertEquals(5, state.error?.index)
        state.type("/8\"")
        assertEquals(wall, state.value)
        assertNull(state.error)
    }

    @Test
    fun backspaceToEmptyClearsTheError() {
        val state = MeasurementFieldState()
        state.type("x")
        assertEquals(0, state.error?.index)
        state.backspace()
        assertNull(state.error)
        assertNull(state.value)
    }

    @Test
    fun blankTextIsNotAnError() {
        val state = MeasurementFieldState()
        state.type("   ")
        assertNull(state.error)
        assertNull(state.value)
    }

    @Test
    fun roundsToThePrecisionAndOffersTheRoundedText() {
        val state = MeasurementFieldState()
        state.type("3 21/32\"")
        assertEquals(Length.inches(3, 11, 16), state.value)
        assertTrue(state.wasRounded)
        assertEquals("3 11/16\"", state.roundedText)
    }

    @Test
    fun exactEntriesHaveNoRoundedText() {
        val state = MeasurementFieldState()
        state.type("99.625\"")
        assertEquals(wall, state.value)
        assertFalse(state.wasRounded)
        assertNull(state.roundedText)
    }

    @Test
    fun aFinerPrecisionStopsTheRounding() {
        val state = MeasurementFieldState()
        state.type("3 21/32\"")
        state.format = MeasurementFormat(precision = Precision.Fraction(32))
        assertEquals(Length.inches(3, 21, 32), state.value)
        assertFalse(state.wasRounded)
    }

    @Test
    fun pointsAtTheBadCharacter() {
        val cases = mapOf("5/0\"" to 2, "8' 2 mm" to 5, "-3\"" to 0, "8 3" to 2)
        for ((typed, index) in cases) {
            val state = MeasurementFieldState()
            state.type(typed)
            assertNull(state.value, typed)
            assertEquals(index, state.error?.index, typed)
        }
    }

    @Test
    fun bareNumbersFollowTheUnitSystem() {
        val state = MeasurementFieldState(format = MeasurementFormat(system = UnitSystem.Metric))
        state.type("2445")
        assertEquals(Length.millimetres(2445), state.value)
        state.format = MeasurementFormat()
        assertEquals(Length.inches(2445), state.value)
    }

    @Test
    fun commitRewritesTheTextInCanonicalForm() {
        val cases = mapOf(
            "99 5/8" to "8' 3 5/8\"",
            "8'3-5/8\"" to "8' 3 5/8\"",
            "8 ft 3 in" to "8' 3\"",
            "8' 14\"" to "9' 2\"",
            "13/8\"" to "1 5/8\"",
            "96" to "8'",
        )
        for ((typed, canonical) in cases) {
            val state = MeasurementFieldState()
            state.type(typed)
            val before = state.value
            state.commit()
            assertEquals(canonical, state.shown, typed)
            assertEquals(before, state.value, typed)
            assertEquals(canonical.length, state.text.selection.start, typed)
        }
    }

    @Test
    fun commitWritesTheRoundedValue() {
        val state = MeasurementFieldState()
        state.type("3 21/32\"")
        state.commit()
        assertEquals("3 11/16\"", state.shown)
        assertFalse(state.wasRounded)
        assertNull(state.roundedText)
    }

    @Test
    fun commitInTheChosenMetricUnit() {
        val state = MeasurementFieldState(
            format = MeasurementFormat(system = UnitSystem.Metric, metricUnit = MetricUnit.Centimetres),
        )
        state.type("2444.5mm")
        state.commit()
        assertEquals("244.5 cm", state.shown)
        assertEquals(Length.millimetres(2445), state.value)
    }

    @Test
    fun commitKeepsInvalidText() {
        val state = MeasurementFieldState()
        state.type("8' 2 mm")
        state.commit()
        assertEquals("8' 2 mm", state.shown)
        assertEquals(5, state.error?.index)
    }

    @Test
    fun commitClearsBlankText() {
        val state = MeasurementFieldState()
        state.type("  ")
        state.commit()
        assertEquals("", state.shown)
    }

    @Test
    fun setValueReplacesTheText() {
        val state = MeasurementFieldState()
        state.text.setTextAndPlaceCursorAtEnd("garbage")
        state.setValue(wall)
        assertEquals("8' 3 5/8\"", state.shown)
        assertEquals(wall, state.value)
        assertNull(state.error)
        state.setValue(null)
        assertEquals("", state.shown)
        assertNull(state.value)
    }

    @Test
    fun switchingUnitsReformatsTheText() {
        val state = MeasurementFieldState(wall)
        state.switchTo(UnitSystem.Metric)
        assertEquals("2530 mm", state.shown)
        assertEquals(Length.millimetres(2530), state.value)
        state.switchTo(UnitSystem.Imperial)
        assertEquals("8' 3 5/8\"", state.shown)
    }

    @Test
    fun switchingUnitsKeepsInvalidAndBlankText() {
        val state = MeasurementFieldState()
        state.switchTo(UnitSystem.Metric)
        assertEquals("", state.shown)
        assertEquals(UnitSystem.Metric, state.format.system)
        state.type("8' 2 mm")
        state.switchTo(UnitSystem.Imperial)
        assertEquals("8' 2 mm", state.shown)
    }

    @Test
    fun commitReportsOnlyChanges() {
        val state = MeasurementFieldState(wall)
        val commits = mutableListOf<Length?>()
        state.onCommitted = { commits += it }
        state.commit()
        state.text.setTextAndPlaceCursorAtEnd("99 5/8")
        state.commit()
        state.text.setTextAndPlaceCursorAtEnd("96")
        state.commit()
        state.text.setTextAndPlaceCursorAtEnd(" ")
        state.commit()
        assertEquals(listOf(Length.feetAndInches(8), null), commits)
    }

    @Test
    fun setValueIsNotReportedAsACommit() {
        val state = MeasurementFieldState()
        val commits = mutableListOf<Length?>()
        state.onCommitted = { commits += it }
        state.setValue(wall)
        state.commit()
        assertEquals(emptyList<Length?>(), commits)
    }

    @Test
    fun anEditStaysUncommittedAcrossAUnitSwitch() {
        val state = MeasurementFieldState(wall)
        val commits = mutableListOf<Length?>()
        state.onCommitted = { commits += it }
        state.text.setTextAndPlaceCursorAtEnd("96")
        state.switchTo(UnitSystem.Metric)
        state.commit()
        assertEquals(listOf<Length?>(Length.millimetres(2438)), commits)

        commits.clear()
        state.switchTo(UnitSystem.Imperial)
        state.commit()
        assertEquals(emptyList<Length?>(), commits)
    }
}

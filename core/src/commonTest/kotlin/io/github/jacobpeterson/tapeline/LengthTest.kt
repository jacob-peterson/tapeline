package io.github.jacobpeterson.tapeline

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LengthTest {
    @Test
    fun feetAndInchesAddUp() {
        assertEquals(Length.inches(99, 5, 8), Length.feetAndInches(8, 3, 5, 8))
        assertEquals(Length.inches(96), Length.feetAndInches(8))
    }

    @Test
    fun arithmeticIsExact() {
        val quarter = Length.inches(1) / 4
        assertEquals(Length.inches(0, 1, 4), quarter)
        assertEquals(Length.inches(1), quarter * 4)
        assertEquals(Length.Zero, Length.inches(3) - Length.inches(3))
        assertEquals(Length(-8_128), -Length.inches(1))
    }

    @Test
    fun divisionDropsRemainderTicksTowardZero() {
        assertEquals(Length(2), Length(7) / 3)
        assertEquals(Length(-2), Length(-7) / 3)
    }

    @Test
    fun lengthsCompareByTicks() {
        assertTrue(Length.millimetres(25) < Length.inches(1))
        assertTrue(Length.millimetres(26) > Length.inches(1))
    }

    @Test
    fun fractionsFinerThanATickAreRefused() {
        assertFailsWith<IllegalArgumentException> { Length.inches(0, 1, 3) }
        assertFailsWith<IllegalArgumentException> { Length.inches(0, 1, 0) }
        assertFailsWith<IllegalArgumentException> { Length.inches(0, -1, 2) }
    }

    @Test
    fun roundsToTheNearestSixteenthWithTiesUp() {
        val sixteenth = Precision.Sixteenth
        // 3 21/32" is exactly halfway between 3 10/16" and 3 11/16".
        assertEquals(Length.inches(3, 11, 16), Length.inches(3, 21, 32).roundTo(sixteenth))
        assertEquals(Length.inches(3, 10, 16), Length.inches(3, 41, 64).roundTo(sixteenth))
        assertEquals(Length.inches(3, 10, 16), Length.inches(3, 10, 16).roundTo(sixteenth))
    }

    @Test
    fun roundingDownAndUpMoveToTheNeighbouringStep() {
        val length = Length.inches(3, 1, 64)
        assertEquals(Length.inches(3), length.roundTo(Precision.Sixteenth, Rounding.Down))
        assertEquals(Length.inches(3, 1, 16), length.roundTo(Precision.Sixteenth, Rounding.Up))
        assertEquals(Length.inches(3), length.roundTo(Precision.Sixteenth, Rounding.Nearest))
    }

    @Test
    fun aLengthOnTheGridDoesNotMove() {
        val length = Length.inches(7, 3, 16)
        for (rounding in Rounding.entries) {
            assertEquals(length, length.roundTo(Precision.Sixteenth, rounding))
        }
    }

    @Test
    fun roundsToWholeMillimetres() {
        val halfwayTo2446 = Length.millimetres(2445) + Length(160)
        assertEquals(Length.millimetres(2446), halfwayTo2446.roundTo(Precision.Millimetre))
        assertEquals(Length.millimetres(2445), halfwayTo2446.roundTo(Precision.Millimetre, Rounding.Down))
        val justUnder = Length.millimetres(2445) + Length(159)
        assertEquals(Length.millimetres(2445), justUnder.roundTo(Precision.Millimetre))
        assertEquals(Length.millimetres(2450), Length.millimetres(2448).roundTo(Precision.Millimetres(5)))
    }

    @Test
    fun negativeLengthsRoundToTheMirrorImage() {
        val length = Length.inches(3, 21, 32)
        val sixteenth = Precision.Sixteenth
        assertEquals(-length.roundTo(sixteenth), (-length).roundTo(sixteenth))
        assertEquals(-length.roundTo(sixteenth, Rounding.Up), (-length).roundTo(sixteenth, Rounding.Up))
    }

    @Test
    fun precisionRejectsUnsupportedSteps() {
        assertFailsWith<IllegalArgumentException> { Precision.Fraction(3) }
        assertFailsWith<IllegalArgumentException> { Precision.Millimetres(0) }
        assertEquals(508L, Precision.Fraction(16).stepTicks)
        assertEquals(127L, Precision.Fraction(64).stepTicks)
    }
}

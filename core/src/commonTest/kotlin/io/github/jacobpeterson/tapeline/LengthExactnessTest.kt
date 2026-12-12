package io.github.jacobpeterson.tapeline

import kotlin.test.Test
import kotlin.test.assertEquals

class LengthExactnessTest {
    @Test
    fun oneInchIs8128Ticks() {
        assertEquals(8_128L, Length.inches(1).ticks)
        assertEquals(8_128L, Length.TICKS_PER_INCH)
    }

    @Test
    fun aSixtyFourthOfAnInchIsExactly127Ticks() {
        assertEquals(127L, Length.inches(0, 1, 64).ticks)
    }

    @Test
    fun aMillimetreIsExactly320Ticks() {
        assertEquals(320L, Length.millimetres(1).ticks)
        assertEquals(320L, Length.TICKS_PER_MM)
    }

    @Test
    fun every64thOfAnInchIsAWholeNumberOfTicks() {
        for (n in 0..64L) {
            assertEquals(n * 127, Length.inches(0, n, 64).ticks)
        }
    }

    @Test
    fun equivalentFractionsAreTheSameLength() {
        assertEquals(Length.inches(0, 5, 8), Length.inches(0, 10, 16))
        assertEquals(Length.inches(0, 5, 8), Length.inches(0, 40, 64))
        assertEquals(Length.inches(0, 1, 2), Length.inches(0, 32, 64))
    }

    @Test
    fun tenInchesIsExactly254Millimetres() {
        assertEquals(Length.inches(10), Length.millimetres(254))
        assertEquals(Length.inches(1), Length.millimetres(254) / 10)
    }

    @Test
    fun imperialAndMetricAddWithoutDrift() {
        val sum = Length.inches(0, 1, 64) + Length.millimetres(1)
        assertEquals(447L, sum.ticks)
        assertEquals(Length.inches(0, 1, 64), sum - Length.millimetres(1))
        assertEquals(Length.millimetres(1), sum - Length.inches(0, 1, 64))
    }
}

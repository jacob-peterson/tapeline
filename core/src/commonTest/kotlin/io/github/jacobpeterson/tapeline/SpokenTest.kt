package io.github.jacobpeterson.tapeline

import kotlin.test.Test
import kotlin.test.assertEquals

class SpokenTest {
    private val metric = MeasurementFormat(system = UnitSystem.Metric)

    @Test
    fun feetInchesAndAFraction() {
        assertEquals("8 feet 3 and 5 eighths inches", Length.feetAndInches(8, 3, 5, 8).spoken())
        assertEquals("1 foot 1 inch", Length.feetAndInches(1, 1).spoken())
        assertEquals("1 and 1 half inches", Length.inches(1, 1, 2).spoken())
    }

    @Test
    fun zeroPartsDrop() {
        assertEquals("8 feet", Length.inches(96).spoken())
        assertEquals("8 feet 1 half of an inch", Length.feetAndInches(8, 0, 1, 2).spoken())
        assertEquals("5 eighths of an inch", Length.inches(0, 5, 8).spoken())
        assertEquals("3 inches", Length.inches(3).spoken())
        assertEquals("0 inches", Length.Zero.spoken())
    }

    @Test
    fun everyDenominatorHasAWord() {
        val format = MeasurementFormat(precision = Precision.Fraction(64))
        assertEquals("1 quarter of an inch", Length.inches(0, 1, 4).spoken(format))
        assertEquals("3 quarters of an inch", Length.inches(0, 3, 4).spoken(format))
        assertEquals("2 and 15 sixteenths inches", Length.inches(2, 15, 16).spoken(format))
        assertEquals("21 thirty-seconds of an inch", Length.inches(0, 21, 32).spoken(format))
        assertEquals("1 sixty-fourth of an inch", Length.inches(0, 1, 64).spoken(format))
    }

    @Test
    fun roundsLikeFormat() {
        assertEquals("3 and 11 sixteenths inches", Length.inches(3, 21, 32).spoken())
        assertEquals("1 foot", Length.inches(11, 63, 64).spoken())
    }

    @Test
    fun decimalInches() {
        val format = MeasurementFormat(imperialStyle = ImperialStyle.DecimalInches)
        assertEquals("99.625 inches", Length.feetAndInches(8, 3, 5, 8).spoken(format))
        assertEquals("1 inch", Length.inches(1).spoken(format))
    }

    @Test
    fun metricUnits() {
        val length = Length.millimetres(2445)
        assertEquals("2445 millimetres", length.spoken(metric))
        assertEquals("1 millimetre", Length.millimetres(1).spoken(metric))
        assertEquals("244.5 centimetres", length.spoken(metric.copy(metricUnit = MetricUnit.Centimetres)))
        assertEquals("2.445 metres", length.spoken(metric.copy(metricUnit = MetricUnit.Metres)))
        assertEquals("2.4 metres", Length.millimetres(2400).spoken(metric.copy(metricUnit = MetricUnit.Metres)))
        assertEquals("1 metre", Length.millimetres(1000).spoken(metric.copy(metricUnit = MetricUnit.Metres)))
        assertEquals("0.007 metres", Length.millimetres(7).spoken(metric.copy(metricUnit = MetricUnit.Metres)))
    }

    @Test
    fun negativesSayMinus() {
        assertEquals("minus 8 feet 3 and 5 eighths inches", (-Length.feetAndInches(8, 3, 5, 8)).spoken())
        assertEquals("minus 2445 millimetres", (-Length.millimetres(2445)).spoken(metric))
        assertEquals("0 inches", Length(-10).spoken())
    }
}

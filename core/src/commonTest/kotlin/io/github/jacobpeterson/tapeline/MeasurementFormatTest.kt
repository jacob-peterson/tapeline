package io.github.jacobpeterson.tapeline

import kotlin.test.Test
import kotlin.test.assertEquals

class MeasurementFormatTest {
    private val metric = MeasurementFormat(system = UnitSystem.Metric)

    @Test
    fun feetAndInchesWithReducedFractions() {
        assertEquals("8' 3 5/8\"", Length.feetAndInches(8, 3, 5, 8).format())
        assertEquals("5/8\"", Length.inches(0, 10, 16).format())
        assertEquals("1 5/8\"", Length.inches(1, 10, 16).format())
    }

    @Test
    fun zeroPartsDrop() {
        assertEquals("8'", Length.inches(96).format())
        assertEquals("8' 1/2\"", Length.feetAndInches(8, 0, 1, 2).format())
        assertEquals("3\"", Length.inches(3).format())
        assertEquals("0\"", Length.Zero.format())
    }

    @Test
    fun roundingCarries() {
        assertEquals("1'", Length.inches(11, 31, 32).format())
        assertEquals("1'", Length.feetAndInches(0, 11, 63, 64).format())
        assertEquals("3 11/16\"", Length.inches(3, 21, 32).format())
    }

    @Test
    fun finerPrecisionKeepsMoreFraction() {
        val format = MeasurementFormat(precision = Precision.Fraction(64))
        assertEquals("3 21/32\"", Length.inches(3, 21, 32).format(format))
        assertEquals("3 1/64\"", Length.inches(3, 1, 64).format(format))
    }

    @Test
    fun decimalInches() {
        val format = MeasurementFormat(imperialStyle = ImperialStyle.DecimalInches)
        assertEquals("99.625\"", Length.feetAndInches(8, 3, 5, 8).format(format))
        assertEquals("96\"", Length.inches(96).format(format))
        assertEquals("0.063\"", Length.inches(0, 1, 16).format(format))
    }

    @Test
    fun metricUnits() {
        val length = Length.millimetres(2445)
        assertEquals("2445 mm", length.format(metric))
        assertEquals("244.5 cm", length.format(metric.copy(metricUnit = MetricUnit.Centimetres)))
        assertEquals("2.445 m", length.format(metric.copy(metricUnit = MetricUnit.Metres)))
        assertEquals("0.007 m", Length.millimetres(7).format(metric.copy(metricUnit = MetricUnit.Metres)))
        assertEquals("25 mm", Length.inches(1).format(metric))
    }

    @Test
    fun negativesKeepTheirSign() {
        assertEquals("-8' 3 5/8\"", (-Length.feetAndInches(8, 3, 5, 8)).format())
        assertEquals("-2445 mm", (-Length.millimetres(2445)).format(metric))
        assertEquals("0\"", Length(-10).format())
    }

    @Test
    fun valuesOnTheGridRoundTrip() {
        val options = ParseOptions(allowNegative = true)
        for (precision in listOf(2, 4, 8, 16, 32, 64).map { Precision.Fraction(it) }) {
            val format = MeasurementFormat(precision = precision)
            val parse = options.copy(precision = precision)
            var ticks = -precision.stepTicks * 800
            while (ticks <= precision.stepTicks * 800) {
                val length = Length(ticks)
                for (style in ImperialStyle.entries) {
                    val text = length.format(format.copy(imperialStyle = style))
                    assertEquals(length, (LengthParser.parse(text, parse) as ParseResult.Valid).length, text)
                }
                ticks += precision.stepTicks
            }
        }
        for (mm in -3000L..3000L) {
            val length = Length.millimetres(mm)
            for (unit in MetricUnit.entries) {
                val text = length.format(metric.copy(metricUnit = unit))
                assertEquals(length, (LengthParser.parse(text, options) as ParseResult.Valid).length, text)
            }
        }
    }
}

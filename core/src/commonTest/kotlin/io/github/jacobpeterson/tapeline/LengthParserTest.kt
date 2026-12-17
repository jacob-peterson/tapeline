package io.github.jacobpeterson.tapeline

import kotlin.test.Test
import kotlin.test.assertEquals

class LengthParserTest {
    private fun ok(text: String, options: ParseOptions = ParseOptions()): Length {
        val result = LengthParser.parse(text, options)
        assertEquals(ParseResult.Valid::class, result::class, "'$text' gave $result")
        return (result as ParseResult.Valid).length
    }

    private fun errorIndex(text: String, options: ParseOptions = ParseOptions()): Int {
        val result = LengthParser.parse(text, options)
        assertEquals(ParseResult.Invalid::class, result::class, "'$text' gave $result")
        return (result as ParseResult.Invalid).index
    }

    private val wall = Length.feetAndInches(8, 3, 5, 8)

    @Test
    fun readsTheSameWallEveryWay() {
        for (text in listOf("8' 3 5/8\"", "8'3-5/8\"", "99.625\"", "99 5/8", "8'-3 5/8\"", "  8 ft 3 5/8 in ")) {
            assertEquals(wall, ok(text), text)
        }
    }

    @Test
    fun readsUnitWordsAndPrimeMarks() {
        assertEquals(Length.feetAndInches(8, 3), ok("8 ft 3 in"))
        assertEquals(Length.feetAndInches(8, 3), ok("8′ 3″"))
        assertEquals(Length.feetAndInches(8, 3), ok("8 FEET 3 Inches"))
    }

    @Test
    fun readsDecimalFeetAndCarriesInches() {
        assertEquals(Length.feetAndInches(8, 6), ok("8.5'"))
        assertEquals(Length.feetAndInches(9, 2), ok("8' 14\""))
    }

    @Test
    fun reducesImproperFractions() {
        assertEquals(Length.inches(1, 5, 8), ok("13/8\""))
    }

    @Test
    fun roundsToTheChosenPrecisionTiesUp() {
        assertEquals(Length.inches(3, 11, 16), ok("3 21/32\""))
        assertEquals(Length.inches(3, 5, 8), ok("3 20/32\""))
        assertEquals(Length.inches(3, 21, 32), ok("3 21/32\"", ParseOptions(precision = Precision.Fraction(32))))
    }

    @Test
    fun readsMetric() {
        val expected = Length.millimetres(2445)
        for (text in listOf("2445 mm", "244.5 cm", "2,445 m", "2.445m", "2445mm")) {
            assertEquals(expected, ok(text), text)
        }
        assertEquals(Length.millimetres(2445), ok("2444.5 mm"))
        assertEquals(Length.millimetres(2440), ok("2442 mm", ParseOptions(metricPrecision = Precision.Millimetres(5))))
    }

    @Test
    fun bareNumbersUseTheBareUnit() {
        assertEquals(Length.millimetres(90), ok("90", ParseOptions(bareUnit = LengthUnit.Millimetres)))
        assertEquals(Length.feetAndInches(8), ok("8", ParseOptions(bareUnit = LengthUnit.Feet)))
    }

    @Test
    fun negativesNeedPermission() {
        assertEquals(0, errorIndex("-3\""))
        assertEquals(-Length.inches(3), ok("-3\"", ParseOptions(allowNegative = true)))
        assertEquals(-Length.inches(0, 1, 2), ok("−1/2", ParseOptions(allowNegative = true)))
    }

    @Test
    fun reportsWhereItGaveUp() {
        assertEquals(2, errorIndex("5/0\""))
        assertEquals(5, errorIndex("8' 2 mm"))
        assertEquals(2, errorIndex("8 3"))
        assertEquals(0, errorIndex("abc"))
        assertEquals(3, errorIndex("8 'x"))
        assertEquals(3, errorIndex("3\" 5"))
        assertEquals(1, errorIndex("8,5'"))
        assertEquals(3, errorIndex("8.5.3"))
        assertEquals(0, errorIndex(""))
        assertEquals(3, errorIndex("8'-"))
        assertEquals(2, errorIndex("8 qq"))
    }

    @Test
    fun hugeNumbersAreInvalidNotWrong() {
        assertEquals(0, errorIndex("9".repeat(20)))
        assertEquals(0, errorIndex("999999999999999 m"))
    }

    @Test
    fun saysWhenItRounded() {
        fun rounded(text: String, options: ParseOptions = ParseOptions()) =
            (LengthParser.parse(text, options) as ParseResult.Valid).wasRounded

        assertEquals(false, rounded("8' 3 5/8\""))
        assertEquals(false, rounded("99.625\""))
        assertEquals(false, rounded("2445 mm"))
        assertEquals(true, rounded("3 21/32\""))
        assertEquals(true, rounded("3 1/256\""))
        assertEquals(true, rounded("2444.5 mm"))
        assertEquals(true, rounded("99.6251\""))
        assertEquals(false, rounded("3 21/32\"", ParseOptions(precision = Precision.Fraction(32))))
    }
}

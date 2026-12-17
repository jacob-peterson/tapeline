package io.github.jacobpeterson.tapeline

/** A unit a length can be written in. */
public enum class LengthUnit(internal val ticks: Long, internal val isMetric: Boolean) {
    Feet(Length.TICKS_PER_INCH * 12, false),
    Inches(Length.TICKS_PER_INCH, false),
    Millimetres(Length.TICKS_PER_MM, true),
    Centimetres(Length.TICKS_PER_MM * 10, true),
    Metres(Length.TICKS_PER_MM * 1000, true),
}

/** The outcome of [LengthParser.parse]. */
public sealed interface ParseResult {
    /**
     * The text was a length. [length] is already rounded to the requested
     * precision, and [wasRounded] says whether that changed it.
     */
    public data class Valid(val length: Length, val wasRounded: Boolean) : ParseResult

    /** The text was not a length. [index] is the index of the first character that can't be read. */
    public data class Invalid(val index: Int) : ParseResult
}

/** How [LengthParser] reads and rounds what it is given. */
public data class ParseOptions(
    /** The grid imperial entries are rounded to. Ties go up. */
    public val precision: Precision.Fraction = Precision.Fraction(16),
    /** The grid metric entries are rounded to. Ties go up. */
    public val metricPrecision: Precision.Millimetres = Precision.Millimetres(1),
    /** Whether a leading minus sign is accepted. */
    public val allowNegative: Boolean = false,
    /** The unit of a number written with no unit, such as `99 5/8`. */
    public val bareUnit: LengthUnit = LengthUnit.Inches,
)

/**
 * Reads the lengths people type on a job site, such as `8' 3 5/8"`, `99.625"`
 * or `2445 mm`.
 */
public object LengthParser {
    /** Reads [text] as a length, or says where it stopped making sense. */
    public fun parse(text: String, options: ParseOptions = ParseOptions()): ParseResult =
        try {
            Reader(text, options).readLength()
        } catch (failure: Failure) {
            ParseResult.Invalid(failure.index)
        }
}

private class Failure(val index: Int) : Exception()

/** A non-negative number written as [num]/[den], which came from text starting at [start]. */
private class Quantity(val num: Long, val den: Long, val start: Int, val commaAt: Int) {
    val isWhole: Boolean get() = den == 1L
}

private class Reader(private val text: String, private val options: ParseOptions) {
    private var pos = 0

    fun readLength(): ParseResult.Valid {
        skipSpaces()
        var negative = false
        if (pos < text.length && text[pos] in MINUS_SIGNS) {
            if (!options.allowNegative) fail(pos)
            negative = true
            pos++
            skipSpaces()
        }
        if (pos >= text.length) fail(text.length)

        val first = readMixedNumber()
        skipSpaces()
        val firstUnit = readUnit()

        val ticksNum: Long
        val ticksDen: Long
        val unit: LengthUnit
        if (firstUnit == LengthUnit.Feet) {
            skipSpaces()
            if (pos < text.length && text[pos] in HYPHENS) {
                pos++
                skipSpaces()
                if (pos >= text.length) fail(text.length)
            }
            if (pos >= text.length) {
                ticksNum = times(first.num, LengthUnit.Feet.ticks, first.start)
                ticksDen = first.den
            } else {
                val inches = readMixedNumber()
                skipSpaces()
                val inchesUnitAt = pos
                val inchesUnit = readUnit()
                if (inchesUnit != null && inchesUnit != LengthUnit.Inches) fail(inchesUnitAt)
                if (!first.isWhole) fail(inches.start)
                checkNoComma(inches)
                ticksNum = plus(
                    times(times(first.num, LengthUnit.Feet.ticks, first.start), inches.den, first.start),
                    times(inches.num, LengthUnit.Inches.ticks, inches.start),
                    first.start,
                )
                ticksDen = inches.den
            }
            unit = LengthUnit.Inches
        } else {
            unit = firstUnit ?: options.bareUnit
            if (!unit.isMetric) checkNoComma(first)
            ticksNum = times(first.num, unit.ticks, first.start)
            ticksDen = first.den
        }
        if (firstUnit == LengthUnit.Feet) checkNoComma(first)

        skipSpaces()
        if (pos < text.length) fail(pos)

        val step = if (unit.isMetric) options.metricPrecision.stepTicks else options.precision.stepTicks
        val ticks = roundToStep(ticksNum, ticksDen, step, first.start)
        val exact = ticksNum % ticksDen == 0L && (ticksNum / ticksDen) % step == 0L
        return ParseResult.Valid(Length(if (negative) -ticks else ticks), wasRounded = !exact)
    }

    /** A number with an optional fraction after it: `3`, `3.5`, `5/8`, `3 5/8` or `3-5/8`. */
    private fun readMixedNumber(): Quantity {
        val whole = readNumber()
        if (pos < text.length && text[pos] == '/') {
            if (!whole.isWhole) fail(pos)
            return readFractionBar(whole.num, 0L, whole.start)
        }
        val afterWhole = pos
        skipSpaces()
        if (pos < text.length && text[pos] in HYPHENS) {
            pos++
            skipSpaces()
        }
        if (pos < text.length && text[pos].isAsciiDigit()) {
            val numeratorStart = pos
            val numerator = readDigits()
            if (pos >= text.length || text[pos] != '/' || !whole.isWhole) fail(numeratorStart)
            return readFractionBar(numerator.first, whole.num, whole.start)
        }
        pos = afterWhole
        return whole
    }

    /** Reads `/denominator` after a numerator and gives `whole + numerator/denominator`. */
    private fun readFractionBar(numerator: Long, whole: Long, start: Int): Quantity {
        pos++
        if (pos >= text.length || !text[pos].isAsciiDigit()) fail(pos)
        val denominatorStart = pos
        val denominator = readDigits().first
        if (denominator == 0L) fail(denominatorStart)
        return Quantity(plus(times(whole, denominator, start), numerator, start), denominator, start, -1)
    }

    /** A plain or decimal number. A comma counts as the decimal point. */
    private fun readNumber(): Quantity {
        val start = pos
        if (pos >= text.length) fail(pos)
        var digits = 0
        var num = 0L
        var den = 1L
        var commaAt = -1
        var seenPoint = false
        while (pos < text.length) {
            val c = text[pos]
            if (c.isAsciiDigit()) {
                if (++digits > MAX_DIGITS) fail(start)
                num = num * 10 + (c - '0')
                if (seenPoint) den *= 10
            } else if ((c == '.' || c == ',') && !seenPoint) {
                seenPoint = true
                if (c == ',') commaAt = pos
            } else {
                break
            }
            pos++
        }
        if (digits == 0) fail(if (pos == start) pos else start)
        return Quantity(num, den, start, commaAt)
    }

    private fun readDigits(): Pair<Long, Int> {
        val start = pos
        var value = 0L
        while (pos < text.length && text[pos].isAsciiDigit()) {
            if (pos - start >= MAX_DIGITS) fail(start)
            value = value * 10 + (text[pos] - '0')
            pos++
        }
        return value to start
    }

    /** A unit mark or word at the current position, or null if there is none. */
    private fun readUnit(): LengthUnit? {
        if (pos >= text.length) return null
        val c = text[pos]
        when (c) {
            '\'', '′', '’' -> return LengthUnit.Feet.also { pos++ }
            '"', '″', '”' -> return LengthUnit.Inches.also { pos++ }
        }
        if (!c.isAsciiLetter()) return null
        val start = pos
        while (pos < text.length && text[pos].isAsciiLetter()) pos++
        return UNIT_WORDS[text.substring(start, pos).lowercase()] ?: fail(start)
    }

    private fun checkNoComma(q: Quantity) {
        if (q.commaAt >= 0) fail(q.commaAt)
    }

    private fun skipSpaces() {
        while (pos < text.length && text[pos].isWhitespace()) pos++
    }

    private fun fail(index: Int): Nothing = throw Failure(index)

    private fun times(a: Long, b: Long, at: Int): Long {
        if (a != 0L && b > Long.MAX_VALUE / a) fail(at)
        return a * b
    }

    private fun plus(a: Long, b: Long, at: Int): Long {
        if (a > Long.MAX_VALUE - b) fail(at)
        return a + b
    }

    /** `num`/`den` ticks rounded to a multiple of [step], with a tie going up. */
    private fun roundToStep(num: Long, den: Long, step: Long, at: Int): Long {
        val wholeTicks = num / den
        val fractionNum = num % den
        val steps = wholeTicks / step
        val remainder = wholeTicks % step
        val twiceRemainder = times(plus(times(remainder, den, at), fractionNum, at), 2, at)
        val up = twiceRemainder >= times(step, den, at)
        return times(if (up) steps + 1 else steps, step, at)
    }

    private companion object {
        const val MAX_DIGITS = 15
        const val MINUS_SIGNS = "-−"
        const val HYPHENS = "-‐‒–"

        val UNIT_WORDS = mapOf(
            "ft" to LengthUnit.Feet,
            "foot" to LengthUnit.Feet,
            "feet" to LengthUnit.Feet,
            "in" to LengthUnit.Inches,
            "inch" to LengthUnit.Inches,
            "inches" to LengthUnit.Inches,
            "mm" to LengthUnit.Millimetres,
            "millimetre" to LengthUnit.Millimetres,
            "millimetres" to LengthUnit.Millimetres,
            "millimeter" to LengthUnit.Millimetres,
            "millimeters" to LengthUnit.Millimetres,
            "cm" to LengthUnit.Centimetres,
            "centimetre" to LengthUnit.Centimetres,
            "centimetres" to LengthUnit.Centimetres,
            "centimeter" to LengthUnit.Centimetres,
            "centimeters" to LengthUnit.Centimetres,
            "m" to LengthUnit.Metres,
            "metre" to LengthUnit.Metres,
            "metres" to LengthUnit.Metres,
            "meter" to LengthUnit.Metres,
            "meters" to LengthUnit.Metres,
        )
    }
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'

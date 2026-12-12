package io.github.jacobpeterson.tapeline

import kotlin.jvm.JvmInline

/**
 * An exact length, stored as a whole number of [ticks].
 *
 * One inch is 8,128 ticks, so 1/64 inch is exactly 127 ticks and 1 mm is
 * exactly 320 ticks. Imperial and metric values add, subtract and divide with
 * no floating-point drift. Floating point only belongs at the screen edge.
 */
@JvmInline
public value class Length(public val ticks: Long) : Comparable<Length> {
    /** The sum of this length and [other]. */
    public operator fun plus(other: Length): Length = Length(ticks + other.ticks)

    /** This length less [other]. The result is negative if [other] is longer. */
    public operator fun minus(other: Length): Length = Length(ticks - other.ticks)

    /** This length repeated [n] times. */
    public operator fun times(n: Int): Length = Length(ticks * n)

    /** This length split into [n] equal parts, with any remainder ticks dropped toward zero. */
    public operator fun div(n: Int): Length = Length(ticks / n)

    /** This length with its sign flipped. */
    public operator fun unaryMinus(): Length = Length(-ticks)

    override fun compareTo(other: Length): Int = ticks.compareTo(other.ticks)

    /**
     * This length moved to a multiple of [precision]. Rounding is symmetric
     * about zero, so a negative length rounds to the mirror image of the
     * positive one.
     */
    public fun roundTo(precision: Precision, rounding: Rounding = Rounding.Nearest): Length {
        val step = precision.stepTicks
        val magnitude = if (ticks < 0) -ticks else ticks
        val remainder = magnitude % step
        val down = magnitude - remainder
        val rounded = when {
            remainder == 0L -> magnitude
            rounding == Rounding.Down -> down
            rounding == Rounding.Up -> down + step
            remainder * 2 >= step -> down + step
            else -> down
        }
        return Length(if (ticks < 0) -rounded else rounded)
    }

    override fun toString(): String = "Length($ticks ticks)"

    public companion object {
        /** Ticks in one inch. One 1/64 inch is 127 ticks. */
        public const val TICKS_PER_INCH: Long = 8_128L

        /** Ticks in one millimetre, which is exact because 25.4 mm is one inch. */
        public const val TICKS_PER_MM: Long = 320L

        /** Ticks in one foot. */
        private const val TICKS_PER_FOOT: Long = TICKS_PER_INCH * 12

        /** No length at all. */
        public val Zero: Length = Length(0)

        /**
         * [whole] inches plus the fraction [numerator]/[denominator] of an inch.
         *
         * The fraction has to land on a tick, so [denominator] must divide
         * 8,128, which is 64 times 127. Anything finer than 1/64 inch that is
         * not a multiple of 1/127 inch is refused rather than rounded.
         */
        public fun inches(whole: Long, numerator: Long = 0, denominator: Long = 1): Length {
            require(denominator > 0) { "denominator must be positive, was $denominator" }
            require(numerator >= 0) { "numerator must not be negative, was $numerator" }
            val scaled = numerator * TICKS_PER_INCH
            require(scaled % denominator == 0L) {
                "$numerator/$denominator inch is not a whole number of ticks"
            }
            return Length(whole * TICKS_PER_INCH + scaled / denominator)
        }

        /** [feet] feet plus [inches] inches and the fraction [numerator]/[denominator] of an inch. */
        public fun feetAndInches(
            feet: Long,
            inches: Long = 0,
            numerator: Long = 0,
            denominator: Long = 1,
        ): Length = Length(feet * TICKS_PER_FOOT) + inches(inches, numerator, denominator)

        /** [mm] whole millimetres. */
        public fun millimetres(mm: Long): Length = Length(mm * TICKS_PER_MM)
    }
}

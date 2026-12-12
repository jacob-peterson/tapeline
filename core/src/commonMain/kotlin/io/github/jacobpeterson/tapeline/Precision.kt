package io.github.jacobpeterson.tapeline

/** The grid a [Length] is rounded to. */
public sealed interface Precision {
    /** The size of one step on the grid, in ticks. */
    public val stepTicks: Long

    /** Steps of 1/[denominator] inch. [denominator] is 2, 4, 8, 16, 32 or 64. */
    public data class Fraction(val denominator: Int) : Precision {
        init {
            require(denominator in VALID_DENOMINATORS) {
                "denominator must be one of $VALID_DENOMINATORS, was $denominator"
            }
        }

        override val stepTicks: Long get() = Length.TICKS_PER_INCH / denominator
    }

    /** Steps of [step] whole millimetres. */
    public data class Millimetres(val step: Int) : Precision {
        init {
            require(step >= 1) { "step must be at least 1 mm, was $step" }
        }

        override val stepTicks: Long get() = Length.TICKS_PER_MM * step
    }

    public companion object {
        private val VALID_DENOMINATORS = listOf(2, 4, 8, 16, 32, 64)

        /** Steps of 1/16 inch. */
        public val Sixteenth: Precision = Fraction(16)

        /** Steps of 1 mm. */
        public val Millimetre: Precision = Millimetres(1)
    }
}

/** Which way a [Length] moves when it is not already on the [Precision] grid. */
public enum class Rounding {
    /** To the closest step; a tie goes up. */
    Nearest,

    /** Toward zero. */
    Down,

    /** Away from zero. */
    Up,
}

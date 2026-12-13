package io.github.jacobpeterson.tapeline

/** The unit system [Length.format] writes in. */
public enum class UnitSystem { Imperial, Metric }

/** How an imperial length is written. */
public enum class ImperialStyle {
    /** Feet, then inches and a reduced fraction: `8' 3 5/8"`. */
    FeetAndInches,

    /** Inches only, with up to three decimal places and no trailing zeros: `99.625"`. */
    DecimalInches,
}

/** The unit a metric length is written in. */
public enum class MetricUnit {
    /** Whole millimetres: `2445 mm`. */
    Millimetres,

    /** Centimetres with one decimal: `244.5 cm`. */
    Centimetres,

    /** Metres with three decimals: `2.445 m`. */
    Metres,
}

/** How [Length.format] writes a length. */
public data class MeasurementFormat(
    public val system: UnitSystem = UnitSystem.Imperial,
    /** The grid imperial lengths are rounded to. */
    public val precision: Precision.Fraction = Precision.Fraction(16),
    /** The grid metric lengths are rounded to. */
    public val metricPrecision: Precision.Millimetres = Precision.Millimetres(1),
    public val imperialStyle: ImperialStyle = ImperialStyle.FeetAndInches,
    public val metricUnit: MetricUnit = MetricUnit.Millimetres,
)

/**
 * This length as text, rounded to the precision in [format]. Every digit comes
 * from integer math, so the text is the same on every platform.
 */
public fun Length.format(format: MeasurementFormat = MeasurementFormat()): String {
    val precision: Precision = if (format.system == UnitSystem.Metric) format.metricPrecision else format.precision
    val rounded = roundTo(precision)
    val magnitude = if (rounded.ticks < 0) -rounded.ticks else rounded.ticks
    val sign = if (rounded.ticks < 0) "-" else ""
    val body = when (format.system) {
        UnitSystem.Metric -> formatMetric(magnitude / Length.TICKS_PER_MM, format.metricUnit)
        UnitSystem.Imperial -> when (format.imperialStyle) {
            ImperialStyle.FeetAndInches -> formatFeetAndInches(magnitude, format.precision)
            ImperialStyle.DecimalInches -> formatDecimalInches(magnitude)
        }
    }
    return sign + body
}

private fun formatMetric(mm: Long, unit: MetricUnit): String = when (unit) {
    MetricUnit.Millimetres -> "$mm mm"
    MetricUnit.Centimetres -> "${mm / 10}.${mm % 10} cm"
    MetricUnit.Metres -> "${mm / 1000}.${(mm % 1000).toString().padStart(3, '0')} m"
}

private fun formatFeetAndInches(ticks: Long, precision: Precision.Fraction): String {
    val steps = ticks / precision.stepTicks
    val wholeInches = steps / precision.denominator
    val feet = wholeInches / 12
    val inches = wholeInches % 12
    var numerator = (steps % precision.denominator)
    var denominator = precision.denominator.toLong()
    val divisor = gcd(numerator, denominator)
    numerator /= divisor
    denominator /= divisor

    val parts = mutableListOf<String>()
    if (feet > 0) parts += "$feet'"
    if (inches > 0 || numerator > 0) {
        val inchText = when {
            numerator == 0L -> "$inches"
            inches == 0L -> "$numerator/$denominator"
            else -> "$inches $numerator/$denominator"
        }
        parts += "$inchText\""
    }
    return if (parts.isEmpty()) "0\"" else parts.joinToString(" ")
}

private fun formatDecimalInches(ticks: Long): String {
    var whole = ticks / Length.TICKS_PER_INCH
    val remainder = ticks % Length.TICKS_PER_INCH
    var thousandths = (remainder * 1000 + Length.TICKS_PER_INCH / 2) / Length.TICKS_PER_INCH
    if (thousandths == 1000L) {
        whole++
        thousandths = 0
    }
    if (thousandths == 0L) return "$whole\""
    val fraction = thousandths.toString().padStart(3, '0').trimEnd('0')
    return "$whole.$fraction\""
}

private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

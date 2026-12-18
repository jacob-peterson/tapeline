package io.github.jacobpeterson.tapeline

public fun Length.spoken(format: MeasurementFormat = MeasurementFormat()): String {
    val precision: Precision = if (format.system == UnitSystem.Metric) format.metricPrecision else format.precision
    val rounded = roundTo(precision)
    val magnitude = if (rounded.ticks < 0) -rounded.ticks else rounded.ticks
    val sign = if (rounded.ticks < 0) "minus " else ""
    val body = when (format.system) {
        UnitSystem.Metric -> speakMetric(magnitude / Length.TICKS_PER_MM, format.metricUnit)
        UnitSystem.Imperial -> when (format.imperialStyle) {
            ImperialStyle.FeetAndInches -> speakFeetAndInches(magnitude, format.precision)
            ImperialStyle.DecimalInches -> speakDecimalInches(magnitude)
        }
    }
    return sign + body
}

private fun speakMetric(mm: Long, unit: MetricUnit): String = when (unit) {
    MetricUnit.Millimetres -> counted(mm, "millimetre", "millimetres")
    MetricUnit.Centimetres -> decimal(mm, 10, "centimetre", "centimetres")
    MetricUnit.Metres -> decimal(mm, 1000, "metre", "metres")
}

private fun decimal(mm: Long, perUnit: Long, one: String, many: String): String {
    val fraction = (mm % perUnit).toString().padStart(perUnit.toString().length - 1, '0').trimEnd('0')
    val whole = mm / perUnit
    return if (fraction.isEmpty()) counted(whole, one, many) else "$whole.$fraction $many"
}

private fun speakFeetAndInches(ticks: Long, precision: Precision.Fraction): String {
    val steps = ticks / precision.stepTicks
    val wholeInches = steps / precision.denominator
    val feet = wholeInches / 12
    val inches = wholeInches % 12
    var numerator = steps % precision.denominator
    var denominator = precision.denominator.toLong()
    while (numerator > 0 && numerator % 2 == 0L) {
        numerator /= 2
        denominator /= 2
    }

    val feetPart = if (feet > 0) counted(feet, "foot", "feet") else null
    val inchPart = when {
        numerator > 0 && inches > 0 -> "$inches and ${fraction(numerator, denominator)} inches"
        numerator > 0 -> "${fraction(numerator, denominator)} of an inch"
        inches > 0 -> counted(inches, "inch", "inches")
        else -> null
    }
    return listOfNotNull(feetPart, inchPart).joinToString(" ").ifEmpty { "0 inches" }
}

private fun speakDecimalInches(ticks: Long): String {
    var whole = ticks / Length.TICKS_PER_INCH
    var thousandths = (ticks % Length.TICKS_PER_INCH * 1000 + Length.TICKS_PER_INCH / 2) / Length.TICKS_PER_INCH
    if (thousandths == 1000L) {
        whole++
        thousandths = 0
    }
    if (thousandths == 0L) return counted(whole, "inch", "inches")
    return "$whole.${thousandths.toString().padStart(3, '0').trimEnd('0')} inches"
}

private fun fraction(numerator: Long, denominator: Long): String {
    val (one, many) = DENOMINATOR_WORDS.getValue(denominator)
    return counted(numerator, one, many)
}

private fun counted(count: Long, one: String, many: String): String = "$count ${if (count == 1L) one else many}"

private val DENOMINATOR_WORDS = mapOf(
    2L to ("half" to "halves"),
    4L to ("quarter" to "quarters"),
    8L to ("eighth" to "eighths"),
    16L to ("sixteenth" to "sixteenths"),
    32L to ("thirty-second" to "thirty-seconds"),
    64L to ("sixty-fourth" to "sixty-fourths"),
)

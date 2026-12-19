package io.github.jacobpeterson.tapeline.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.tapeline.UnitSystem
import io.github.jacobpeterson.tapeline.spoken
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

@Composable
public fun RulerPicker(
    value: Length,
    onValueChange: (Length) -> Unit,
    range: ClosedRange<Length>,
    modifier: Modifier = Modifier,
    format: MeasurementFormat = MeasurementFormat(),
) {
    val scale = RulerScale.of(format)
    val pixelsPerTick = with(LocalDensity.current) { scale.unitWidth.toPx() } / scale.unitTicks
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var position by remember { mutableFloatStateOf(value.ticks.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var reported by remember { mutableStateOf(value) }
    var settling by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val lowest = range.start.ticks.toFloat()
    val highest = range.endInclusive.ticks.toFloat()

    LaunchedEffect(value) {
        if (!dragging && settling?.isActive != true) position = value.ticks.toFloat()
        reported = value
    }

    val haptics = LocalHapticFeedback.current
    fun moveTo(ticks: Float) {
        val crossed = floor(ticks / scale.unitTicks) != floor(position / scale.unitTicks)
        position = ticks
        if (crossed) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    fun report(length: Length) {
        if (length != reported) {
            reported = length
            currentOnValueChange(length)
        }
    }

    val dragState = rememberDraggableState { delta ->
        moveTo((position - delta / pixelsPerTick).coerceIn(lowest, highest))
        report(scale.nearestStep(position, range))
    }

    suspend fun settle(velocity: Float) {
        val tape = Animatable(position)
        tape.updateBounds(lowest, highest)
        tape.animateDecay(-velocity / pixelsPerTick, exponentialDecay(FlingFriction)) {
            moveTo(this.value)
            report(scale.nearestStep(position, range))
        }
        val step = scale.nearestStep(position, range)
        tape.animateTo(step.ticks.toFloat()) { moveTo(this.value) }
        report(step)
    }

    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(RulerHeight)
            .semantics {
                stateDescription = value.spoken(format)
                progressBarRangeInfo = ProgressBarRangeInfo(value.ticks.toFloat(), lowest..highest, scale.stepsBetween(range))
                setProgress { target ->
                    val step = scale.nearestStep(target, range)
                    settling?.cancel()
                    position = step.ticks.toFloat()
                    report(step)
                    true
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                startDragImmediately = settling?.isActive == true,
                onDragStarted = {
                    settling?.cancel()
                    dragging = true
                },
                onDragStopped = { velocity ->
                    dragging = false
                    settling = scope.launch { settle(velocity) }
                },
            ),
    ) {
        drawRect(colors.surfaceContainerHighest)
        drawTicks(scale, position, pixelsPerTick, range, colors.onSurface, textMeasurer, labelStyle)
        drawLine(colors.primary, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), IndicatorWidth.toPx())
    }
}

internal class RulerScale(
    val unitTicks: Long,
    val unitWidth: Dp,
    val stepTicks: Long,
    private val divisions: List<Long>,
    private val label: (Long) -> String,
) {
    fun nearestStep(position: Float, range: ClosedRange<Length>): Length {
        val start = range.start.ticks
        val end = range.endInclusive.ticks
        val step = Length(((position / stepTicks).roundToLong()) * stepTicks)
        return when {
            step.ticks > end -> Length(floor(end.toDouble() / stepTicks).toLong() * stepTicks).coerceAtLeast(range.start)
            step.ticks < start -> Length(ceil(start.toDouble() / stepTicks).toLong() * stepTicks).coerceAtMost(range.endInclusive)
            else -> step
        }
    }

    fun stepsBetween(range: ClosedRange<Length>): Int =
        ((range.endInclusive.ticks - range.start.ticks) / stepTicks - 1).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

    fun visibleDivisions(pixelsPerTick: Float, minSpacing: Float): List<Long> =
        divisions.filter { it * pixelsPerTick >= minSpacing && it % stepTicks == 0L || it == unitTicks }

    fun labelFor(unitIndex: Long): String = label(unitIndex)

    companion object {
        fun of(format: MeasurementFormat): RulerScale = when (format.system) {
            UnitSystem.Imperial -> imperial(format.precision)
            UnitSystem.Metric -> metric(format.metricPrecision)
        }

        private fun imperial(precision: Precision.Fraction) = RulerScale(
            unitTicks = Length.TICKS_PER_INCH,
            unitWidth = InchWidth,
            stepTicks = precision.stepTicks,
            divisions = generateSequence(1) { it * 2 }
                .takeWhile { it <= precision.denominator }
                .map { Length.TICKS_PER_INCH / it }
                .toList(),
            label = { inches -> if (inches != 0L && inches % 12 == 0L) "${inches / 12}'" else "$inches" },
        )

        private fun metric(precision: Precision.Millimetres) = RulerScale(
            unitTicks = 10 * Length.TICKS_PER_MM,
            unitWidth = CentimetreWidth,
            stepTicks = precision.stepTicks,
            divisions = listOf(10L, 5L, 1L).map { it * Length.TICKS_PER_MM },
            label = { centimetres -> "$centimetres" },
        )
    }
}

private fun DrawScope.drawTicks(
    scale: RulerScale,
    position: Float,
    pixelsPerTick: Float,
    range: ClosedRange<Length>,
    color: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val divisions = scale.visibleDivisions(pixelsPerTick, MinTickSpacing.toPx())
    val finest = divisions.min()
    val halfSpan = size.width / 2 / pixelsPerTick
    val first = ceil(maxOf(position - halfSpan, range.start.ticks.toFloat()) / finest).toLong()
    val last = floor(minOf(position + halfSpan, range.endInclusive.ticks.toFloat()) / finest).toLong()
    val stroke = TickWidth.toPx()
    for (index in first..last) {
        val ticks = index * finest
        val level = divisions.indexOfFirst { ticks % it == 0L }
        val x = size.width / 2 + (ticks - position) * pixelsPerTick
        val height = size.height * TickHeights.getOrElse(level) { TickHeights.last() }
        drawLine(color, Offset(x, 0f), Offset(x, height), stroke)
        if (level == 0) {
            val layout = textMeasurer.measure(scale.labelFor(ticks / scale.unitTicks), labelStyle)
            drawText(layout, topLeft = Offset(x - layout.size.width / 2f, height + LabelGap.toPx()))
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun RulerPickerPreview() {
    var value by remember { mutableStateOf(Length.inches(32, 3, 8)) }
    MaterialTheme {
        Surface { RulerPicker(value, { value = it }, Length.Zero..Length.feetAndInches(8)) }
    }
}

@Preview(widthDp = 360)
@Composable
private fun MetricRulerPickerPreview() {
    var value by remember { mutableStateOf(Length.millimetres(812)) }
    MaterialTheme {
        Surface {
            RulerPicker(value, { value = it }, Length.Zero..Length.millimetres(2440), format = MeasurementFormat(system = UnitSystem.Metric))
        }
    }
}

private const val FlingFriction = 4f
private val RulerHeight = 72.dp
private val InchWidth = 96.dp
private val CentimetreWidth = 48.dp
private val MinTickSpacing = 4.dp
private val TickWidth = 1.dp
private val IndicatorWidth = 2.dp
private val LabelGap = 2.dp
private val TickHeights = listOf(0.5f, 0.36f, 0.28f, 0.22f, 0.17f, 0.13f, 0.1f)

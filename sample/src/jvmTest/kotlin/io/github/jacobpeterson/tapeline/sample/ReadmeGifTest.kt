package io.github.jacobpeterson.tapeline.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.compose.FractionKeypad
import io.github.jacobpeterson.tapeline.compose.MeasurementField
import io.github.jacobpeterson.tapeline.compose.MeasurementFieldState
import io.github.jacobpeterson.tapeline.spoken
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class ReadmeGifTest {
    private val frames = File("build/readme-gif").apply {
        deleteRecursively()
        mkdirs()
    }
    private var frameCount = 0

    @Test
    fun typeOnTheKeypadThenDragTheRuler() = runDesktopComposeUiTest(width = 2 * WIDTH, height = 2 * HEIGHT) {
        val state = MeasurementFieldState()
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f)) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    Surface(Modifier.testTag(SCREEN)) {
                        Column(
                            Modifier.width(WIDTH.dp).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MeasurementField(state, Modifier.fillMaxWidth().testTag(FIELD), label = { Text("Length") })
                            FractionKeypad(state)
                            Ruler(state)
                            Text(state.value?.spoken(state.format) ?: " ")
                        }
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithTag(FIELD).requestFocus()
        hold(FRAMES_PER_SECOND)

        for (label in listOf("8", "'", "3", "5/8")) {
            onNode(key(label)).performClick()
            hold(FRAMES_PER_SECOND / 2)
        }
        assertEquals(Length.feetAndInches(8, 3, 5, 8), state.value)
        hold(FRAMES_PER_SECOND)

        val ruler = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        ruler.performTouchInput { down(center) }
        repeat(DRAG_FRAMES) {
            ruler.performTouchInput { moveBy(Offset(-DRAG_STEP, 0f), delayMillis = FRAME_MILLIS) }
            frame()
        }
        ruler.performTouchInput { up() }
        hold(2 * FRAMES_PER_SECOND)
        assertNotEquals(Length.feetAndInches(8, 3, 5, 8), state.value)
        hold(FRAMES_PER_SECOND)
    }

    private fun key(label: String): SemanticsMatcher =
        (hasText(label) or hasContentDescription(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun ComposeUiTest.hold(count: Int) = repeat(count) {
        mainClock.advanceTimeBy(FRAME_MILLIS)
        frame()
    }

    private fun ComposeUiTest.frame() {
        val image = onNodeWithTag(SCREEN).captureToImage().toAwtImage()
        ImageIO.write(image, "png", File(frames, "frame-%03d.png".format(frameCount++)))
    }

    private companion object {
        const val SCREEN = "screen"
        const val FIELD = "field"
        const val WIDTH = 360
        const val HEIGHT = 720
        const val FRAMES_PER_SECOND = 25
        const val FRAME_MILLIS = 1000L / FRAMES_PER_SECOND
        const val DRAG_FRAMES = 12
        const val DRAG_STEP = 24f
    }
}

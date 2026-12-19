package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.Precision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FractionKeypadTest {
    private val wall = Length.feetAndInches(8, 3, 5, 8)

    private fun ComposeUiTest.showKeypad(
        state: MeasurementFieldState,
        commits: MutableList<Length?> = mutableListOf(),
        dones: MutableList<Unit> = mutableListOf(),
    ) {
        setContent {
            Column {
                MeasurementField(state, Modifier.testTag(FIELD), onCommit = { commits += it })
                FractionKeypad(state, onDone = { dones += Unit })
            }
        }
    }

    private fun key(label: String): SemanticsMatcher =
        (hasText(label) or hasContentDescription(label)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun toggle(label: String): SemanticsMatcher =
        hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

    private fun ComposeUiTest.tap(vararg labels: String) {
        for (label in labels) onNode(key(label)).performClick()
    }

    private val MeasurementFieldState.shown: String get() = text.text.toString()

    @Test
    fun eightFeetThreeAndFiveEighthsTakesFiveTaps() = runComposeUiTest {
        val state = MeasurementFieldState()
        val commits = mutableListOf<Length?>()
        val dones = mutableListOf<Unit>()
        showKeypad(state, commits, dones)
        onNodeWithTag(FIELD).requestFocus()
        tap("8", "'", "3", "5/8")
        assertEquals("8' 3 5/8", state.shown)
        onNodeWithTag(FIELD).assertIsFocused()
        tap("Done")
        onNodeWithTag(FIELD).assertTextEquals("8' 3 5/8\"", includeEditableText = true)
        onNodeWithTag(FIELD).assertIsNotFocused()
        assertEquals(wall, state.value)
        assertEquals(listOf<Length?>(wall), commits)
        assertEquals(1, dones.size)
    }

    @Test
    fun doneCommitsEvenWhenTheFieldWasNeverFocused() = runComposeUiTest {
        val state = MeasurementFieldState()
        val commits = mutableListOf<Length?>()
        showKeypad(state, commits)
        tap("9", "6", "Done")
        assertEquals("8'", state.shown)
        assertEquals(listOf<Length?>(Length.feetAndInches(8)), commits)
    }

    @Test
    fun doneWithInvalidTextCommitsNothing() = runComposeUiTest {
        val state = MeasurementFieldState()
        val commits = mutableListOf<Length?>()
        showKeypad(state, commits)
        tap("8", "'", "3", "Space", "5", "Done")
        assertEquals(emptyList<Length?>(), commits)
    }

    @Test
    fun inchSpaceAndZeroKeysTypeTheirCharacters() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        tap("1", "0", "\"", "Space", "4", "6", "7", "9", "2")
        assertEquals("10\" 46792", state.shown)
    }

    @Test
    fun backspaceDeletesTheLastCharacter() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        tap("8", "'", "backspace")
        assertEquals("8'", state.shown)
        tap("backspace", "backspace", "backspace")
        assertEquals("", state.shown)
    }

    @Test
    fun aFractionAfterASpaceOrFootMarkAddsNoSpace() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        tap("3", "Space", "1/2")
        assertEquals("3 1/2", state.shown)
        state.setValue(null)
        tap("2", "'", "3/4")
        assertEquals("2' 3/4", state.shown)
    }

    @Test
    fun sixteenthsWaitBehindTheMoreKey() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        onNode(key("15/16")).assertDoesNotExist()
        tap("4", "more fractions", "15/16")
        assertEquals("4 15/16", state.shown)
        onNode(key("15/16")).assertDoesNotExist()
    }

    @Test
    fun aCoarserPrecisionShowsFewerFractions() = runComposeUiTest {
        val state = MeasurementFieldState(format = MeasurementFormat(precision = Precision.Fraction(4)))
        showKeypad(state)
        onNode(key("3/4")).assertExists()
        onNode(key("1/8")).assertDoesNotExist()
        onNode(key("1/16")).assertDoesNotExist()
        onNode(key("more fractions")).assertDoesNotExist()
    }

    @Test
    fun theUnitToggleReformatsTheFieldAndSwapsTheFractionRow() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        tap("8", "'", "3", "5/8")
        onNode(toggle("mm")).performClick()
        assertEquals("2530 mm", state.shown)
        onNode(toggle("mm")).assertIsSelected()
        onNode(key("5/8")).assertDoesNotExist()
        onNode(key("cm")).assertExists()
        onNode(toggle("ft-in")).performClick()
        assertEquals("8' 3 5/8\"", state.shown)
        onNode(key("5/8")).assertExists()
    }

    @Test
    fun aUnitSwitchOutsideTheKeypadSwitchesTheField() = runComposeUiTest {
        val state = MeasurementFieldState(wall)
        setContent {
            Column {
                UnitSwitch(state)
                FractionKeypad(state, unitSwitch = false)
            }
        }
        onAllNodes(toggle("mm")).assertCountEquals(1)
        onNode(toggle("mm")).performClick()
        assertEquals("2530 mm", state.shown)
        onNode(key("cm")).assertExists()
    }

    @Test
    fun metricKeysTypeUnitsAndADecimalPoint() = runComposeUiTest {
        val state = MeasurementFieldState()
        showKeypad(state)
        onNode(toggle("mm")).performClick()
        tap("2", "4", "4", "5", "mm")
        assertEquals("2445 mm", state.shown)
        assertEquals(Length.millimetres(2445), state.value)
        state.setValue(null)
        tap("2", "4", "4", "point", "5", "cm")
        assertEquals("244.5 cm", state.shown)
        assertEquals(Length.millimetres(2445), state.value)
    }

    @Test
    fun everyKeyHasASpokenLabel() = runComposeUiTest {
        showKeypad(MeasurementFieldState())
        onNode(key("5/8")).assertContentDescriptionEquals("5 eighths of an inch")
        onNode(key("'")).assertContentDescriptionEquals("feet")
        onNode(key("\"")).assertContentDescriptionEquals("inches")
        onNode(key("backspace")).assertExists()
        onNode(key("more fractions")).assertExists()
        onNode(toggle("ft-in")).assertContentDescriptionEquals("feet and inches")
        val buttons = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .fetchSemanticsNodes()
        assertTrue(buttons.size >= 20)
        for (button in buttons) assertTrue(button.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().isNotEmpty())
    }

    @Test
    fun fractionKeysSayTheirFraction() {
        assertEquals("1 half of an inch", FractionKey(1, 2).spoken)
        assertEquals("15 sixteenths of an inch", FractionKey(15, 16).spoken)
        assertEquals("1 sixty-fourth of an inch", FractionKey(1, 64).spoken)
    }

    @Test
    fun eighthsComeFirstAndFinerFractionsScroll() {
        val sixteenths = fractionKeys(16)
        assertEquals(listOf("1/8", "1/4", "3/8", "1/2", "5/8", "3/4", "7/8"), sixteenths.front.map { it.label })
        assertEquals((1..15 step 2).map { "$it/16" }, sixteenths.more.map { it.label })

        val halves = fractionKeys(2)
        assertEquals(listOf("1/2"), halves.front.map { it.label })
        assertEquals(emptyList(), halves.more)

        val sixtyFourths = fractionKeys(64)
        assertEquals(7, sixtyFourths.front.size)
        assertEquals(listOf("1/64", "1/32", "3/64", "1/16"), sixtyFourths.more.take(4).map { it.label })
        assertEquals(56, sixtyFourths.more.size)
    }

    private companion object {
        const val FIELD = "field"
    }
}

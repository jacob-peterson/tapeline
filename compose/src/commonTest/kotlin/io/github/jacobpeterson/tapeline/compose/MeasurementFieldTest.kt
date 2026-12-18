package io.github.jacobpeterson.tapeline.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class MeasurementFieldTest {
    private val wall = Length.feetAndInches(8, 3, 5, 8)

    private fun ComposeUiTest.showFields(commits: MutableList<Length?>) {
        setContent {
            Column {
                MeasurementField(
                    state = rememberMeasurementFieldState(),
                    modifier = Modifier.testTag(FIELD),
                    onCommit = { commits += it },
                )
                MeasurementField(
                    state = rememberMeasurementFieldState(),
                    modifier = Modifier.testTag(OTHER),
                )
            }
        }
    }

    private fun ComposeUiTest.field(): SemanticsNodeInteraction = onNodeWithTag(FIELD)

    private fun SemanticsNodeInteraction.underlinedFrom(): Int? {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val spans = layouts.single().layoutInput.text.spanStyles
        return spans.singleOrNull { it.item.textDecoration == TextDecoration.Underline }?.start
    }

    private fun SemanticsNodeInteraction.stateDescription(): String? =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun SemanticsNodeInteraction.isError(): Boolean =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error) != null

    @Test
    fun doneCommitsTheCanonicalText() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("99 5/8")
        field().performImeAction()
        field().assertTextEquals("8' 3 5/8\"", includeEditableText = true)
        field().assertIsNotFocused()
        assertEquals(listOf<Length?>(wall), commits)
    }

    @Test
    fun losingFocusCommits() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("8'3-5/8\"")
        field().assertIsFocused()
        onNodeWithTag(OTHER).requestFocus()
        field().assertTextEquals("8' 3 5/8\"", includeEditableText = true)
        assertEquals(listOf<Length?>(wall), commits)
    }

    @Test
    fun invalidTextIsKeptAndNotCommitted() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("8' 2 mm")
        field().performImeAction()
        field().assertTextEquals("8' 2 mm", includeEditableText = true)
        assertEquals(emptyList<Length?>(), commits)
    }

    @Test
    fun blankTextIsNotCommitted() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("  ")
        field().performImeAction()
        field().assertTextEquals("", includeEditableText = true)
        assertEquals(emptyList<Length?>(), commits)
    }

    @Test
    fun clearingTheFieldCommitsNoLength() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("99 5/8")
        field().performImeAction()
        field().requestFocus()
        field().performTextClearance()
        field().performImeAction()
        assertEquals(listOf(wall, null), commits)
    }

    @Test
    fun leavingTheFieldUnchangedCommitsNothingNew() = runComposeUiTest {
        val commits = mutableListOf<Length?>()
        showFields(commits)
        field().performTextInput("99 5/8")
        field().performImeAction()
        field().requestFocus()
        field().performTextClearance()
        field().performTextInput("8' 3 5/8\"")
        onNodeWithTag(OTHER).requestFocus()
        assertEquals(listOf<Length?>(wall), commits)
    }

    @Test
    fun underlinesFromTheErrorIndex() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("8' 2 mm")
        assertEquals(5, field().underlinedFrom())
        assertEquals(true, field().isError())
    }

    @Test
    fun anErrorAtTheEndUnderlinesTheLastCharacter() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("3/")
        assertEquals(1, field().underlinedFrom())
    }

    @Test
    fun fixingTheTextClearsTheError() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("8' 3 5")
        assertEquals(5, field().underlinedFrom())
        field().performTextInput("/8\"")
        waitForIdle()
        assertNull(field().underlinedFrom())
        assertEquals(false, field().isError())
    }

    @Test
    fun aRoundedEntryShowsTheRoundedHint() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("3 21/32\"")
        assertNotNull(onNodeWithText("≈ 3 11/16\"").fetchSemanticsNode())
        field().performImeAction()
        onNodeWithText("≈ 3 11/16\"").assertDoesNotExist()
    }

    @Test
    fun theFieldSpeaksItsValue() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("99 5/8")
        assertEquals("8 feet 3 and 5 eighths inches", field().stateDescription())
        field().performTextReplacement("8' 2 mm")
        waitForIdle()
        assertNull(field().stateDescription())
    }

    @Test
    fun anExactEntryShowsNoHint() = runComposeUiTest {
        showFields(mutableListOf())
        field().performTextInput("3 5/8\"")
        onNodeWithText("≈", substring = true).assertDoesNotExist()
    }

    private companion object {
        const val FIELD = "field"
        const val OTHER = "other"
    }
}

package io.github.jacobpeterson.tapeline.compose

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.input.inputView
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class SoftKeyboardIosTest {
    @Test
    fun tappingAKeypadFieldSwapsTheKeyboardForAnEmptyView() {
        val request = tapField(useKeypad = true)

        assertNotNull(request.imeOptions.platformImeOptions?.inputView)
    }

    @Test
    fun tappingASystemKeyboardFieldKeepsTheKeyboard() {
        val request = tapField(useKeypad = false)

        assertNull(request.imeOptions.platformImeOptions?.inputView)
    }

    private fun tapField(useKeypad: Boolean): PlatformTextInputMethodRequest {
        val requests = mutableListOf<PlatformTextInputMethodRequest>()
        runComposeUiTest {
            setContent {
                InterceptPlatformTextInput({ request, _ ->
                    requests += request
                    awaitCancellation()
                }) {
                    MeasurementField(rememberMeasurementFieldState(), Modifier.testTag(FIELD), useKeypad = useKeypad)
                }
            }
            onNodeWithTag(FIELD).performClick()
            waitForIdle()
        }
        return requests.single()
    }

    private companion object {
        const val FIELD = "field"
    }
}

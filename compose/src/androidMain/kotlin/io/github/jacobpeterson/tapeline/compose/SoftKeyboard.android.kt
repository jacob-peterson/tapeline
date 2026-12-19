package io.github.jacobpeterson.tapeline.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import kotlinx.coroutines.awaitCancellation

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun WithoutSoftKeyboard(enabled: Boolean, content: @Composable () -> Unit) {
    val blocking by rememberUpdatedState(enabled)
    val interceptor = remember {
        PlatformTextInputInterceptor { request, next -> if (blocking) awaitCancellation() else next.startInputMethod(request) }
    }
    InterceptPlatformTextInput(interceptor, content)
}

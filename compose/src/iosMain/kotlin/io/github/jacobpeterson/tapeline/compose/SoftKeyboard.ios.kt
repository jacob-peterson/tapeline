package io.github.jacobpeterson.tapeline.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.text.input.ImeOptions
import androidx.compose.ui.text.input.PlatformImeOptions
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIView

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun WithoutSoftKeyboard(enabled: Boolean, content: @Composable () -> Unit) {
    val replacing by rememberUpdatedState(enabled)
    val interceptor = remember {
        PlatformTextInputInterceptor { request, next ->
            next.startInputMethod(if (replacing) request.withEmptyInputView() else request)
        }
    }
    InterceptPlatformTextInput(interceptor, content)
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalForeignApi::class)
private fun PlatformTextInputMethodRequest.withEmptyInputView(): PlatformTextInputMethodRequest {
    val emptyView = PlatformImeOptions { inputView(UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))) }
    return object : PlatformTextInputMethodRequest by this {
        override val imeOptions: ImeOptions = this@withEmptyInputView.imeOptions.copy(platformImeOptions = emptyView)
    }
}

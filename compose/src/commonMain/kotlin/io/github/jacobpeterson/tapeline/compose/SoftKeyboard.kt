package io.github.jacobpeterson.tapeline.compose

import androidx.compose.runtime.Composable

@Composable
internal expect fun WithoutSoftKeyboard(enabled: Boolean, content: @Composable () -> Unit)

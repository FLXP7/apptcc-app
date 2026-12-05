package com.example.apptcc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun AppTccTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AccountColors,
        typography = Typography,
        shapes = LudikoShapes,
        content = content
    )
}

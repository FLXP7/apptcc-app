package com.example.apptcc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

// Encapsulador do estilo visual básico para o projeto inteiro
@Composable
fun AppTccTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AccountColors,
        typography = Typography,
        content = content
    )
}

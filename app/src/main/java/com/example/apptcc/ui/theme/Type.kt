package com.example.apptcc.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

// Criado uma única vez aqui para o projeto todo ler a fonte do Comic Neue
val ComicNeeFontFamily = FontFamily(
    Font(R.font.comicneue_regular, FontWeight.Normal),
    Font(R.font.comicneue_bold, FontWeight.Bold)
)

// Estilos de texto padrão do Material Design 3 do aplicativo
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)
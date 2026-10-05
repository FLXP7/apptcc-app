package com.example.apptcc.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.apptcc.R


@Composable
fun SplashScreenR(onTimeout: () -> Unit) {
    // Temporizador da tela: aguarda 2 segundos e avança no fluxo do app
    LaunchedEffect(key1 = true) {
        delay(2000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Texto de boas-vindas do responsável
            Text(
                text = "Bem-Vindo ao",
                fontSize = 55.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ComicNeeFontFamily,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Imagem com o nome do aplicativo
            Image(
                painter = painterResource(id = R.drawable.titulo2),
                contentDescription = "Logo Ludiko",
                modifier = Modifier.height(40.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Ícone ilustrativo central da tela de carregamento
            Image(
                painter = painterResource(id = R.drawable.aluno_icon),
                contentDescription = "Mascote",
                modifier = Modifier.size(250.dp)
            )
        }
    }
}
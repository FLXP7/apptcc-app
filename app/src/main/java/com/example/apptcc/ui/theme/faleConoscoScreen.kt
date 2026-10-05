package com.example.apptcc.ui.theme

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactUsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    var messageText by remember { mutableStateOf("") }
    val maxCharLimit = 2000

    val azulBorda = Color(0xFFBBDBE8)
    val azulBotao = Color(0xFFBBDBE8)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Fale Conosco",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.Gray
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Instrução de uso da tela centralizada e justificada
            Text(
                text = "Caso tenha dúvidas, problemas técnicos ou sugestões, envie uma mensagem para a nossa equipe de suporte",
                fontSize = 15.sp,
                color = Color.DarkGray,
                textAlign = TextAlign.Justify,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
            )

            // Entrada de texto multi-linhas para a mensagem do usuário
            OutlinedTextField(
                value = messageText,
                onValueChange = { input ->
                    if (input.length <= maxCharLimit) {
                        messageText = input
                    }
                },
                placeholder = { Text("Escreva aqui...", color = Color.Gray) },
                singleLine = false,
                minLines = 8,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF9CCAD4),
                    unfocusedBorderColor = azulBorda,
                    cursorColor = Color(0xFF9CCAD4)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Mostrador dinâmico do limite numérico de caracteres restantes
            Text(
                text = "${messageText.length}/$maxCharLimit",
                color = Color.Gray,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, end = 4.dp, bottom = 48.dp),
                textAlign = TextAlign.End
            )

            // Botão de envio da mensagem escrita
            Button(
                onClick = {
                    if (messageText.isNotBlank()) {
                        Toast.makeText(
                            context,
                            "Mensagem enviada com sucesso!",
                            Toast.LENGTH_SHORT
                        ).show()
                        messageText = ""
                        onBackClick()
                    } else {
                        Toast.makeText(
                            context,
                            "Por favor, escreva uma mensagem antes de enviar.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = azulBotao),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .width(220.dp)
                    .height(54.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "Enviar",
                    fontSize = 20.sp,
                    color = Color(0xFF555555),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
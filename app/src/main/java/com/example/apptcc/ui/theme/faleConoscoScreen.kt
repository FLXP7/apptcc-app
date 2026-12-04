package com.example.apptcc.ui.theme

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactUsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    var messageText by remember { mutableStateOf("") }
    val maxCharLimit = 2000

    Scaffold(
        containerColor = LudikoSurface,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LudikoSurface, titleContentColor = LudikoInkPrimary),
                title = {
                    Text(
                        text = "Fale Conosco",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = LudikoInkPrimary,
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
                            tint = LudikoInkSecondary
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
            Text(
                text = "Caso tenha dúvidas, problemas técnicos ou sugestões, envie uma mensagem para a nossa equipe de suporte",
                fontFamily = Baloo2FontFamily,
                fontSize = 15.sp,
                color = LudikoInkSecondary,
                textAlign = TextAlign.Justify,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
            )

            OutlinedTextField(
                value = messageText,
                onValueChange = { input ->
                    if (input.length <= maxCharLimit) {
                        messageText = input
                    }
                },
                placeholder = { Text("Escreva aqui...", fontFamily = Baloo2FontFamily, color = LudikoInkMuted) },
                singleLine = false,
                minLines = 8,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LudikoInputSurface,
                    unfocusedContainerColor = LudikoInputSurface,
                    focusedBorderColor = LudikoTealPrimary,
                    unfocusedBorderColor = LudikoTealBorder,
                    cursorColor = LudikoTealPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "${messageText.length}/$maxCharLimit",
                fontFamily = Baloo2FontFamily,
                color = LudikoInkMuted,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, end = 4.dp, bottom = 48.dp),
                textAlign = TextAlign.End
            )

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
                colors = ButtonDefaults.buttonColors(containerColor = LudikoTeal, contentColor = LudikoInkPrimary),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .width(220.dp)
                    .height(54.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "Enviar",
                    fontFamily = Baloo2FontFamily,
                    fontSize = 20.sp,
                    color = LudikoInkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

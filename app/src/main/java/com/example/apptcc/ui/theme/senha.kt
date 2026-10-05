package com.example.apptcc.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

@Composable
fun EsqueciSenhaScreen(
    onBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onSuccessDismiss: () -> Unit
) {
    // Guarda o texto que o usuário digita no campo de email
    var email by remember { mutableStateOf("") }

    // Controla se o pop-up de sucesso deve aparecer na tela
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Cores do formulário centralizadas
    val azulDestaque = Color(0xFF7BA8B7)
    val azulBordaApagada = Color(0xFFBDE0EB)
    val cinzaTexto = Color.Gray

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(60.dp))

        // Logotipo do aplicativo
        Image(
            painter = painterResource(id = R.drawable.titulo2),
            contentDescription = "Ludiko Logo",
            modifier = Modifier
                .width(220.dp)
                .height(80.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Texto de instrução
        Text(
            text = "Insira um email para receber o código de recuperação",
            textAlign = TextAlign.Center,
            color = Color.DarkGray,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Campo para digitar o E-mail
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email", color = cinzaTexto) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = azulDestaque,
                unfocusedBorderColor = azulBordaApagada,
                focusedLabelColor = azulDestaque,
                cursorColor = azulDestaque
            )
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Botão de envio
        Button(
            onClick = {
                // Só abre o pop-up se o usuário digitou alguma coisa
                if (email.isNotBlank()) {
                    showSuccessDialog = true
                }
            },
            modifier = Modifier
                .width(200.dp)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = azulBordaApagada),
            shape = RoundedCornerShape(28.dp),
            elevation = ButtonDefaults.buttonElevation(4.dp)
        ) {
            Text(
                text = "Enviar",
                color = Color.DarkGray,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // Janela flutuante de sucesso
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSuccessDialog = false
                        onSuccessDismiss() // Executa a ação recebida por parâmetro (ex: voltar para tela de login)
                    }
                ) {
                    Text("OK", color = azulDestaque)
                }
            },
            title = { Text("Sucesso!") },
            text = { Text("E-mail de recuperação enviado com sucesso para: $email") },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EsqueciSenhaScreenPreview() {
    MaterialTheme {
        EsqueciSenhaScreen(
            onBack = {},
            onNavigateToCreate = {},
            onSuccessDismiss = {}
        )
    }
}
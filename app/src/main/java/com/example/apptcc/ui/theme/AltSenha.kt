package com.example.apptcc.ui.theme

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    // Estados para armazenar as senhas
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Estados para alternar a visibilidade de cada campo de senha
    var oldPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }

    val azulBorda = Color(0xFFBBDBE8)
    val azulBotao = Color(0xFFBBDBE8)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Redefinição de senha",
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
                            tint = lightGray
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

            // Campo para digitar a senha antiga
            OutlinedTextField(
                value = oldPassword,
                onValueChange = {
                    oldPassword = it
                    if (errorMessage.isNotEmpty()) errorMessage = ""
                },
                placeholder = { Text("Senha antiga", color = lightGray) },
                singleLine = true,
                visualTransformation = if (oldPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (oldPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    val description = if (oldPasswordVisible) "Esconder senha" else "Mostrar senha"

                    IconButton(onClick = { oldPasswordVisible = !oldPasswordVisible }) {
                        Icon(imageVector = image, contentDescription = description, tint = AzulTexto)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AzulPricipal,
                    unfocusedBorderColor = AzulSecundario,
                    cursorColor = AzulPricipal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )

            // Campo para digitar a nova senha
            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    if (errorMessage.isNotEmpty()) errorMessage = ""
                },
                placeholder = { Text("Nova senha", color = lightGray) },
                singleLine = true,
                visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (newPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    val description = if (newPasswordVisible) "Esconder senha" else "Mostrar senha"

                    IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                        Icon(imageVector = image, contentDescription = description, tint = AzulTexto)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AzulPricipal,
                    unfocusedBorderColor = AzulSecundario,
                    cursorColor = AzulPricipal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )

            // Campo para confirmar a nova senha informada
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    if (errorMessage.isNotEmpty()) errorMessage = ""
                },
                placeholder = { Text("Confirme a nova senha", color = lightGray) },
                singleLine = true,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (confirmPasswordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    val description = if (confirmPasswordVisible) "Esconder senha" else "Mostrar senha"

                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(imageVector = image, contentDescription = description, tint = AzulTexto)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AzulPricipal,
                    unfocusedBorderColor = AzulSecundario,
                    cursorColor = AzulPricipal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            // Mensagem de validação de erro em tempo real
            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Ação de confirmação e validação dos requisitos da senha
            Button(
                onClick = {
                    val passwordRegex = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!*()_+\\-=\\[\\]{};':\",.<>/?]).{8,}$".toRegex()

                    when {
                        oldPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank() -> {
                            errorMessage = "Preencha todos os campos."
                        }
                        newPassword != confirmPassword -> {
                            errorMessage = "As senhas não coincidem."
                        }
                        !newPassword.matches(passwordRegex) -> {
                            errorMessage = "A senha deve ter no mínimo 8 dígitos, incluir letras maiúsculas, minúsculas, números e caracteres especiais."
                        }
                        else -> {
                            errorMessage = ""
                            Toast.makeText(context, "Senha alterada com sucesso!", Toast.LENGTH_SHORT).show()
                            onBackClick()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AzulPricipal),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .width(220.dp)
                    .height(54.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "Confirmar",
                    fontSize = 20.sp,
                    color = Gray,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
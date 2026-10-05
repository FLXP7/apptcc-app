package com.example.apptcc.ui.theme

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeLimitScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    // Estados da tela
    var currentTime by remember { mutableStateOf("1:00:00") }
    var showEditDialog by remember { mutableStateOf(false) }
    var inputTime by remember { mutableStateOf("") }

    // Cores do tema da tela
    val azulFundo = Color(0xFFBBDBE8)
    val azulBotao = Color(0xFF769AAD)
    val textoEscuro = Color(0xFF333333)
    val azulTituloModal = Color(0xFF2C5E72)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Tempo-limite de atividades",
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Texto de instrução para o usuário
            Text(
                text = "Defina um limite diário de uso que sua criança terá disponível para jogar.",
                fontSize = 16.sp,
                color = Color.DarkGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = TextAlign.Center
            )

            // Painel central de informações
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = azulFundo)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    // Área clicável para abrir a edição do tempo
                    Row(
                        modifier = Modifier
                            .clickable {
                                inputTime = currentTime
                                showEditDialog = true
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = currentTime,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar tempo",
                            tint = Color.Gray,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Lista de tempos sugeridos para escolha rápida
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        RecommendedTimeButton("45:00") { currentTime = "45:00" }
                        RecommendedTimeButton("1:30:00") { currentTime = "1:30:00" }
                        RecommendedTimeButton("2:00:00") { currentTime = "2:00:00" }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    // Botão para salvar a configuração final
                    Button(
                        onClick = {
                            Toast.makeText(context, "Alteração salva", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = azulBotao),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .width(180.dp)
                            .height(50.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Text(
                            text = "Salvar",
                            fontSize = 20.sp,
                            color = textoEscuro,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Janela flutuante para edição personalizada do tempo
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text(
                    text = "Editar Tempo Limite",
                    color = azulTituloModal,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = inputTime,
                    onValueChange = { inputTime = it },
                    label = { Text("Novo tempo") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = azulBotao,
                        unfocusedBorderColor = azulFundo,
                        focusedLabelColor = azulTituloModal,
                        cursorColor = azulBotao
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Verifica se o campo não está vazio antes de atualizar
                        if (inputTime.isNotBlank()) {
                            currentTime = inputTime
                        }
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = azulBotao)
                ) {
                    Text("OK", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

// Botão estilizado para as opções de tempo sugeridas
@Composable
fun RecommendedTimeButton(time: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = time,
            fontSize = 15.sp,
            color = Color(0xFF222222)
        )
    }
}
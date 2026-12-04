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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeLimitScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current

    var currentTime by remember { mutableStateOf("1:00:00") }
    var showEditDialog by remember { mutableStateOf(false) }
    var inputTime by remember { mutableStateOf("") }

    val azulFundo = LudikoTealSoft
    val azulBotao = LudikoTealPrimary
    val azulTituloModal = LudikoTealDeep

    Scaffold(
        containerColor = LudikoSurface,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LudikoSurface, titleContentColor = LudikoInkPrimary),
                title = {
                    Text(
                        text = "Tempo-limite de atividades",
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Defina um limite diário de uso que sua criança terá disponível para jogar.",
                fontFamily = Baloo2FontFamily,
                fontSize = 16.sp,
                color = LudikoInkSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = TextAlign.Center
            )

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
                            fontFamily = Baloo2FontFamily,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = LudikoInkPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar tempo",
                            tint = LudikoTealDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        RecommendedTimeButton("45:00") { currentTime = "45:00" }
                        RecommendedTimeButton("1:30:00") { currentTime = "1:30:00" }
                        RecommendedTimeButton("2:00:00") { currentTime = "2:00:00" }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    Button(
                        onClick = {
                            Toast.makeText(context, "Alteração salva", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = azulBotao, contentColor = LudikoSurface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .width(180.dp)
                            .height(50.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                    ) {
                        Text(
                            text = "Salvar",
                            fontFamily = Baloo2FontFamily,
                            fontSize = 20.sp,
                            color = LudikoSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text(
                    text = "Editar Tempo Limite",
                    fontFamily = Baloo2FontFamily,
                    color = azulTituloModal,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = inputTime,
                    onValueChange = { inputTime = it },
                    label = { Text("Novo tempo", fontFamily = Baloo2FontFamily) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LudikoInputSurface,
                        unfocusedContainerColor = LudikoInputSurface,
                        focusedBorderColor = azulBotao,
                        unfocusedBorderColor = LudikoTealBorder,
                        focusedLabelColor = azulTituloModal,
                        cursorColor = azulBotao
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputTime.isNotBlank()) {
                            currentTime = inputTime
                        }
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = azulBotao, contentColor = LudikoSurface)
                ) {
                    Text("OK", fontFamily = Baloo2FontFamily, color = LudikoSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancelar", fontFamily = Baloo2FontFamily, color = LudikoInkSecondary)
                }
            },
            containerColor = LudikoSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun RecommendedTimeButton(time: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(LudikoSurface.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = time,
            fontFamily = Baloo2FontFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = LudikoInkPrimary
        )
    }
}

package com.example.apptcc.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R


@Composable
fun SelectionIIScreen(
    onResponsavelClick: () -> Unit, // Ação para ir para o login do responsável
    onAlunoClick: () -> Unit,       // Ação para ir para as boas-vindas do aluno
    onBack: () -> Unit              // Ação para voltar à tela anterior se precisar
) {
    // Alinha o conteúdo na vertical e centraliza na horizontal
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Espaçamentos para ajustar a posição dos elementos na tela
        Spacer(modifier = Modifier.height(60.dp))
        Spacer(modifier = Modifier.weight(0.8f))

        // Título de comando da tela
        Text(
            text = "Entrar como:",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4A4A4A)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Opção do Aluno
        SelectionButton(
            text = "Aluno(a)",
            iconRes = R.drawable.crianca,
            backgroundColor = Color(0xFFCCADDA),
            color = RoxoPrincipal,
            onClick = onAlunoClick,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Opção do Responsável
        SelectionButton(
            text = "Responsável",
            iconRes = R.drawable.pais,
            backgroundColor = Color(0xFFBBDBE8),
            color = AzulPricipal,
            onClick = onResponsavelClick
        )

        // Empurra o layout para cima para dar uma boa proporção visual
        Spacer(modifier = Modifier.weight(1.4f))
    }
}
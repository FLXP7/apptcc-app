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
fun SelectionScreen(
    onAlunoClick: () -> Unit,       // Ação para quando clicar no botão do Aluno
    onResponsavelClick: () -> Unit,  // Ação para quando clicar no botão do Responsável
    onBack: () -> Boolean
) {

    val corTextoTitulo = Color(0xFF4A4A4A)

    // Alinha tudo na vertical e centraliza horizontalmente
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Espaçamentos para topo não ficar colado
        Spacer(modifier = Modifier.height(60.dp))
        Spacer(modifier = Modifier.weight(0.8f))

        // Texto principal da tela
        Text(
            text = "Começar como:",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = corTextoTitulo
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Botão do Aluno
        SelectionButton(
            text = "Aluno(a)",
            iconRes = R.drawable.crianca,
            backgroundColor = Color(0xFFCCADDA),
            color = RoxoPrincipal,
            onClick = onAlunoClick,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Botão do Responsável
        SelectionButton(
            text = "Responsável",
            iconRes = R.drawable.pais,
            backgroundColor = Color(0xFFBBDBE8), // Azul claro
            color = AzulPricipal,
            onClick = onResponsavelClick,
        )

        // Empurra o conteúdo um pouco para cima para dar um respiro no fundo
        Spacer(modifier = Modifier.weight(1.4f))
    }
}
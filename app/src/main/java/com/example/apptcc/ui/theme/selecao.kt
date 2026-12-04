package com.example.apptcc.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

@Composable
fun SelectionScreen(
    onAlunoClick: () -> Unit,
    onResponsavelClick: () -> Unit,
    onBack: () -> Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LudikoSurface)
            .padding(horizontal = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))
        Spacer(modifier = Modifier.weight(0.8f))

        Text(
            text = "Começar como:",
            fontFamily = Baloo2FontFamily,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = LudikoInkPrimary
        )

        Spacer(modifier = Modifier.height(40.dp))

        SelectionButton(
            text = "Aluno(a)",
            iconRes = R.drawable.crianca,
            backgroundColor = LudikoLilac,
            color = RoxoPrincipal,
            onClick = onAlunoClick
        )

        Spacer(modifier = Modifier.height(24.dp))

        SelectionButton(
            text = "Responsável",
            iconRes = R.drawable.pais,
            backgroundColor = LudikoTealSoft,
            color = AzulPricipal,
            onClick = onResponsavelClick
        )

        Spacer(modifier = Modifier.weight(1.4f))
    }
}

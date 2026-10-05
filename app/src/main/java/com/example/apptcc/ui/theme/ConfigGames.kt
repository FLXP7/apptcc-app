package com.example.apptcc.ui.theme

import com.example.apptcc.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigureGamesScreen(onBackClick: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Acesso aos jogos", fontSize = 20.sp, fontWeight = FontWeight.Bold) }, // CORRIGIDO: "Jogos" -> "jogos" para combinar com as outras telas
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Image(
                painter = painterResource(id = R.drawable.avisopais),
                contentDescription = "Aviso para os pais",
                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.weight(1f))

            // Box informativo sobre o bloqueio/permissões de aplicativos
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD0E7EF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                    Text("Gerenciar jogos", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF263238)) // CORRIGIDO: Padronização de maiúscula
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Aqui você pode permitir ou bloquear o acesso aos jogos instalados no dispositivo.", fontSize = 14.sp, color = Color(0xFF546E7A))
                }
            }

            Spacer(modifier = Modifier.weight(1.3f))
        }
    }
}
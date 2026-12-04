package com.example.apptcc.ui.theme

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigureGamesScreen(onBackClick: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Acesso aos jogos",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = LudikoInkPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = LudikoInkSecondary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = LudikoSurface)
            )
        },
        containerColor = LudikoSurface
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

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = LudikoTealSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                    Text(
                        "Gerenciar jogos",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = LudikoInkPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Aqui você pode permitir ou bloquear o acesso aos jogos instalados no dispositivo.",
                        fontFamily = Baloo2FontFamily,
                        fontSize = 14.sp,
                        color = LudikoTealInk
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1.3f))
        }
    }
}

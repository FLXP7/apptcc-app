package com.example.apptcc.ui.parents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SoftBlueHeader = Color(0xFFD6E8FF)
private val Ink = Color(0xFF1E293B)
private val LightDivider = Color(0xFFE2E8F0)
private val MutedGray = Color(0xFFEDF2F7)

@Composable
fun ParentsDashboardScreen(uiState: ParentsDashboardUiState, onConfigClick: () -> Unit) {
    Scaffold(
        containerColor = Color.White
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Topo da tela com saudação e link de configurações
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SoftBlueHeader)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Olá, ${uiState.parentName}",
                        color = Ink,
                        fontFamily = com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    IconButton(
                        onClick = onConfigClick,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configurações",
                            tint = Ink.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Pergunta introdutória de boas-vindas
            item {
                Text(
                    text = "Vamos ver como sua\ncriança está se saindo?",
                    color = Ink,
                    fontFamily = com.example.apptcc.ui.theme.Baloo2FontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
                DividerHorizontal()
            }

            // Seção 1: Listagem lateral dos gráficos circulares de progresso
            item {
                DashboardSectionTitle(title = "Desempenho")

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.performanceTopics) { topic ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(80.dp)
                        ) {
                            PieChartView(progress = topic.progress, baseColor = topic.color)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = topic.title,
                                color = Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                DividerHorizontal()
            }

            // Seção 2: Contador numérico de acertos diários
            item {
                DashboardSectionTitle(title = "Acertos")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.dailyCorrectAnswers} ",
                        color = Ink,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Acertos diários",
                        color = Ink.copy(alpha = 0.6f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                DividerHorizontal()
            }

            // Seção 3: Gráfico com barras de tempo de uso por dia
            item {
                DashboardSectionTitle(title = "Tempo de uso")
                BarChartWithRulerView(usageData = uiState.weeklyUsage)
                Spacer(modifier = Modifier.height(24.dp))
                DividerHorizontal()
            }

            // Seção 4: Informativo do jogo mais jogado pela criança
            item {
                DashboardSectionTitle(title = "Atividade mais acessada")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .shadow(2.dp, RoundedCornerShape(16.dp))
                            .background(MutedGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = uiState.mostAccessedGame.emojiPlaceholder, fontSize = 34.sp)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = uiState.mostAccessedGame.gameTitle,
                            color = Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            // CORRIGIDO: "acessada" -> "acessado" para concordar com o termo correto "Jogo" ou "Exercício"
                            text = "${uiState.mostAccessedGame.accessCount} vezes acessado no\núltimo mês",
                            color = Ink.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// Estilo unificado para os títulos das seções do painel
@Composable
private fun DashboardSectionTitle(title: String) {
    Text(
        text = title,
        color = Ink,
        fontFamily = com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
    )
}

// Linha fina cinza para divisão visual das informações
@Composable
private fun DividerHorizontal() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LightDivider)
    )
}

// Gráfico circular em formato rosca que calcula e exibe percentuais
@Composable
private fun PieChartView(progress: Float, baseColor: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(66.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeftOffset = Offset(strokeWidth / 2, strokeWidth / 2)

            // Arco cinza de fundo
            drawArc(
                color = MutedGray,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            // Arco colorido preenchido conforme a porcentagem
            drawArc(
                color = baseColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Text(
            text = "${(progress * 100).toInt()}%",
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Estrutura do gráfico de barras verticais com régua indicadora lateral
@Composable
private fun BarChartWithRulerView(usageData: List<DailyUsageUi>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Marcações de horas da régua lateral esquerda
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(bottom = 22.dp, end = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(text = "4h", color = Ink.copy(alpha = 0.4f), fontSize = 11.sp)
            Text(text = "3h", color = Ink.copy(alpha = 0.4f), fontSize = 11.sp)
            Text(text = "2h", color = Ink.copy(alpha = 0.4f), fontSize = 11.sp)
            Text(text = "1h", color = Ink.copy(alpha = 0.4f), fontSize = 11.sp)
            Text(text = "0m", color = Ink.copy(alpha = 0.4f), fontSize = 11.sp)
        }

        // Renderização individual das colunas de dados
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            val maxMinutesRange = 240f // Limite correspondente ao teto de 4 horas

            usageData.forEach { data ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .weight(1f, fill = false)
                            .fillMaxHeight(fraction = (data.minutes.toFloat() / maxMinutesRange).coerceAtMost(1f))
                            .background(data.color, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = data.dayLetter,
                        color = Ink.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
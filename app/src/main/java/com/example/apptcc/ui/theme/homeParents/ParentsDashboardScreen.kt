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
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.LudikoBackground
import com.example.apptcc.ui.theme.LudikoInkMuted
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoInkSecondary
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTealBorderSoft
import com.example.apptcc.ui.theme.LudikoTealSoft

private val SoftBlueHeader = LudikoTealSoft
private val Ink = LudikoInkPrimary
private val SecondaryInk = LudikoInkSecondary
private val MutedInk = LudikoInkMuted
private val LightDivider = LudikoTealBorderSoft
private val MutedGray = LudikoBackground

@Composable
fun ParentsDashboardScreen(uiState: ParentsDashboardUiState, onConfigClick: () -> Unit) {
    Scaffold(
        containerColor = LudikoSurface
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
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
                        fontFamily = Baloo2FontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    IconButton(
                        onClick = onConfigClick,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configurações",
                            tint = Ink
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Vamos ver como sua\ncriança está se saindo?",
                    color = Ink,
                    fontFamily = Baloo2FontFamily,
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
                                fontFamily = Baloo2FontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                DividerHorizontal()
            }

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
                        fontFamily = Baloo2FontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Acertos diários",
                        color = SecondaryInk,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                DividerHorizontal()
            }

            item {
                DashboardSectionTitle(title = "Tempo de uso")
                BarChartWithRulerView(usageData = uiState.weeklyUsage)
                Spacer(modifier = Modifier.height(24.dp))
                DividerHorizontal()
            }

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
                            fontFamily = Baloo2FontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${uiState.mostAccessedGame.accessCount} vezes acessado no\núltimo mês",
                            color = SecondaryInk,
                            fontFamily = Baloo2FontFamily,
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

@Composable
private fun DashboardSectionTitle(title: String) {
    Text(
        text = title,
        color = Ink,
        fontFamily = Baloo2FontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
    )
}

@Composable
private fun DividerHorizontal() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LightDivider)
    )
}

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

            drawArc(
                color = MutedGray,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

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
            fontFamily = Baloo2FontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BarChartWithRulerView(usageData: List<DailyUsageUi>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(bottom = 22.dp, end = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(text = "4h", color = MutedInk, fontFamily = Baloo2FontFamily, fontSize = 11.sp)
            Text(text = "3h", color = MutedInk, fontFamily = Baloo2FontFamily, fontSize = 11.sp)
            Text(text = "2h", color = MutedInk, fontFamily = Baloo2FontFamily, fontSize = 11.sp)
            Text(text = "1h", color = MutedInk, fontFamily = Baloo2FontFamily, fontSize = 11.sp)
            Text(text = "0m", color = MutedInk, fontFamily = Baloo2FontFamily, fontSize = 11.sp)
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            val maxMinutesRange = 240f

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
                        color = SecondaryInk,
                        fontFamily = Baloo2FontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

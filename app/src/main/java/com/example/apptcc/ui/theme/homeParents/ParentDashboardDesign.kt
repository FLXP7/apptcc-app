package com.example.apptcc.ui.parents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.util.Locale

private val chartColors = listOf(Color(0xFFCDE6B9), Color(0xFFF5CBE3), Color(0xFFD1B2E0), Color(0xFFBDE0EB), Color(0xFFA6DBCE), Color(0xFFF9DE85), Color(0xFFEEADB4))

@Composable
fun ParentDashboardDesign(panel: JSONObject) {
    val progress = panel.getJSONArray("progresso")
    if (progress.length() > 0) {
        Text("Acertos por matéria · histórico", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            (0 until progress.length()).forEach { index ->
                val topic = progress.getJSONObject(index)
                val correct = topic.optInt("acertos")
                val total = correct + topic.optInt("erros")
                val fraction = if (total > 0) (correct.toFloat() / total).coerceIn(0f, 1f) else 0f
                Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { fraction }, color = chartColors[index % chartColors.size],
                            trackColor = Color(0xFFEDF2F7), strokeWidth = 8.dp, modifier = Modifier.size(70.dp))
                        Text("${(fraction * 100).toInt()}%", fontSize = 13.sp)
                    }
                    Text(topic.optString("titulo_categoria", "Atividades"), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    Text("$correct/$total acertos", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        HorizontalDivider(color = Color(0xFFE2E8F0))
    }
    Text("Últimos 7 dias", style = MaterialTheme.typography.titleLarge)
    Text("${panel.optInt("partidas")} partidas • ${panel.optInt("acertos")} acertos • ${panel.optInt("erros")} erros")
    Surface(color = Color(0xFFE0CCEF).copy(alpha = .4f), shape = RoundedCornerShape(20.dp)) {
        Text("${panel.optInt("pontos")} pontos acumulados", Modifier.fillMaxWidth().padding(20.dp), style = MaterialTheme.typography.titleMedium)
    }
    val days = panel.getJSONArray("dias")
    if (days.length() > 0) {
        Text("Tempo de uso", style = MaterialTheme.typography.titleMedium)
        val maximum = (0 until days.length()).maxOf { days.getJSONObject(it).getDouble("segundos") }.coerceAtLeast(60.0)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (0 until days.length()).forEach { index ->
                val day = days.getJSONObject(index)
                val seconds = day.getDouble("segundos")
                Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.height(125.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.width(24.dp).height((seconds / maximum * 125).toFloat().dp)
                            .background(chartColors[index % chartColors.size], RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                    }
                    Text(day.getString("data").takeLast(5).split("-").reversed().joinToString("/"), fontSize = 10.sp)
                    Text(String.format(Locale.forLanguageTag("pt-BR"), "%.1f", seconds / 60) + " min", fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
    if (panel.optInt("partidas") == 0) Text("As atividades concluídas ou encerradas aparecerão aqui.")
    panel.optJSONObject("favorito")?.let {
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Text("Atividade mais acessada", style = MaterialTheme.typography.titleMedium)
        Surface(color = Color(0xFFEDF2F7), shape = RoundedCornerShape(20.dp)) {
            Text("Mais jogado: ${it.optString("nome")} (${it.optInt("acessos")} partidas)", Modifier.fillMaxWidth().padding(20.dp))
        }
    }
}

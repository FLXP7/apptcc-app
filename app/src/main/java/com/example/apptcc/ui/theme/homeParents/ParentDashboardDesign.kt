package com.example.apptcc.ui.parents

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ui.theme.LudikoChartPalette
import com.example.apptcc.ui.theme.LudikoGreenDeep
import com.example.apptcc.ui.theme.LudikoInkPrimary
import com.example.apptcc.ui.theme.LudikoLilacSoft
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoTealBorderSoft
import com.example.apptcc.ui.theme.LudikoTealSurface
import org.json.JSONObject

private val chartColors = LudikoChartPalette

@Composable
fun ParentDashboardDesign(panel: JSONObject) {
    val start = panel.optString("inicio").split("-").reversed().joinToString("/")
    val end = panel.optString("fim").split("-").reversed().joinToString("/")
    Text(if (panel.optBoolean("semana_atual")) "Esta semana · $start a $end" else "$start a $end",
        style = MaterialTheme.typography.titleMedium)
    if (panel.optBoolean("semana_atual")) Text("Semana em andamento", style = MaterialTheme.typography.bodySmall, color = LudikoGreenDeep)
    Surface(color = LudikoLilacSoft, shape = RoundedCornerShape(LudikoRadius.Card)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${formatPlayTime(panel.optLong("segundos"))} de jogo", style = MaterialTheme.typography.headlineSmall, color = LudikoInkPrimary)
            Text("${panel.optInt("dias_ativos")} dias ativos · ${panel.optInt("concluidas")} atividades concluídas", color = LudikoInkPrimary)
            Text("${panel.optInt("acertos")} acertos · ${panel.optInt("erros")} erros · ${panel.optInt("partidas")} partidas", color = LudikoInkPrimary)
            Text(if (panel.isNull("aproveitamento")) "Ainda sem respostas nesta semana" else "${panel.optInt("aproveitamento")}% de acertos", color = LudikoInkPrimary)
            Text("${panel.optInt("pontos_semana", panel.optInt("pontos"))} pontos nesta semana", color = LudikoInkPrimary)
        }
    }
    val progress = panel.getJSONArray("progresso")
    if (progress.length() > 0) {
        Text("Progresso por matéria nesta semana", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            (0 until progress.length()).forEach { index ->
                val topic = progress.getJSONObject(index)
                val correct = topic.optInt("acertos")
                val total = correct + topic.optInt("erros")
                val fraction = if (total > 0) (correct.toFloat() / total).coerceIn(0f, 1f) else 0f
                Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { fraction }, color = chartColors[index % chartColors.size],
                            trackColor = LudikoTealBorderSoft, strokeWidth = 8.dp, modifier = Modifier.size(70.dp))
                        Text(if (total > 0) "${(fraction * 100).toInt()}%" else "—", fontSize = 13.sp)
                    }
                    Text(topic.optString("titulo_categoria", "Atividades"), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    Text("$correct/$total acertos", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        HorizontalDivider(color = LudikoTealBorderSoft)
    }
    val days = panel.getJSONArray("dias")
    if (days.length() > 0) {
        Text("Tempo de jogo por dia", style = MaterialTheme.typography.titleMedium)
        val maximum = (0 until days.length()).maxOf { days.getJSONObject(it).getDouble("segundos") }.coerceAtLeast(60.0)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val dayWidth = ((maxWidth - 4.dp * (days.length() - 1)) / days.length()).coerceAtLeast(36.dp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0 until days.length()).forEach { index ->
                val day = days.getJSONObject(index)
                val seconds = day.getDouble("segundos")
                Column(Modifier.width(dayWidth), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.height(125.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.width(24.dp).height((seconds / maximum * 125).toFloat().dp)
                            .background(chartColors[index % chartColors.size], RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)))
                    }
                    Text(day.getString("data").takeLast(5).split("-").reversed().joinToString("/"), fontSize = 10.sp)
                    Text(formatPlayTime(seconds.toLong()), fontSize = 10.sp, textAlign = TextAlign.Center)
                    Text("${day.optInt("acertos")} acertos", fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
            }
        }
    }
    Text("O histórico inclui partidas encerradas e sincronizadas. O tempo é atribuído ao dia em que a partida foi registrada.", style = MaterialTheme.typography.bodySmall)
    if (panel.optInt("partidas") == 0) Text("Nenhuma partida registrada nesta semana.")
    panel.optJSONObject("comparacao")?.let { previous ->
        HorizontalDivider(color = LudikoTealBorderSoft)
        Text("Semana anterior", style = MaterialTheme.typography.titleMedium)
        if (previous.optInt("partidas_anterior") == 0) Text("Sem partidas na semana anterior para comparar.")
        else {
            Text("${formatPlayTime(previous.optLong("segundos_anterior"))} de jogo · ${previous.optInt("acertos_anterior")} acertos · ${previous.optInt("concluidas_anterior")} concluídas")
            if (!previous.isNull("aproveitamento_anterior") && !panel.isNull("aproveitamento")) {
                val change = panel.optInt("aproveitamento") - previous.optInt("aproveitamento_anterior")
                Text("Variação dos acertos: ${if (change > 0) "+" else ""}$change pontos percentuais")
            }
        }
        if (panel.optBoolean("semana_atual")) Text("A semana atual ainda não terminou; os totais podem mudar.", style = MaterialTheme.typography.bodySmall)
    }
    panel.optJSONObject("favorito")?.let {
        HorizontalDivider(color = LudikoTealBorderSoft)
        Text("Atividade mais acessada", style = MaterialTheme.typography.titleMedium)
        Surface(color = LudikoTealSurface, shape = RoundedCornerShape(LudikoRadius.Card)) {
            Text("Mais jogado: ${it.optString("nome")} (${it.optInt("acessos")} partidas)", Modifier.fillMaxWidth().padding(20.dp), color = LudikoInkPrimary)
        }
    }
}

fun formatPlayTime(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return when {
        safe < 60 -> "$safe s"
        safe < 3600 -> "${safe / 60} min"
        else -> "${safe / 3600} h ${safe % 3600 / 60} min"
    }
}

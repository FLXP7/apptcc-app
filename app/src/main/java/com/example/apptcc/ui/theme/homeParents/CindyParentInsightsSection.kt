package com.example.apptcc.ui.parents

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.ai.CindyAvatar
import com.example.apptcc.ai.CindyEmotion
import com.example.apptcc.ai.ParentInsightsDataDto
import com.example.apptcc.ai.ParentInsightsRequest
import com.example.apptcc.ai.ParentInsightsUiState
import com.example.apptcc.ai.RecommendedActivityDto
import com.example.apptcc.ai.SkillBreakdownDto
import com.example.apptcc.ai.buildParentInsightsRequest
import com.example.apptcc.ai.toWeeklyPanelSnapshot
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.GameColors
import com.example.apptcc.ui.theme.IdentidadeAzulForte
import com.example.apptcc.ui.theme.IdentidadeAzulSuave
import com.example.apptcc.ui.theme.IdentidadeLaranjaForte
import com.example.apptcc.ui.theme.IdentidadeLaranjaSuave
import com.example.apptcc.ui.theme.IdentidadeRoxo
import com.example.apptcc.ui.theme.IdentidadeRoxoForte
import com.example.apptcc.ui.theme.IdentidadeRoxoSuave
import com.example.apptcc.ui.theme.IdentidadeVerdeForte
import com.example.apptcc.ui.theme.IdentidadeVerdeSuave
import com.example.apptcc.ui.theme.LudikoBorders
import com.example.apptcc.ui.theme.LudikoLilacSurface
import com.example.apptcc.ui.theme.LudikoPillShape
import com.example.apptcc.ui.theme.LudikoRadius
import com.example.apptcc.ui.theme.LudikoSurface
import com.example.apptcc.ui.theme.LudikoTealBorderSoft
import com.example.apptcc.ui.theme.RoundedActionButton
import org.json.JSONObject

private data class TrendBadgeStyle(
    val label: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
fun CindyParentInsightsSection(
    childId: String,
    childName: String,
    schoolYear: String,
    weeksAgo: Int,
    panel: JSONObject,
    uiState: ParentInsightsUiState,
    enabled: Boolean,
    onGenerate: (ParentInsightsRequest) -> Unit,
    onRetry: () -> Unit
) {
    val triggerGeneration = {
        val snapshot = panel.toWeeklyPanelSnapshot()
        val request = buildParentInsightsRequest(
            childId = childId,
            childName = childName,
            schoolYear = schoolYear,
            weeksAgo = weeksAgo,
            snapshot = snapshot
        )
        onGenerate(request)
    }

    HorizontalDivider(color = LudikoTealBorderSoft)

    Surface(
        color = LudikoLilacSurface,
        shape = RoundedCornerShape(LudikoRadius.CardLarge),
        border = BorderStroke(LudikoBorders.Hairline, IdentidadeRoxoSuave),
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(150))
            },
            label = "parentInsightsState"
        ) { state ->
            when (state) {
                ParentInsightsUiState.Idle -> CindyParentIdleCard(
                    childName = childName,
                    enabled = enabled && childId.isNotBlank(),
                    onGenerate = triggerGeneration
                )
                ParentInsightsUiState.Loading -> CindyParentLoadingCard(childName = childName)
                is ParentInsightsUiState.Error -> CindyParentErrorCard(
                    state = state,
                    enabled = enabled,
                    onRetry = onRetry,
                    onGenerateFresh = triggerGeneration
                )
                is ParentInsightsUiState.Success -> CindyParentReportCard(
                    childName = childName,
                    data = state.data,
                    enabled = enabled,
                    onRefresh = triggerGeneration
                )
            }
        }
    }
}

@Composable
private fun CindyParentIdleCard(
    childName: String,
    enabled: Boolean,
    onGenerate: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CindyAvatar(emotion = CindyEmotion.HAPPY, size = 56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Análise pedagógica da Cindy",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GameColors.Ink
                )
                Text(
                    text = "Apoio inteligente para acompanhar $childName",
                    style = MaterialTheme.typography.bodySmall,
                    color = GameColors.Muted
                )
            }
        }

        Text(
            text = "A Cindy resume os pontos fortes da semana, destaca o que merece atenção e sugere atividades para estimular o aprendizado.",
            style = MaterialTheme.typography.bodyMedium,
            color = GameColors.Ink
        )

        Button(
            onClick = onGenerate,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(LudikoRadius.Button),
            colors = ButtonDefaults.buttonColors(
                containerColor = IdentidadeRoxoForte,
                contentColor = LudikoSurface
            )
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Gerar análise da Cindy",
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CindyParentLoadingCard(childName: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CindyAvatar(emotion = CindyEmotion.THINKING, thinking = true, size = 56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Cindy está analisando...",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GameColors.Ink
                )
                Text(
                    text = "Avaliando o progresso semanal de $childName",
                    style = MaterialTheme.typography.bodySmall,
                    color = GameColors.Muted
                )
            }
        }

        LinearProgressIndicator(
            color = IdentidadeRoxo,
            trackColor = IdentidadeRoxoSuave,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )

        Text(
            text = "Estamos organizando recomendações personalizadas. A primeira análise pode levar alguns segundos.",
            style = MaterialTheme.typography.bodySmall,
            color = GameColors.Muted
        )
    }
}

@Composable
private fun CindyParentErrorCard(
    state: ParentInsightsUiState.Error,
    enabled: Boolean,
    onRetry: () -> Unit,
    onGenerateFresh: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CindyAvatar(emotion = CindyEmotion.SUPPORTIVE, size = 52.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Não foi possível gerar agora",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = IdentidadeLaranjaForte
                )
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GameColors.Ink
                )
            }
        }

        RoundedActionButton(
            onClick = if (state.isRetryable) onRetry else onGenerateFresh,
            enabled = enabled
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (state.isRetryable) "Tentar novamente" else "Gerar análise da Cindy",
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CindyParentReportCard(
    childName: String,
    data: ParentInsightsDataDto,
    enabled: Boolean,
    onRefresh: () -> Unit
) {
    val insights = data.insights
    val clampedScore = insights.engagementScore.coerceIn(0, 100)
    val generatedDate = formatIsoDate(data.generatedAt)

    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CindyAvatar(emotion = CindyEmotion.PROUD, size = 52.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Análise da Cindy · $childName",
                    fontFamily = Baloo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GameColors.Ink
                )
                if (generatedDate.isNotBlank()) {
                    Text(
                        text = "Gerado em $generatedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = GameColors.Muted
                    )
                }
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = enabled,
                shape = RoundedCornerShape(LudikoRadius.Input),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Atualizar", fontSize = 13.sp)
            }
        }

        Surface(
            color = LudikoSurface,
            shape = RoundedCornerShape(LudikoRadius.Button),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Engajamento na semana",
                        style = MaterialTheme.typography.titleMedium,
                        color = GameColors.Ink
                    )
                    Surface(
                        color = IdentidadeRoxoSuave,
                        shape = LudikoPillShape
                    ) {
                        Text(
                            text = "$clampedScore%",
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            color = IdentidadeRoxoForte,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { clampedScore / 100f },
                    color = IdentidadeRoxo,
                    trackColor = LudikoTealBorderSoft,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )

                if (insights.overallSummary.isNotBlank()) {
                    Text(
                        text = insights.overallSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GameColors.Ink,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        }

        if (insights.strengths.isNotEmpty()) {
            InsightBulletSection(
                title = "Pontos fortes",
                items = insights.strengths,
                icon = Icons.Rounded.CheckCircle,
                containerColor = IdentidadeVerdeSuave,
                accentColor = IdentidadeVerdeForte
            )
        }

        if (insights.areasForImprovement.isNotEmpty()) {
            InsightBulletSection(
                title = "Áreas para estimular",
                items = insights.areasForImprovement,
                icon = Icons.Rounded.Lightbulb,
                containerColor = IdentidadeLaranjaSuave,
                accentColor = IdentidadeLaranjaForte
            )
        }

        if (insights.skillBreakdown.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Habilidades observadas",
                    style = MaterialTheme.typography.titleMedium,
                    color = GameColors.Ink
                )
                insights.skillBreakdown.forEach { skill ->
                    SkillBreakdownItem(skill = skill)
                }
            }
        }

        if (insights.recommendedActivities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Atividades recomendadas",
                    style = MaterialTheme.typography.titleMedium,
                    color = GameColors.Ink
                )
                insights.recommendedActivities.forEach { activity ->
                    RecommendedActivityCard(activity = activity)
                }
            }
        }

        Text(
            text = "Sugestões geradas pela Cindy como apoio pedagógico com base no histórico desta semana.",
            style = MaterialTheme.typography.bodySmall,
            color = GameColors.Muted
        )
    }
}

@Composable
private fun InsightBulletSection(
    title: String,
    items: List<String>,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(LudikoRadius.Button),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GameColors.Ink
            )
            items.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(top = 2.dp).size(18.dp)
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GameColors.Ink
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillBreakdownItem(skill: SkillBreakdownDto) {
    val mastery = skill.masteryLevel.coerceIn(0, 100)
    val style = resolveTrendBadgeStyle(skill.trend)

    Surface(
        color = LudikoSurface,
        shape = RoundedCornerShape(LudikoRadius.Input),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = skill.skillName,
                    style = MaterialTheme.typography.titleSmall,
                    color = GameColors.Ink,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = style.containerColor, shape = LudikoPillShape) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.contentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "$mastery%",
                        style = MaterialTheme.typography.labelMedium,
                        color = GameColors.Ink
                    )
                }
            }
            LinearProgressIndicator(
                progress = { mastery / 100f },
                color = style.contentColor,
                trackColor = LudikoTealBorderSoft,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun RecommendedActivityCard(activity: RecommendedActivityDto) {
    Surface(
        color = LudikoSurface,
        shape = RoundedCornerShape(LudikoRadius.Input),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GameColors.Ink,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                if (activity.targetSkill.isNotBlank()) {
                    Surface(color = IdentidadeAzulSuave, shape = LudikoPillShape) {
                        Text(
                            text = activity.targetSkill,
                            style = MaterialTheme.typography.labelSmall,
                            color = IdentidadeAzulForte,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (activity.description.isNotBlank()) {
                Text(
                    text = activity.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = GameColors.Muted
                )
            }
        }
    }
}

private fun resolveTrendBadgeStyle(rawTrend: String): TrendBadgeStyle {
    val normalized = rawTrend.trim().lowercase()
    return when {
        normalized.contains("improv") ||
            normalized.contains("up") ||
            normalized.contains("evolu") ||
            normalized.contains("avanc") ||
            normalized.contains("cres") -> TrendBadgeStyle(
            label = "Em evolução",
            containerColor = IdentidadeVerdeSuave,
            contentColor = IdentidadeVerdeForte
        )
        normalized.contains("declin") ||
            normalized.contains("down") ||
            normalized.contains("attention") ||
            normalized.contains("aten") ||
            normalized.contains("refor") -> TrendBadgeStyle(
            label = "Pedindo estímulo",
            containerColor = IdentidadeLaranjaSuave,
            contentColor = IdentidadeLaranjaForte
        )
        else -> TrendBadgeStyle(
            label = "Estável",
            containerColor = IdentidadeAzulSuave,
            contentColor = IdentidadeAzulForte
        )
    }
}

private fun formatIsoDate(raw: String): String {
    val datePart = raw.trim().take(10)
    if (!datePart.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return ""
    return datePart.split("-").reversed().joinToString("/")
}

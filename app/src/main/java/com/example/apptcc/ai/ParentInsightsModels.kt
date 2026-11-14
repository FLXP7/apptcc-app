package com.example.apptcc.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.json.JSONArray
import org.json.JSONObject

@Serializable
data class ParentInsightsRequest(
    @SerialName("childId") val childId: String,
    @SerialName("progressHistory") val progressHistory: List<ProgressHistoryEntryDto>
)

@Serializable
data class ProgressHistoryEntryDto(
    @SerialName("periodStart") val periodStart: String,
    @SerialName("periodEnd") val periodEnd: String,
    @SerialName("currentWeek") val currentWeek: Boolean,
    @SerialName("weeksAgo") val weeksAgo: Int,
    @SerialName("childName") val childName: String,
    @SerialName("schoolYear") val schoolYear: String,
    @SerialName("favoriteActivity") val favoriteActivity: String? = null,
    @SerialName("totalMatches") val totalMatches: Int,
    @SerialName("completedActivities") val completedActivities: Int,
    @SerialName("activeDays") val activeDays: Int,
    @SerialName("totalPlaySeconds") val totalPlaySeconds: Long,
    @SerialName("correctAnswers") val correctAnswers: Int,
    @SerialName("errorsCount") val errorsCount: Int,
    @SerialName("accuracyPercent") val accuracyPercent: Int? = null,
    @SerialName("weeklyPoints") val weeklyPoints: Int,
    @SerialName("previousWeekMatches") val previousWeekMatches: Int? = null,
    @SerialName("previousWeekAccuracyPercent") val previousWeekAccuracyPercent: Int? = null,
    @SerialName("categoryBreakdown") val categoryBreakdown: List<CategoryProgressSnapshotDto> = emptyList(),
    @SerialName("dailyActivity") val dailyActivity: List<DailyProgressSnapshotDto> = emptyList()
)

@Serializable
data class CategoryProgressSnapshotDto(
    @SerialName("category") val category: String,
    @SerialName("correctAnswers") val correctAnswers: Int,
    @SerialName("errorsCount") val errorsCount: Int,
    @SerialName("accuracyPercent") val accuracyPercent: Int
)

@Serializable
data class DailyProgressSnapshotDto(
    @SerialName("date") val date: String,
    @SerialName("playSeconds") val playSeconds: Long,
    @SerialName("correctAnswers") val correctAnswers: Int
)

@Serializable
data class ParentInsightsResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("data") val data: ParentInsightsDataDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Serializable
data class ParentInsightsDataDto(
    @SerialName("interactionId") val interactionId: String,
    @SerialName("childId") val childId: String,
    @SerialName("insights") val insights: ParentInsightsDto,
    @SerialName("generatedAt") val generatedAt: String
)

@Serializable
data class ParentInsightsDto(
    @SerialName("overallSummary") val overallSummary: String = "",
    @SerialName("engagementScore") val engagementScore: Int = 0,
    @SerialName("strengths") val strengths: List<String> = emptyList(),
    @SerialName("areasForImprovement") val areasForImprovement: List<String> = emptyList(),
    @SerialName("recommendedActivities") val recommendedActivities: List<RecommendedActivityDto> = emptyList(),
    @SerialName("skillBreakdown") val skillBreakdown: List<SkillBreakdownDto> = emptyList()
)

@Serializable
data class RecommendedActivityDto(
    @SerialName("title") val title: String = "",
    @SerialName("targetSkill") val targetSkill: String = "",
    @SerialName("description") val description: String = ""
)

@Serializable
data class SkillBreakdownDto(
    @SerialName("skillName") val skillName: String = "",
    @SerialName("masteryLevel") val masteryLevel: Int = 0,
    @SerialName("trend") val trend: String = ""
)

data class WeeklyPanelSnapshot(
    val periodStart: String,
    val periodEnd: String,
    val currentWeek: Boolean,
    val totalMatches: Int,
    val completedActivities: Int,
    val activeDays: Int,
    val totalPlaySeconds: Long,
    val correctAnswers: Int,
    val errorsCount: Int,
    val accuracyPercent: Int?,
    val weeklyPoints: Int,
    val favoriteActivity: String? = null,
    val previousWeekMatches: Int? = null,
    val previousWeekAccuracyPercent: Int? = null,
    val categories: List<CategoryProgressSnapshotDto> = emptyList(),
    val days: List<DailyProgressSnapshotDto> = emptyList()
)

fun buildParentInsightsRequest(
    childId: String,
    childName: String,
    schoolYear: String,
    weeksAgo: Int,
    snapshot: WeeklyPanelSnapshot
): ParentInsightsRequest {
    val entry = ProgressHistoryEntryDto(
        periodStart = snapshot.periodStart,
        periodEnd = snapshot.periodEnd,
        currentWeek = snapshot.currentWeek,
        weeksAgo = weeksAgo.coerceAtLeast(0),
        childName = childName.ifBlank { "Criança" },
        schoolYear = schoolYear,
        favoriteActivity = snapshot.favoriteActivity,
        totalMatches = snapshot.totalMatches.coerceAtLeast(0),
        completedActivities = snapshot.completedActivities.coerceAtLeast(0),
        activeDays = snapshot.activeDays.coerceAtLeast(0),
        totalPlaySeconds = snapshot.totalPlaySeconds.coerceAtLeast(0),
        correctAnswers = snapshot.correctAnswers.coerceAtLeast(0),
        errorsCount = snapshot.errorsCount.coerceAtLeast(0),
        accuracyPercent = snapshot.accuracyPercent,
        weeklyPoints = snapshot.weeklyPoints.coerceAtLeast(0),
        previousWeekMatches = snapshot.previousWeekMatches,
        previousWeekAccuracyPercent = snapshot.previousWeekAccuracyPercent,
        categoryBreakdown = snapshot.categories,
        dailyActivity = snapshot.days
    )
    return ParentInsightsRequest(
        childId = childId,
        progressHistory = listOf(entry)
    )
}

fun JSONObject.toWeeklyPanelSnapshot(): WeeklyPanelSnapshot {
    val categories = mapJsonObjects(optJSONArray("progresso")) { item ->
        val correct = item.optInt("acertos").coerceAtLeast(0)
        val errors = item.optInt("erros").coerceAtLeast(0)
        val total = correct + errors
        CategoryProgressSnapshotDto(
            category = item.optString("titulo_categoria", "Atividades"),
            correctAnswers = correct,
            errorsCount = errors,
            accuracyPercent = if (total > 0) ((correct * 100.0) / total).toInt().coerceIn(0, 100) else 0
        )
    }

    val days = mapJsonObjects(optJSONArray("dias")) { day ->
        DailyProgressSnapshotDto(
            date = day.optString("data"),
            playSeconds = day.optLong("segundos").coerceAtLeast(0L),
            correctAnswers = day.optInt("acertos").coerceAtLeast(0)
        )
    }

    val comparison = optJSONObject("comparacao")
    val favorite = optJSONObject("favorito")?.optString("nome")?.takeIf { it.isNotBlank() }

    return WeeklyPanelSnapshot(
        periodStart = optString("inicio"),
        periodEnd = optString("fim"),
        currentWeek = optBoolean("semana_atual"),
        totalMatches = optInt("partidas"),
        completedActivities = optInt("concluidas"),
        activeDays = optInt("dias_ativos"),
        totalPlaySeconds = optLong("segundos"),
        correctAnswers = optInt("acertos"),
        errorsCount = optInt("erros"),
        accuracyPercent = if (isNull("aproveitamento")) null else optInt("aproveitamento"),
        weeklyPoints = optInt("pontos_semana", optInt("pontos")),
        favoriteActivity = favorite,
        previousWeekMatches = comparison?.optInt("partidas_anterior"),
        previousWeekAccuracyPercent = if (comparison == null || comparison.isNull("aproveitamento_anterior")) {
            null
        } else {
            comparison.optInt("aproveitamento_anterior")
        },
        categories = categories,
        days = days
    )
}

private inline fun <T> mapJsonObjects(array: JSONArray?, mapper: (JSONObject) -> T): List<T> {
    if (array == null || array.length() == 0) return emptyList()
    return (0 until array.length()).map { index -> mapper(array.getJSONObject(index)) }
}

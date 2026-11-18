package com.example.apptcc.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EducationalFeedbackRequest(
    @SerialName("childId") val childId: String,
    @SerialName("activityData") val activityData: ActivityDataDto,
    @SerialName("customSystemInstruction") val customSystemInstruction: String? = null,
    @SerialName("cachedAudioHashes") val cachedAudioHashes: List<String> = emptyList()
)

@Serializable
data class CindyTipRequest(
    @SerialName("childId") val childId: String,
    @SerialName("childName") val childName: String,
    @SerialName("schoolYear") val schoolYear: String,
    @SerialName("points") val points: Int = 0,
    @SerialName("focus") val focus: String? = null,
    @SerialName("cachedAudioHashes") val cachedAudioHashes: List<String> = emptyList()
)

@Serializable
data class ActivityDataDto(
    @SerialName("activityType") val activityType: String,
    @SerialName("score") val score: Int,
    @SerialName("maxScore") val maxScore: Int,
    @SerialName("errorsCount") val errorsCount: Int = 0,
    @SerialName("timeSpentSeconds") val timeSpentSeconds: Int = 0
)

@Serializable
data class EducationalFeedbackResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("data") val data: EducationalFeedbackDataDto? = null,
    @SerialName("audioHash") val audioHash: String? = null,
    @SerialName("fromAudioCache") val fromAudioCache: Boolean = false,
    @SerialName("clientCacheHit") val clientCacheHit: Boolean = false,
    @SerialName("audioBase64") val audioBase64: String? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Serializable
data class EducationalFeedbackDataDto(
    @SerialName("interactionId") val interactionId: String,
    @SerialName("childId") val childId: String,
    @SerialName("feedback") val feedback: EducationalFeedbackContentDto,
    @SerialName("audioHash") val audioHash: String? = null,
    @SerialName("fromAudioCache") val fromAudioCache: Boolean = false,
    @SerialName("clientCacheHit") val clientCacheHit: Boolean = false,
    @SerialName("audioBase64") val audioBase64: String? = null,
    @SerialName("generatedAt") val generatedAt: String
)

@Serializable
data class EducationalFeedbackContentDto(
    @SerialName("cindyMessage") val cindyMessage: String = "",
    @SerialName("encouragementBadge") val encouragementBadge: String = "",
    @SerialName("nextStepTip") val nextStepTip: String = "",
    @SerialName("emotionState") val emotionState: String = "HAPPY",
    @SerialName("starsEarned") val starsEarned: Int = 3,
    @SerialName("audioHash") val audioHash: String? = null,
    @SerialName("fromAudioCache") val fromAudioCache: Boolean = false,
    @SerialName("clientCacheHit") val clientCacheHit: Boolean = false,
    @SerialName("audioBase64") val audioBase64: String? = null
)

@Serializable
data class CachedAudioPayloadDto(
    @SerialName("audioHash") val audioHash: String = "",
    @SerialName("audioBase64") val audioBase64: String? = null
)

@Serializable
data class CachedAudioRecoveryResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("audioHash") val audioHash: String? = null,
    @SerialName("audioBase64") val audioBase64: String? = null,
    @SerialName("data") val data: CachedAudioPayloadDto? = null,
    @SerialName("error") val error: AiApiErrorDto? = null
)

@Serializable
data class AiApiErrorDto(
    @SerialName("code") val code: String = "",
    @SerialName("message") val message: String = ""
)

enum class CindyEmotion {
    HAPPY,
    EXCITED,
    PROUD,
    THINKING,
    SUPPORTIVE,
    CELEBRATING;

    companion object {
        fun from(raw: String?): CindyEmotion {
            val normalized = raw?.trim()?.uppercase() ?: return HAPPY
            return entries.firstOrNull { it.name == normalized } ?: HAPPY
        }
    }
}

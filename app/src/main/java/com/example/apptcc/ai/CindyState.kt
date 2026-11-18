package com.example.apptcc.ai

import android.util.Log

enum class CindyEmotion {
    HAPPY,
    EXCITED,
    THINKING,
    NEUTRAL,
    CELEBRATING,
    PROUD,
    SUPPORTIVE;

    companion object {
        fun from(raw: String?): CindyEmotion {
            val normalized = raw?.trim()?.uppercase() ?: return NEUTRAL
            return entries.firstOrNull { it.name == normalized } ?: NEUTRAL
        }
    }
}

enum class CindyActivity {
    IDLE,
    THINKING,
    SPEAKING
}

data class CindyAnimationState(
    val emotion: CindyEmotion = CindyEmotion.NEUTRAL,
    val activity: CindyActivity = CindyActivity.IDLE
)

internal fun logCindyAnimationTransition(activity: CindyActivity, emotion: CindyEmotion) {
    runCatching {
        Log.d(
            "CindyAnimation",
            "Visual state transition: activity=${activity.name}, emotion=${emotion.name}"
        )
    }
}

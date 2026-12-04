package com.example.apptcc.ui.game

import androidx.compose.runtime.Immutable
import org.json.JSONObject

@Immutable
data class AvatarCharacter(val id: String, val name: String, val emoji: String)

@Immutable
data class AvatarColor(val hex: String, val name: String)

@Immutable
data class ChildAvatar(val character: String = "astronauta", val color: String = "#CEB1DE") {
    val characterOption get() = characters.firstOrNull { it.id == character } ?: characters.first()
    companion object {
        val characters = listOf(
            AvatarCharacter("astronauta", "Astronauta", "🧑‍🚀"),
            AvatarCharacter("robo", "Robô", "🤖"),
            AvatarCharacter("gato", "Gato", "🐱"),
            AvatarCharacter("leao", "Leão", "🦁"),
            AvatarCharacter("raposa", "Raposa", "🦊"),
            AvatarCharacter("panda", "Panda", "🐼")
        )
        val colors = listOf(
            AvatarColor("#CEB1DE", "Roxo"),
            AvatarColor("#BEE3F8", "Azul"),
            AvatarColor("#CBE6B4", "Verde"),
            AvatarColor("#FBCFE8", "Rosa"),
            AvatarColor("#FFE6A7", "Amarelo"),
            AvatarColor("#FFD0B5", "Laranja")
        )
        fun fromJson(value: JSONObject?): ChildAvatar = ChildAvatar(
            value?.optString("personagem")?.takeIf { id -> characters.any { it.id == id } } ?: "astronauta",
            value?.optString("cor_tema")?.uppercase()?.takeIf { hex -> colors.any { it.hex == hex } } ?: "#CEB1DE"
        )
    }
}

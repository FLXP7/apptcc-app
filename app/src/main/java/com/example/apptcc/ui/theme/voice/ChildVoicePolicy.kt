package com.example.apptcc.ui.voice

/** Shared, testable decisions; Android and web games keep the same narrator. */
internal object ChildVoicePolicy {
    const val RATE = .88f
    const val PITCH = 1.10f
    const val SENTENCE_PAUSE_MS = 180L

    data class Candidate(val name: String, val language: String, val country: String,
        val quality: Int, val latency: Int, val needsNetwork: Boolean, val installed: Boolean)

    fun choose(voices: List<Candidate>): Candidate? = voices
        .filter { it.language.equals("pt", true) && !it.needsNetwork && it.installed }
        .sortedWith(compareByDescending<Candidate> { it.country.equals("BR", true) }
            .thenByDescending { it.quality }.thenBy { it.latency }.thenBy { it.name })
        .firstOrNull()

    // Keep deliberately slow letter/syllable instructions, cap fast legacy games.
    fun rate(requested: Double): Float = if (requested.isFinite()) requested.toFloat().coerceIn(.78f, RATE) else RATE

    fun chunks(text: String): List<String> {
        val normalized = text.replace(Regex("[\\p{Cntrl}\\s]+"), " ").trim()
        if (normalized.isEmpty()) return emptyList()
        val chunks = mutableListOf<String>()
        normalized.split(Regex("(?<=[.!?;])\\s+")).forEach { sentence ->
            var remaining = sentence
            while (remaining.length > 220) {
                var cut = remaining.lastIndexOf(' ', 220).takeIf { it > 0 } ?: 220
                if (cut < remaining.length && remaining[cut - 1].isHighSurrogate()) cut--
                chunks += remaining.substring(0, cut).trim()
                remaining = remaining.substring(cut).trimStart()
            }
            if (remaining.isNotEmpty()) chunks += remaining
        }
        return chunks
    }
}

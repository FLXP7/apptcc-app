package com.example.apptcc

import com.example.apptcc.ui.voice.ChildVoicePolicy
import org.junit.Assert.*
import org.junit.Test

class ChildVoicePolicyTest {
    private fun voice(name: String, country: String = "BR", quality: Int = 300,
        network: Boolean = false, installed: Boolean = true, language: String = "pt") =
        ChildVoicePolicy.Candidate(name, language, country, quality, 200, network, installed)

    @Test fun prioritizesInstalledBrazilianVoiceWithoutNetwork() {
        val selected = ChildVoicePolicy.choose(listOf(voice("network", quality = 500, network = true),
            voice("not-installed", quality = 500, installed = false), voice("pt-PT", country = "PT", quality = 500),
            voice("br-standard"), voice("br-high", quality = 400)))
        assertEquals("br-high", selected?.name)
    }

    @Test fun neverFallsBackToForeignOrNetworkVoice() {
        assertNull(ChildVoicePolicy.choose(listOf(voice("english", language = "en"), voice("network", network = true))))
        assertEquals("local-portuguese", ChildVoicePolicy.choose(listOf(voice("local-portuguese", country = "PT")))?.name)
    }

    @Test fun preservesInstructionAndSplitsLongSentencesWithoutLosingWords() {
        val text = "Olá, Bia! Escolha a letra M. " + List(110) { "matemática" }.joinToString(" ")
        val chunks = ChildVoicePolicy.chunks(text)
        assertEquals(text, chunks.joinToString(" "))
        assertTrue(chunks.all { it.length <= 220 })
        assertEquals("Olá, Bia!", chunks.first())
        assertTrue(ChildVoicePolicy.chunks(" \n\t ").isEmpty())
    }

    @Test fun capsFastVoicesAndRetainsSlowSyllableReading() {
        assertEquals(.88f, ChildVoicePolicy.rate(1.5), .001f)
        assertEquals(.80f, ChildVoicePolicy.rate(.8), .001f)
        assertEquals(.78f, ChildVoicePolicy.rate(-1.0), .001f)
        assertEquals(.88f, ChildVoicePolicy.rate(Double.NaN), .001f)
    }
}

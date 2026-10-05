package com.example.apptcc

import androidx.compose.ui.text.AnnotatedString
import com.example.apptcc.ui.theme.*
import com.example.apptcc.ui.game.birthDateIso
import org.junit.Assert.*
import org.junit.Test

class RegistrationMasksTest {
    @Test fun formatsDigitsAndAcceptsPastedSeparators() {
        val cpf = registrationDigits("529.982.247-25", 11)
        assertEquals("52998224725", cpf)
        assertEquals("529.982.247-25", RegistrationCpfMask.filter(AnnotatedString(cpf)).text.text)
        val date = registrationDigits("29/02/2020", 8)
        assertEquals("29/02/2020", RegistrationDateMask.filter(AnnotatedString(date)).text.text)
        assertEquals("2020-02-29", birthDateIso(date))
        assertNull(birthDateIso("29022021"))
        assertEquals("12345678", registrationDigits("a123456789", 8))
    }

    @Test fun cursorMappingsStayValidDuringTypingAndDeletion() {
        listOf(RegistrationCpfMask to "52998224725", RegistrationDateMask to "29022020").forEach { (mask, input) ->
            for (length in 0..input.length) {
                val result = mask.filter(AnnotatedString(input.take(length)))
                val mapping = result.offsetMapping
                for (offset in 0..length) {
                    val display = mapping.originalToTransformed(offset)
                    assertTrue(display in 0..result.text.length)
                    assertEquals(offset, mapping.transformedToOriginal(display))
                }
                for (offset in 0..result.text.length) assertTrue(mapping.transformedToOriginal(offset) in 0..length)
                assertFalse(result.text.text.endsWith('.'))
                assertFalse(result.text.text.endsWith('/'))
                assertFalse(result.text.text.endsWith('-'))
            }
        }
    }
}

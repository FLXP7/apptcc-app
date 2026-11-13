package com.example.apptcc

import com.example.apptcc.ui.theme.validCpf
import com.example.apptcc.ui.theme.validPassword
import com.example.apptcc.ui.theme.validRecoveryCode
import com.example.apptcc.ui.game.birthDateIso
import org.junit.Assert.*
import org.junit.Test

class RegistrationValidationTest {
    @Test fun cpfChecksBothDigitsAndRejectsOldNineDigitInput() {
        assertTrue(validCpf("52998224725"))
        listOf("52998224724", "52998224735", "11111111111", "123456789", "").forEach { assertFalse(validCpf(it)) }
    }
    @Test fun passwordAcceptsPhrasesAndRespectsBcryptByteLimit() {
        assertTrue(validPassword("uma frase longa para lembrar"))
        assertTrue(validPassword("á".repeat(36)))
        assertFalse(validPassword("á".repeat(37)))
        assertFalse(validPassword("1234567"))
        assertFalse(validPassword("        "))
    }
    @Test fun birthdayUsesBrazilianFormatAndRejectsImpossibleDates() {
        assertEquals("2020-02-29", birthDateIso("29/02/2020"))
        listOf("29/02/2021", "31/04/2020", "01/01/2999", "2020-02-29", "", "01/01/0001").forEach { assertNull(birthDateIso(it)) }
    }
    @Test fun recoveryCodeRequiresExactlySixDigits() {
        assertTrue(validRecoveryCode("123456"))
        assertTrue(validRecoveryCode(" 049281 "))
        listOf("", "12345", "1234567", "12a456", "abcdef").forEach { assertFalse(validRecoveryCode(it)) }
    }
}


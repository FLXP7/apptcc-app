package com.example.apptcc

import com.example.apptcc.ui.game.SchoolYears
import org.junit.Assert.*
import org.junit.Test

class SchoolYearsTest {
    @Test fun registrationAndEditingAcceptAllFiveYears() {
        assertEquals(listOf("1ano", "2ano", "3ano", "4ano", "5ano"), SchoolYears.options)
        SchoolYears.options.forEach { SchoolYears.requireSupported(it) }
        assertEquals("5º ano", SchoolYears.label("5ano"))
    }

    @Test fun unsupportedOrRestoredLegacyValuesRequireAnExplicitCorrection() {
        listOf("", "infantil", "0ano", "6ano", "7ano", "8ano", "9ano", "10ano").forEach { year ->
            assertFalse(SchoolYears.supports(year))
            assertEquals("Série a atualizar", SchoolYears.label(year))
            assertThrows(IllegalArgumentException::class.java) { SchoolYears.requireSupported(year) }
        }
    }
}

package com.example.apptcc

import com.example.apptcc.ui.parents.validParentPin
import com.example.apptcc.ui.parents.formatPlayTime
import org.junit.Assert.*
import org.junit.Test

class ParentPinTest {
    @Test fun pinRequiresExactlyFourAsciiDigitsAndPreservesLeadingZeros() {
        listOf("0123", "0007", "9876").forEach { assertTrue(validParentPin(it)) }
        listOf("", "123", "12345", "12a4", "１２３４", " 1234").forEach { assertFalse(validParentPin(it)) }
    }
    @Test fun weeklyTimeShowsSecondsMinutesAndHours() {
        assertEquals("0 s", formatPlayTime(0))
        assertEquals("45 s", formatPlayTime(45))
        assertEquals("3 min", formatPlayTime(180))
        assertEquals("1 h 5 min", formatPlayTime(3900))
    }
}

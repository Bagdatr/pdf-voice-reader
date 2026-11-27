package com.pdfvoicereader.app.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerLabelTest {
    @Test fun labelsRemainingTime() {
        assertEquals("Off", SleepTimerLabel.remaining(0))
        assertEquals("Off", SleepTimerLabel.remaining(-1))
        assertEquals("Less than 1 min left", SleepTimerLabel.remaining(59999))
        assertEquals("1 min left", SleepTimerLabel.remaining(60000))
        assertEquals("2 min left", SleepTimerLabel.remaining(61000))
        assertEquals("15 min left", SleepTimerLabel.remaining(900000))
    }

    @Test fun optionsAreExpected() {
        assertEquals(listOf(15, 30, 60), SleepTimerOptions.minutes)
    }
}

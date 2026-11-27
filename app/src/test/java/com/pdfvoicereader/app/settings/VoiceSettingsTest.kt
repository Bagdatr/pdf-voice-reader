package com.pdfvoicereader.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSettingsTest {
    @Test fun filtersSortsAndLabelsVoices() {
        val result = VoiceOptions.build(listOf(
            VoiceInfo("z male", "en-GB", true, 300),
            VoiceInfo("a female", "en-US", true, 400),
            VoiceInfo("b male", "en-US", true, 400),
            VoiceInfo("neutral", "en-US", true, 200),
            VoiceInfo("network female", "en-US", false, 900),
            VoiceInfo("french", "fr-FR", true, 900)
        ), "en-US")
        assertEquals(listOf("a female", "b male", "neutral", "z male"), result.map { it.name })
        assertTrue(result[0].label.contains("female"))
        assertTrue(result[1].label.contains("male"))
        assertTrue(!result[2].label.contains("male"))
    }

    @Test fun emptyInputIsEmpty() = assertTrue(VoiceOptions.build(emptyList(), "en-US").isEmpty())

    @Test fun speedClampsAndRounds() {
        assertEquals(0.5f, SpeedRange.clamp(0f))
        assertEquals(2.0f, SpeedRange.clamp(3f))
        assertEquals(1.3f, SpeedRange.clamp(1.26f))
    }
}

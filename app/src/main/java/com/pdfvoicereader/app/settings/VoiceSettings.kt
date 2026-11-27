package com.pdfvoicereader.app.settings

data class VoiceInfo(val name: String, val localeTag: String, val offline: Boolean, val quality: Int)

data class VoiceOption(val name: String, val label: String)

object VoiceOptions {
    fun build(voices: List<VoiceInfo>, languageTag: String): List<VoiceOption> {
        val language = languageTag.substringBefore('-').substringBefore('_')
        return voices.filter { it.offline && it.localeTag.substringBefore('-').substringBefore('_') == language }
            .sortedWith(compareByDescending<VoiceInfo> { it.quality }.thenBy { it.name })
            .mapIndexed { index, voice ->
                val locale = voice.localeTag.substringBefore('-').replaceFirstChar { it.uppercase() }
                val gender = when {
                    voice.name.contains("female", true) -> " - female"
                    voice.name.contains("male", true) -> " - male"
                    else -> ""
                }
                VoiceOption(voice.name, "$locale voice ${index + 1}$gender")
            }
    }
}

object SpeedRange {
    const val MIN = 0.5f
    const val MAX = 2.0f
    const val STEP = 0.1f
    const val DEFAULT = 1.0f

    fun clamp(value: Float): Float = Math.round(value.coerceIn(MIN, MAX) * 10f) / 10f
}

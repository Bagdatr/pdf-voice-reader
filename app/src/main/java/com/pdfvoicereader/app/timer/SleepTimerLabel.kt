package com.pdfvoicereader.app.timer

object SleepTimerLabel {
    fun remaining(ms: Long): String {
        if (ms <= 0) return "Off"
        if (ms < 60000) return "Less than 1 min left"
        return "${(ms + 59999) / 60000} min left"
    }
}

object SleepTimerOptions {
    val minutes = listOf(15, 30, 60)
}

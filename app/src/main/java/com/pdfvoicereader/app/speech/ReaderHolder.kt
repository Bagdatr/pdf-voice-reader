package com.pdfvoicereader.app.speech

import android.content.Context
import com.pdfvoicereader.app.text.Chunk

data class LoadedDocument(
    val uri: String,
    val name: String,
    val pages: Int,
    val characters: Int,
    val chunks: List<Chunk>,
    val complete: Boolean,
    val extractionMs: Long
)

object ReaderHolder {
    @Volatile
    var title: String = "PDF Voice Reader"

    @Volatile
    var document: LoadedDocument? = null

    private var sharedEngine: SpeechEngine? = null

    @Synchronized
    fun engine(context: Context): SpeechEngine {
        return sharedEngine ?: SpeechEngine(context.applicationContext).also { sharedEngine = it }
    }

    @Synchronized
    fun shutdown() {
        sharedEngine?.shutdown()
        sharedEngine = null
    }
}

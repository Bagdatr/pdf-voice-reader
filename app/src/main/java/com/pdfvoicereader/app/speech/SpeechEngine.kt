package com.pdfvoicereader.app.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.pdfvoicereader.app.text.Chunk
import com.pdfvoicereader.app.settings.SpeedRange
import com.pdfvoicereader.app.settings.VoiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

data class SpeechState(
    val ready: Boolean = false,
    val offlineVoice: Boolean = false,
    val currentIndex: Int = 0,
    val playing: Boolean = false,
    val ended: Boolean = false,
    val rate: Float = SpeedRange.DEFAULT,
    val voiceName: String? = null
)

class SpeechEngine(context: Context, private val onStateChanged: (Boolean, Boolean) -> Unit = { _, _ -> }) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context, this)
    private val mutableState = MutableStateFlow(SpeechState())
    val state: StateFlow<SpeechState> = mutableState
    @Volatile private var chunks = emptyList<Chunk>()
    @Volatile private var loading = false
    @Volatile private var waiting = false
    private val lock = Any()
    @Volatile private var stopped = false
    @Volatile private var resumeOffset = 0
    @Volatile private var spokenBase = 0
    @Volatile private var latestWordOffset = 0

    override fun onInit(status: Int) {
        val ready = status == TextToSpeech.SUCCESS
        if (ready) tts.language = Locale.getDefault()
        val offline = ready && tts.voices.orEmpty().any {
            it.locale.language == Locale.getDefault().language && !it.isNetworkConnectionRequired
        }
        mutableState.value = mutableState.value.copy(ready = ready, offlineVoice = offline)
        onStateChanged(ready, offline)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {
                if (stopped) return
                parseIndex(utteranceId)?.let {
                    mutableState.value = mutableState.value.copy(currentIndex = it, playing = true)
                }
            }

            override fun onRangeStart(utteranceId: String, start: Int, end: Int, frame: Int) {
                if (parseIndex(utteranceId) == mutableState.value.currentIndex) {
                    latestWordOffset = spokenBase + start
                }
            }

            override fun onDone(utteranceId: String) {
                val index = parseIndex(utteranceId) ?: return
                if (stopped || index != mutableState.value.currentIndex) return
                resumeOffset = 0
                synchronized(lock) {
                    if (index + 1 < chunks.size) {
                        speakRange(index + 1, 0)
                    } else if (loading) {
                        waiting = true
                        mutableState.value = mutableState.value.copy(currentIndex = index, playing = true, ended = false)
                    } else {
                        mutableState.value = mutableState.value.copy(currentIndex = index, playing = false, ended = true)
                    }
                }
            }

            override fun onError(utteranceId: String) {
                mutableState.value = mutableState.value.copy(playing = false)
            }
        })
    }

    fun load(newChunks: List<Chunk>) {
        stop()
        chunks = newChunks
        waiting = false
        resumeOffset = 0
        mutableState.value = mutableState.value.copy(currentIndex = 0, ended = false)
    }

    fun restore(index: Int, offset: Int) {
        if (chunks.isEmpty()) return
        stop()
        mutableState.value = mutableState.value.copy(currentIndex = index.coerceIn(chunks.indices), ended = false)
        resumeOffset = offset
    }

    fun currentOffset(): Int = if (mutableState.value.playing) latestWordOffset else resumeOffset

    fun append(newChunks: List<Chunk>) {
        if (newChunks.isEmpty()) return
        synchronized(lock) {
            val nextIndex = chunks.size
            chunks = chunks + newChunks
            if (waiting) {
                waiting = false
                speakRange(nextIndex, 0)
            }
        }
    }

    fun setLoading(value: Boolean) {
        synchronized(lock) {
            loading = value
            // Loading ended while waiting for more text means the document is finished.
            if (!value && waiting) {
                waiting = false
                mutableState.value = mutableState.value.copy(playing = false, ended = true)
            }
        }
    }

    fun play(fromIndex: Int = mutableState.value.currentIndex) {
        if (chunks.isEmpty()) return
        val index = if (mutableState.value.ended) 0 else fromIndex.coerceIn(chunks.indices)
        val offset = if (index == mutableState.value.currentIndex) resumeOffset else 0
        speakRange(index, offset)
    }

    fun setRate(rate: Float) {
        val clamped = SpeedRange.clamp(rate)
        tts.setSpeechRate(clamped)
        mutableState.value = mutableState.value.copy(rate = clamped)
        restartIfPlaying()
    }

    fun voices(): List<VoiceInfo> = tts.voices?.map {
        VoiceInfo(it.name, it.locale.toLanguageTag(), !it.isNetworkConnectionRequired, it.quality)
    }.orEmpty()

    fun setVoice(name: String) {
        val voice = tts.voices?.firstOrNull { it.name == name } ?: return
        tts.setVoice(voice)
        mutableState.value = mutableState.value.copy(voiceName = voice.name, offlineVoice = !voice.isNetworkConnectionRequired)
        restartIfPlaying()
    }

    fun preview() {
        val wasPlaying = mutableState.value.playing
        if (wasPlaying) {
            resumeOffset = latestWordOffset
            stopped = true
        }
        tts.stop()
        tts.speak("This is how this voice sounds.", TextToSpeech.QUEUE_FLUSH, null, "preview")
        if (wasPlaying) mutableState.value = mutableState.value.copy(playing = false)
    }

    private fun restartIfPlaying() {
        if (mutableState.value.playing && chunks.isNotEmpty()) {
            val index = mutableState.value.currentIndex
            val offset = latestWordOffset
            stopped = true
            tts.stop()
            speakRange(index, offset)
        }
    }

    private fun speakRange(index: Int, offset: Int) {
        stopped = false
        val safeOffset = offset.coerceIn(0, chunks[index].text.length)
        spokenBase = safeOffset
        latestWordOffset = safeOffset
        mutableState.value = mutableState.value.copy(currentIndex = index, playing = true, ended = false)
        val suffix = chunks[index].text.substring(safeOffset)
        val id = if (safeOffset == 0) "chunk-$index" else "chunk-$index-from-$safeOffset"
        tts.speak(suffix, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun pause() {
        waiting = false
        resumeOffset = latestWordOffset
        stopped = true
        tts.stop()
        mutableState.value = mutableState.value.copy(playing = false)
    }

    fun stop() {
        waiting = false
        stopped = true
        tts.stop()
        resumeOffset = 0
        mutableState.value = mutableState.value.copy(playing = false)
    }

    fun next() = seekTo(mutableState.value.currentIndex + 1)

    fun previous() = seekTo(mutableState.value.currentIndex - 1)

    fun seekTo(index: Int) {
        if (chunks.isEmpty()) return
        val target = index.coerceIn(chunks.indices)
        val wasPlaying = mutableState.value.playing
        stopped = true
        tts.stop()
        resumeOffset = 0
        mutableState.value = mutableState.value.copy(currentIndex = target, playing = false, ended = false)
        if (wasPlaying) speakRange(target, 0)
    }

    private fun parseIndex(id: String): Int? {
        return Regex("^chunk-(\\d+)(?:-from-\\d+)?$").matchEntire(id)?.groupValues?.get(1)?.toIntOrNull()
    }

    fun shutdown() = tts.shutdown()
}

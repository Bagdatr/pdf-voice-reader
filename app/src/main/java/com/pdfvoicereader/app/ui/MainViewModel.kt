package com.pdfvoicereader.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pdfvoicereader.app.pdf.PdfTextExtractor
import com.pdfvoicereader.app.speech.ReaderHolder
import com.pdfvoicereader.app.speech.LoadedDocument
import com.pdfvoicereader.app.speech.SpeechState
import com.pdfvoicereader.app.speech.PlaybackService
import com.pdfvoicereader.app.text.Chunk
import com.pdfvoicereader.app.text.PageNavigator
import com.pdfvoicereader.app.text.SentenceChunker
import com.pdfvoicereader.app.text.TextCleaner
import com.pdfvoicereader.app.settings.SettingsStore
import com.pdfvoicereader.app.settings.SpeedRange
import com.pdfvoicereader.app.settings.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.pdfvoicereader.app.library.LibraryEntry
import com.pdfvoicereader.app.library.LibraryStore
import kotlinx.coroutines.runBlocking
import com.pdfvoicereader.app.timer.SleepTimer

data class ReaderState(
    val fileName: String? = null,
    val status: String? = null,
    val pages: Int = 0,
    val characters: Int = 0,
    val extractionMs: Long = 0,
    val chunks: List<Chunk> = emptyList(),
    val library: List<LibraryEntry> = emptyList(),
    val speech: SpeechState = SpeechState()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = ReaderHolder.engine(app)
    private val settingsStore = SettingsStore(app)
    private val libraryStore = LibraryStore(app)
    private val mutableState = MutableStateFlow(ReaderState(speech = engine.state.value))
    val state: StateFlow<ReaderState> = mutableState
    val sleepEndsAt: StateFlow<Long?> = SleepTimer.endsAt
    private var extractionJob: Job? = null
    private var generation = 0
    private var currentUri: String? = null
    private var restorePending: LibraryEntry? = null
    private var lastSavedAt = 0L
    private var lastObservedIndex = 0

    init {
        viewModelScope.launch { mutableState.value = mutableState.value.copy(library = libraryStore.load()) }
        viewModelScope.launch {
            var applied = false
            engine.state.collect {
                mutableState.value = mutableState.value.copy(speech = it)
                if (it.ready && !applied) {
                    val saved = settingsStore.settings.first()
                    engine.setRate(saved.rate)
                    saved.voiceName?.let(engine::setVoice)
                    applied = true
                }
            }
        }
        viewModelScope.launch {
            engine.state.collect {
                val previous = lastObservedIndex
                mutableState.value = mutableState.value.copy(speech = it)
                if (it.currentIndex != previous) {
                    lastObservedIndex = it.currentIndex
                    if (System.currentTimeMillis() - lastSavedAt >= 3000) savePosition()
                }
                if (!it.playing && mutableState.value.chunks.isNotEmpty()) savePosition()
            }
        }
        ReaderHolder.document?.let { document ->
            if (document.complete) applyLoadedDocument(document) else choose(Uri.parse(document.uri))
        }
    }

    fun choose(uri: Uri) {
        val loaded = ReaderHolder.document
        if (loaded != null && loaded.uri == uri.toString() && loaded.complete) {
            applyLoadedDocument(loaded)
            return
        }
        extractionJob?.cancel()
        val myGeneration = ++generation
        val newUri = uri.toString()
        // Do not save positions until the new document is loaded.
        currentUri = null
        restorePending = state.value.library.firstOrNull { it.uri == newUri }
        extractionJob = viewModelScope.launch {
            ReaderHolder.title = getFileName(uri)
            val started = System.currentTimeMillis()
            engine.load(emptyList())
            engine.setLoading(true)
            mutableState.value = ReaderState(fileName = getFileName(uri), status = "Loading page 0 of 0...", library = state.value.library, speech = state.value.speech)
            ReaderHolder.document = LoadedDocument(newUri, getFileName(uri), 0, 0, emptyList(), false, 0)
            currentUri = newUri
            var index = 0
            var characters = 0
            val error = PdfTextExtractor(getApplication<Application>().contentResolver).extractPages(
                uri,
                onTotal = { total ->
                    viewModelScope.launch {
                        if (myGeneration != generation) return@launch
                        mutableState.value = mutableState.value.copy(pages = total, status = "Loading page 0 of $total...")
                    }
                },
                onPage = { page ->
                    val cleaned = TextCleaner.clean(page.rawText)
                    val newChunks = SentenceChunker.chunk(cleaned, page.number, index)
                    index += newChunks.size
                    characters += cleaned.length
                    viewModelScope.launch {
                        if (myGeneration != generation) return@launch
                        val updated = state.value.chunks + newChunks
                        mutableState.value = mutableState.value.copy(status = "Loading page ${page.number} of ${state.value.pages}...", characters = characters, chunks = updated)
                        ReaderHolder.document = LoadedDocument(newUri, getFileName(uri), state.value.pages, characters, updated, false, 0)
                        engine.append(newChunks)
                        restorePending?.let { saved ->
                            if (updated.size > saved.chunkIndex) {
                                engine.restore(saved.chunkIndex, saved.charOffset)
                                restorePending = null
                            }
                        }
                    }
                }
            )
            engine.setLoading(false)
            if (error != null) {
                mutableState.value = mutableState.value.copy(status = if (error is kotlinx.coroutines.CancellationException) null else "Could not open this PDF")
            } else {
                if (myGeneration == generation) {
                    ReaderHolder.document = LoadedDocument(newUri, getFileName(uri), state.value.pages, characters, state.value.chunks, true, System.currentTimeMillis() - started)
                }
                mutableState.value = mutableState.value.copy(
                    status = if (index == 0) "No readable text found in this PDF" else "Ready: ${state.value.pages} pages, $index sentences",
                    extractionMs = System.currentTimeMillis() - started
                )
            }
        }
    }

    private fun applyLoadedDocument(document: LoadedDocument) {
        currentUri = document.uri
        mutableState.value = mutableState.value.copy(
            fileName = document.name,
            pages = document.pages,
            characters = document.characters,
            chunks = document.chunks,
            extractionMs = document.extractionMs,
            status = "Ready: ${document.pages} pages, ${document.chunks.size} sentences"
        )
    }

    fun playPause() {
        if (mutableState.value.speech.playing) {
            engine.pause()
            viewModelScope.launch { savePosition() }
        } else {
            if (mutableState.value.chunks.isNotEmpty()) PlaybackService.start(getApplication())
            engine.play()
        }
    }

    fun setSleepTimer(minutes: Int?) {
        if (minutes == null) {
            SleepTimer.cancel()
        } else {
            SleepTimer.start(minutes) {
                engine.pause()
                viewModelScope.launch { savePosition() }
            }
        }
    }

    fun setRate(rate: Float, save: Boolean = true) {
        engine.setRate(rate)
        if (save) saveSettings()
    }

    fun voices(): List<VoiceOption> = com.pdfvoicereader.app.settings.VoiceOptions.build(engine.voices(), java.util.Locale.getDefault().toLanguageTag())

    fun setVoice(name: String) {
        engine.setVoice(name)
        saveSettings()
    }

    fun preview() = engine.preview()

    private fun saveSettings() {
        viewModelScope.launch { settingsStore.save(state.value.speech.rate, state.value.speech.voiceName) }
    }

    fun previous() = engine.previous()

    fun next() = engine.next()

    fun nextPage() = engine.seekTo(PageNavigator.nextPageStart(mutableState.value.chunks, mutableState.value.speech.currentIndex))

    fun previousPage() = engine.seekTo(PageNavigator.previousPageStart(mutableState.value.chunks, mutableState.value.speech.currentIndex))

    fun goToPage(page: Int) {
        if (page > 0) engine.seekTo(PageNavigator.firstIndexOfPage(mutableState.value.chunks, page))
    }

    fun openFromLibrary(entry: LibraryEntry) = choose(Uri.parse(entry.uri))

    private suspend fun savePosition() {
        val uri = currentUri ?: return
        val chunks = state.value.chunks
        if (chunks.isEmpty()) return
        // Keep the saved position until it has been restored.
        if (restorePending != null) return
        val index = state.value.speech.currentIndex.coerceIn(chunks.indices)
        val chunk = chunks[index]
        val entry = LibraryEntry(uri, state.value.fileName ?: "PDF", index, engine.currentOffset(), chunk.page, state.value.pages, System.currentTimeMillis())
        lastSavedAt = entry.lastOpened
        libraryStore.upsert(entry)
        mutableState.value = mutableState.value.copy(library = libraryStore.load())
    }

    private fun getFileName(uri: Uri): String {
        return getApplication<Application>().contentResolver.query(uri, arrayOf("_display_name"), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else uri.lastPathSegment ?: "PDF"
        } ?: uri.lastPathSegment ?: "PDF"
    }

    override fun onCleared() {
        runBlocking { savePosition() }
        super.onCleared()
    }
}

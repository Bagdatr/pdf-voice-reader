package com.pdfvoicereader.app.library

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LibraryStore(context: Context) {
    private val file = context.filesDir.resolve("library.json")
    private val mutex = Mutex()

    suspend fun load(): List<LibraryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock { if (file.exists()) LibraryJson.decode(file.readText()) else emptyList() }
    }

    suspend fun upsert(entry: LibraryEntry) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val entries = if (file.exists()) LibraryJson.decode(file.readText()) else emptyList()
            file.writeText(LibraryJson.encode(LibraryList.upsert(entries, entry)))
        }
    }
}

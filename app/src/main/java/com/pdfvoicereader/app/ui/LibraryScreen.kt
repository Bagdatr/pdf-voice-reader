package com.pdfvoicereader.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pdfvoicereader.app.library.LibraryEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(state: ReaderState, onChoose: () -> Unit, onVoiceSettings: () -> Unit, onNowPlaying: () -> Unit, onOpenEntry: (LibraryEntry) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("PDF Voice Reader", style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onChoose, modifier = Modifier.weight(1f)) { Text("Choose PDF") }
            Button(onClick = onVoiceSettings, modifier = Modifier.weight(1f)) { Text("Voice settings") }
        }
        if (state.chunks.isNotEmpty()) {
            Card(onClick = onNowPlaying, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Now playing", style = MaterialTheme.typography.titleMedium)
                    Text(state.fileName.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Page ${state.chunks.getOrNull(state.speech.currentIndex)?.page ?: 0} of ${state.pages}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text("Recent files", style = MaterialTheme.typography.titleLarge)
        if (state.library.isEmpty()) Text("No files yet. Tap Choose PDF.") else LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.library) { entry ->
                Card(onClick = { onOpenEntry(entry) }, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Page ${entry.page} of ${entry.totalPages}", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = if (entry.totalPages > 0) entry.page.toFloat() / entry.totalPages else 0f, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        Text(if (state.speech.ready) "Voice ready" else "Voice not available", style = MaterialTheme.typography.bodySmall)
    }
}

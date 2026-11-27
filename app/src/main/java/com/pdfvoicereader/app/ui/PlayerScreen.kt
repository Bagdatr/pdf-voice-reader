package com.pdfvoicereader.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.pdfvoicereader.app.timer.SleepTimerLabel
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlayerScreen(state: ReaderState, sleepEndsAt: Long?, onLibrary: () -> Unit, onVoiceSettings: () -> Unit, onSleep: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit, onPlayPause: () -> Unit, onPreviousPage: () -> Unit, onNextPage: () -> Unit, onGoToPage: (Int) -> Unit) {
    val current = state.chunks.getOrNull(state.speech.currentIndex)
    var pageInput by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sleepEndsAt) {
        while (sleepEndsAt != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onLibrary, modifier = Modifier.weight(1f)) { Text("Library") }
            Button(onClick = onVoiceSettings, modifier = Modifier.weight(1f)) { Text("Voice") }
            Button(onClick = onSleep, modifier = Modifier.weight(1f)) { Text("Sleep") }
        }
        Text(state.fileName.orEmpty(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Page ${current?.page ?: 0} of ${state.pages}", style = MaterialTheme.typography.titleMedium)
        sleepEndsAt?.let { Text("Sleep timer: ${SleepTimerLabel.remaining(it - now)}") }
        if (state.status != null && !state.status.startsWith("Ready:")) Text(state.status)
        Text(current?.text.orEmpty(), fontSize = 26.sp, lineHeight = 36.sp, modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(8.dp), color = MaterialTheme.colorScheme.onBackground)
        LinearProgressIndicator(progress = if (state.chunks.isNotEmpty()) (state.speech.currentIndex + 1).toFloat() / state.chunks.size else 0f, modifier = Modifier.fillMaxWidth())
        Text("Sentence ${if (state.chunks.isNotEmpty()) state.speech.currentIndex + 1 else 0} of ${state.chunks.size}", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPrevious, modifier = Modifier.weight(1.2f).fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("Previous", maxLines = 1, softWrap = false, fontSize = 16.sp) }
            Button(onClick = onPlayPause, modifier = Modifier.weight(2f).fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text(if (state.speech.playing) "Pause" else "Play", fontSize = 24.sp) }
            Button(onClick = onNext, modifier = Modifier.weight(1.2f).fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) { Text("Next", maxLines = 1, softWrap = false, fontSize = 16.sp) }
        }
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPreviousPage, modifier = Modifier.weight(1f).fillMaxSize()) { Text("Prev page") }
            Button(onClick = onNextPage, modifier = Modifier.weight(1f).fillMaxSize()) { Text("Next page") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = pageInput, onValueChange = { pageInput = it }, label = { Text("Page") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = { pageInput.toIntOrNull()?.let(onGoToPage) }) { Text("Go") }
        }
        Text("Extraction ${state.extractionMs} ms · ${state.pages} pages · ${state.characters} characters", style = MaterialTheme.typography.bodySmall)
    }
}

package com.pdfvoicereader.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pdfvoicereader.app.settings.SpeedRange

@Composable
fun VoiceSettingsDialog(state: ReaderState, vm: MainViewModel, onClose: () -> Unit) {
    var selectedRate by remember(state.speech.rate) { mutableStateOf(state.speech.rate) }
    AlertDialog(onDismissRequest = onClose, title = { Text("Voice settings") }, text = {
        Column {
            Text("Speed: ${"%.1f".format(selectedRate)}x")
            Slider(value = selectedRate, onValueChange = { selectedRate = it }, onValueChangeFinished = { vm.setRate(selectedRate) }, valueRange = SpeedRange.MIN..SpeedRange.MAX, steps = 14)
            val voices = vm.voices()
            if (voices.isEmpty()) Text("No offline voices found for this language. Install one in Android text-to-speech settings.") else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(voices) { voice ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        RadioButton(selected = state.speech.voiceName == voice.name, onClick = { vm.setVoice(voice.name) })
                        Text(voice.label, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }, confirmButton = { Button(onClick = vm::preview) { Text("Preview") } }, dismissButton = { Button(onClick = onClose) { Text("Close") } })
}

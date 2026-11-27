package com.pdfvoicereader.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pdfvoicereader.app.timer.SleepTimerOptions

@Composable
fun SleepTimerDialog(activeMinutes: Int?, onSelect: (Int?) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Sleep timer") },
        text = {
            androidx.compose.foundation.layout.Column {
                val options = listOf(null) + SleepTimerOptions.minutes
                options.forEach { minutes ->
                    Row(Modifier.fillMaxWidth().clickable { onSelect(minutes) }.padding(vertical = 4.dp)) {
                        RadioButton(selected = activeMinutes == minutes, onClick = { onSelect(minutes) })
                        Text(if (minutes == null) "Off" else "$minutes minutes", Modifier.padding(start = 8.dp, top = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}

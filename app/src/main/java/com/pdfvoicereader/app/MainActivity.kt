package com.pdfvoicereader.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.activity.viewModels
import com.pdfvoicereader.app.pdf.PdfTextExtractor
import com.pdfvoicereader.app.ui.LibraryScreen
import com.pdfvoicereader.app.ui.MainViewModel
import com.pdfvoicereader.app.ui.PlayerScreen
import com.pdfvoicereader.app.ui.PdfReaderTheme
import com.pdfvoicereader.app.ui.VoiceSettingsDialog
import com.pdfvoicereader.app.ui.SleepTimerDialog
import com.pdfvoicereader.app.ui.SharedPdf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val showLibraryState = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PdfTextExtractor.init(this)
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            var showLibrary by showLibraryState
            var initialStateHandled by remember { mutableStateOf(false) }
            var showVoiceSettings by remember { mutableStateOf(false) }
            var showSleepTimer by remember { mutableStateOf(false) }
            var notificationRequested by remember { mutableStateOf(false) }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                uri?.let {
                    try {
                        contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (error: Exception) {
                    }
                    vm.choose(it)
                    showLibrary = false
                }
            }
            val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(state.chunks.isNotEmpty()) {
                if (!initialStateHandled && state.chunks.isNotEmpty()) {
                    showLibrary = false
                    initialStateHandled = true
                }
            }
            BackHandler(enabled = !showLibrary) { showLibrary = true }
            PdfReaderTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (showLibrary) {
                        LibraryScreen(state, { picker.launch(arrayOf("application/pdf")) }, { showVoiceSettings = true }, { showLibrary = false }) { entry ->
                            vm.openFromLibrary(entry)
                            showLibrary = false
                        }
                    } else {
                        PlayerScreen(state, vm.sleepEndsAt.collectAsStateWithLifecycle().value, { showLibrary = true }, { showVoiceSettings = true }, { showSleepTimer = true }, vm::previous, vm::next, {
                            if (Build.VERSION.SDK_INT >= 33 && !notificationRequested) {
                                notificationRequested = true
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            vm.playPause()
                        }, vm::previousPage, vm::nextPage, vm::goToPage)
                    }
                    if (showVoiceSettings) VoiceSettingsDialog(state, vm) { showVoiceSettings = false }
                    if (showSleepTimer) SleepTimerDialog(vm.sleepEndsAt.collectAsStateWithLifecycle().value?.let { endsAt ->
                        listOf(15, 30, 60).minByOrNull { kotlin.math.abs(endsAt - System.currentTimeMillis() - it * 60000L) }
                    }, { vm.setSleepTimer(it); showSleepTimer = false }) { showSleepTimer = false }
                }
            }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val uri = SharedPdf.uriFrom(intent) ?: return
        intent?.action = null
        lifecycleScope.launch {
            val copiedUri = SharedPdf.copyToAppStorage(this@MainActivity, uri)
            if (copiedUri != null) {
                vm.choose(copiedUri)
                showLibraryState.value = false
            } else {
                Toast.makeText(this@MainActivity, "Could not open this PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

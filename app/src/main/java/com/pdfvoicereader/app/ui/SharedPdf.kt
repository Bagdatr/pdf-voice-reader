package com.pdfvoicereader.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object SharedPdf {
    fun uriFrom(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> if (android.os.Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            }
            else -> null
        }
    }

    suspend fun copyToAppStorage(context: Context, uri: Uri): Uri? = withContext(Dispatchers.IO) {
        try {
            val displayName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "shared.pdf"
            var name = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (!name.endsWith(".pdf", ignoreCase = true)) name += ".pdf"
            val folder = File(context.filesDir, "shared")
            folder.mkdirs()
            val file = File(folder, name)
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            Uri.fromFile(file)
        } catch (error: Exception) {
            null
        }
    }
}

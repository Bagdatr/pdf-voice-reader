package com.pdfvoicereader.app.pdf

import android.content.ContentResolver
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class PdfPage(val number: Int, val rawText: String)
sealed class PdfExtractionResult { data class Success(val pages: List<PdfPage>): PdfExtractionResult(); data class Failure(val error: Throwable): PdfExtractionResult() }
class PdfTextExtractor(private val resolver: ContentResolver) {
    suspend fun extractPages(uri: Uri, onTotal: (Int) -> Unit, onPage: (PdfPage) -> Unit): Throwable? = withContext(Dispatchers.IO) {
        try {
            resolver.openInputStream(uri)?.use { input -> PDDocument.load(input).use { document ->
                onTotal(document.numberOfPages)
                val stripper = PDFTextStripper().apply { sortByPosition = true }
                for (page in 1..document.numberOfPages) {
                    ensureActive()
                    stripper.startPage = page
                    stripper.endPage = page
                    onPage(PdfPage(page, stripper.getText(document)))
                }
            } } ?: return@withContext IllegalStateException("Unable to open PDF")
            null
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            error
        }
    }

    suspend fun extract(uri: Uri): PdfExtractionResult = withContext(Dispatchers.IO) {
        try { resolver.openInputStream(uri)?.use { input -> PDDocument.load(input).use { document ->
            val stripper = PDFTextStripper().apply { sortByPosition = true }
            PdfExtractionResult.Success((1..document.numberOfPages).map { page -> stripper.startPage = page; stripper.endPage = page; PdfPage(page, stripper.getText(document)) })
        } } ?: PdfExtractionResult.Failure(IllegalStateException("Unable to open PDF"))
        } catch (error: Throwable) { PdfExtractionResult.Failure(error) }
    }
    companion object { fun init(context: android.content.Context) { PDFBoxResourceLoader.init(context.applicationContext) } }
}

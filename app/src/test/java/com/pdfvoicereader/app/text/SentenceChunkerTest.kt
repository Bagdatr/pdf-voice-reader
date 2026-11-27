package com.pdfvoicereader.app.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceChunkerTest {
    @Test fun emptyIsEmpty() = assertTrue(SentenceChunker.chunk("", 1).isEmpty())

    @Test fun longTextHasHardLimitAndNoLoss() {
        val text = "word ".repeat(600).trim()
        val chunks = SentenceChunker.chunk(text, 1)
        assertTrue(chunks.all { it.text.length <= 600 })
        assertEquals(text, chunks.joinToString(" "))
    }

    @Test fun mergesShortSentencesWithoutExceedingLimit() {
        val chunks = SentenceChunker.chunk("One. Two. Three.", 1)
        assertEquals(1, chunks.size)
        assertTrue(chunks.first().text.length <= 400)
    }

    @Test fun paragraphBreakIsNotMerged() {
        val chunks = SentenceChunker.chunk("One.\n\nTwo.", 1)
        assertEquals(2, chunks.size)
    }

    @Test fun mixedLongAndShortPiecesKeepOrder() {
        val text = "A short sentence. " + "long ".repeat(150) + " End."
        val chunks = SentenceChunker.chunk(text, 1)
        assertTrue(chunks.all { it.text.length <= 600 })
        assertTrue(chunks.joinToString(" ").startsWith("A short sentence."))
        assertTrue(chunks.joinToString(" ").endsWith("End."))
    }
}

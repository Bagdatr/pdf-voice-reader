package com.pdfvoicereader.app.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTest {
    private val first = LibraryEntry("a", "A", 1, 2, 3, 4, 5)
    private val second = LibraryEntry("b", "B", 2, 3, 4, 5, 6)

    @Test fun encodeDecodeRoundTrip() {
        assertEquals(listOf(first, second), LibraryJson.decode(LibraryJson.encode(listOf(first, second))))
    }

    @Test fun invalidTextIsEmpty() {
        assertEquals(emptyList<LibraryEntry>(), LibraryJson.decode(""))
        assertEquals(emptyList<LibraryEntry>(), LibraryJson.decode("not json"))
    }

    @Test fun upsertReplacesMovesAndCaps() {
        val replacement = first.copy(name = "Updated")
        val result = LibraryList.upsert(listOf(first, second), replacement, 2)
        assertEquals(listOf(replacement, second), result)
        assertEquals(2, LibraryList.upsert(result, LibraryEntry("c", "C", 0, 0, 1, 1, 7), 2).size)
    }
}

package com.pdfvoicereader.app.text

import org.junit.Assert.assertEquals
import org.junit.Test

class PageNavigatorTest {
    private val chunks = listOf(
        Chunk(1, 0, "a"),
        Chunk(1, 1, "b"),
        Chunk(3, 2, "c"),
        Chunk(3, 3, "d"),
        Chunk(5, 4, "e")
    )

    @Test fun nextAndPreviousPage() {
        assertEquals(2, PageNavigator.nextPageStart(chunks, 0))
        assertEquals(0, PageNavigator.previousPageStart(chunks, 2))
        assertEquals(4, PageNavigator.nextPageStart(chunks, 4))
    }

    @Test fun firstOfPageAndJumpPastEnd() {
        assertEquals(2, PageNavigator.firstIndexOfPage(chunks, 2))
        assertEquals(4, PageNavigator.firstIndexOfPage(chunks, 99))
    }

    @Test fun pageWithNoChunksIsSkipped() {
        assertEquals(4, PageNavigator.firstIndexOfPage(chunks, 4))
    }
}

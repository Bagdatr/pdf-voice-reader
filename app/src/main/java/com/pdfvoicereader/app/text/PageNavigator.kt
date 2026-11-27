package com.pdfvoicereader.app.text

object PageNavigator {
    fun firstIndexOfPage(chunks: List<Chunk>, page: Int): Int {
        if (chunks.isEmpty()) return 0
        return chunks.indexOfFirst { it.page >= page }.takeIf { it >= 0 } ?: chunks.lastIndex
    }

    fun nextPageStart(chunks: List<Chunk>, currentIndex: Int): Int {
        if (chunks.isEmpty()) return 0
        val index = currentIndex.coerceIn(chunks.indices)
        return chunks.indexOfFirst { it.page > chunks[index].page }.takeIf { it >= 0 } ?: chunks.lastIndex
    }

    fun previousPageStart(chunks: List<Chunk>, currentIndex: Int): Int {
        if (chunks.isEmpty()) return 0
        val index = currentIndex.coerceIn(chunks.indices)
        val page = chunks[index].page
        val firstCurrent = chunks.indexOfFirst { it.page == page }
        if (firstCurrent <= 0) return 0
        val previousPage = chunks[firstCurrent - 1].page
        return chunks.indexOfFirst { it.page == previousPage }
    }
}

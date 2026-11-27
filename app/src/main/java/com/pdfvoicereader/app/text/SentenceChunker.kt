package com.pdfvoicereader.app.text

object SentenceChunker {
    private const val TARGET_LENGTH = 150
    private const val MERGE_LIMIT = 400
    private const val HARD_LIMIT = 600

    fun chunk(cleaned: String, page: Int, startIndex: Int = 0): List<Chunk> {
        if (cleaned.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        for (paragraph in cleaned.split(Regex("\\n\\s*\\n"))) {
            val pieces = paragraph.trim().split(Regex("(?<=[.!?])\\s+"))
                .map(String::trim)
                .filter(String::isNotEmpty)
                .flatMap(::splitLongPiece)
            var current = ""
            for (piece in pieces) {
                if (current.isEmpty()) {
                    current = piece
                } else if (current.length + piece.length + 1 <= MERGE_LIMIT && current.length < TARGET_LENGTH) {
                    current += " $piece"
                } else {
                    result += current
                    current = piece
                }
            }
            if (current.isNotEmpty()) result += current
        }
        return result.filter(String::isNotEmpty).mapIndexed { index, text ->
            Chunk(page, startIndex + index, text)
        }
    }

    private fun splitLongPiece(piece: String): List<String> {
        if (piece.length <= HARD_LIMIT) return listOf(piece)
        val result = mutableListOf<String>()
        var remaining = piece
        while (remaining.length > HARD_LIMIT) {
            val space = remaining.lastIndexOf(' ', HARD_LIMIT)
            val cut = if (space > 0) space else HARD_LIMIT
            result += remaining.substring(0, cut).trim()
            remaining = remaining.substring(cut).trim()
        }
        if (remaining.isNotEmpty()) result += remaining
        return result
    }
}

package com.pdfvoicereader.app.library

import org.json.JSONArray
import org.json.JSONObject

data class LibraryEntry(
    val uri: String,
    val name: String,
    val chunkIndex: Int,
    val charOffset: Int,
    val page: Int,
    val totalPages: Int,
    val lastOpened: Long
)

object LibraryJson {
    fun encode(entries: List<LibraryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("uri", entry.uri)
                put("name", entry.name)
                put("chunkIndex", entry.chunkIndex)
                put("charOffset", entry.charOffset)
                put("page", entry.page)
                put("totalPages", entry.totalPages)
                put("lastOpened", entry.lastOpened)
            })
        }
        return array.toString()
    }

    fun decode(text: String): List<LibraryEntry> {
        if (text.isBlank()) return emptyList()
        return try {
            val array = JSONArray(text)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                LibraryEntry(
                    item.getString("uri"),
                    item.getString("name"),
                    item.getInt("chunkIndex"),
                    item.getInt("charOffset"),
                    item.getInt("page"),
                    item.getInt("totalPages"),
                    item.getLong("lastOpened")
                )
            }
        } catch (error: Exception) {
            emptyList()
        }
    }
}

object LibraryList {
    fun upsert(entries: List<LibraryEntry>, entry: LibraryEntry, max: Int = 20): List<LibraryEntry> {
        return (listOf(entry) + entries.filter { it.uri != entry.uri }).take(max)
    }
}

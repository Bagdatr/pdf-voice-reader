package com.pdfvoicereader.app.text

object TextCleaner {
    fun clean(raw: String): String {
        val fixed = raw.replace(Regex("-(?:\\r?\\n)(?=[a-z])"), "")
        val lines = fixed.lines().filterNot { it.trim().matches(Regex("\\d+")) }
        return lines.joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").trim() }
            .replace(Regex("[ \\t]*\\n[ \\t]*\\n[ \\t]*"), "\n\n")
            .replace(Regex("(?<!\\n)\\n(?!\\n)"), " ").replace(Regex(" {2,}"), " ").trim()
    }
}

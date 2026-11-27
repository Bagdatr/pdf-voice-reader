package com.pdfvoicereader.app.text

import org.junit.Assert.assertEquals
import org.junit.Test

class TextCleanerTest {
    @Test fun cleansLinesAndHyphens() { assertEquals("information well-known words", TextCleaner.clean("infor-\nmation\n12\nwell-known  words")) }
    @Test fun keepsParagraphs() { assertEquals("one two\n\nthree", TextCleaner.clean("one\ntwo\n\nthree")) }
    @Test fun keepsMidLineHyphen() { assertEquals("well-known", TextCleaner.clean("well-known")) }
}

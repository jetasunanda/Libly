package com.libly.app

import com.libly.app.annotation.HighlightPolicy
import com.libly.app.core.model.HighlightColor
import kotlin.test.Test
import kotlin.test.assertEquals

class HighlightPolicyTest {
    @Test
    fun trimsSelectedTextAndNote() {
        val highlight = HighlightPolicy().create(
            id = "highlight-1",
            bookId = "book-1",
            selectedText = " kalimat penting ",
            locator = "epubcfi(/6/2)",
            color = HighlightColor.BLUE,
            note = " catatan ",
            pageIndex = null,
            rangeStart = null,
            rangeEnd = null,
            now = 100
        )

        assertEquals("kalimat penting", highlight.text)
        assertEquals("catatan", highlight.note)
    }
}

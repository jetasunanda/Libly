package com.libly.app.annotation

import com.libly.app.core.model.HighlightColor
import com.libly.app.core.model.TextHighlight

class HighlightPolicy {
    fun create(
        id: String,
        bookId: String,
        selectedText: String,
        locator: String,
        color: HighlightColor,
        note: String,
        pageIndex: Long?,
        rangeStart: Long?,
        rangeEnd: Long?,
        now: Long
    ): TextHighlight {
        require(bookId.isNotBlank())
        require(selectedText.isNotBlank())
        require(locator.isNotBlank())
        return TextHighlight(
            id = id,
            bookId = bookId,
            color = color,
            text = selectedText.trim(),
            locator = locator,
            pageIndex = pageIndex,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            note = note.trim(),
            createdAt = now,
            updatedAt = now
        )
    }

    fun updateNote(highlight: TextHighlight, note: String, now: Long): TextHighlight = highlight.copy(
        note = note.trim(),
        updatedAt = now
    )
}

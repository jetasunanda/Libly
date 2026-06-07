package com.libly.app.repository

import com.libly.app.core.model.TextHighlight

interface HighlightRepository {
    suspend fun getHighlights(bookId: String): List<TextHighlight>

    suspend fun getHighlight(id: String): TextHighlight?

    suspend fun saveHighlight(highlight: TextHighlight)

    suspend fun updateNote(id: String, note: String, updatedAt: Long)

    suspend fun deleteHighlight(id: String)

    suspend fun deleteHighlightsByBook(bookId: String)
}

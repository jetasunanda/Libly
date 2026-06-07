package com.libly.app.repository

import com.libly.app.core.model.ReadingPosition

interface ReadingPositionRepository {
    suspend fun getPosition(bookId: String): ReadingPosition?

    suspend fun savePosition(position: ReadingPosition)

    suspend fun deletePosition(bookId: String)
}

package com.libly.app.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ReadingPosition(
    val bookId: String,
    val locator: String,
    val pageIndex: Long?,
    val progress: Double,
    val updatedAt: Long
)

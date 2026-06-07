package com.libly.app.core.model

import kotlinx.serialization.Serializable

@Serializable
data class TextHighlight(
    val id: String,
    val bookId: String,
    val color: HighlightColor,
    val text: String,
    val locator: String,
    val pageIndex: Long?,
    val rangeStart: Long?,
    val rangeEnd: Long?,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long
)

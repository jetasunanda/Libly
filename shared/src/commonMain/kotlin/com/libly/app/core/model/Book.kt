package com.libly.app.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String?,
    val fileName: String,
    val filePath: String,
    val format: EbookFormat,
    val fileSizeBytes: Long,
    val coverPath: String?,
    val status: EbookStatus,
    val riskLevel: RiskLevel,
    val riskSummary: String,
    val addedAt: Long,
    val lastOpenedAt: Long?
)

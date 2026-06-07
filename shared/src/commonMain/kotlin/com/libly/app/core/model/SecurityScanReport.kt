package com.libly.app.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SecurityFinding(
    val code: String,
    val title: String,
    val detail: String,
    val riskLevel: RiskLevel,
    val canOverride: Boolean
)

@Serializable
data class SecurityScanReport(
    val id: String,
    val bookId: String?,
    val fileHash: String,
    val riskLevel: RiskLevel,
    val summary: String,
    val findings: List<SecurityFinding>,
    val scannerName: String,
    val scannedAt: Long
)

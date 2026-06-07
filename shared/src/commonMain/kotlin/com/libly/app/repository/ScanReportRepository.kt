package com.libly.app.repository

import com.libly.app.core.model.SecurityScanReport

interface ScanReportRepository {
    suspend fun getLatestByHash(fileHash: String): SecurityScanReport?

    suspend fun saveReport(report: SecurityScanReport)
}

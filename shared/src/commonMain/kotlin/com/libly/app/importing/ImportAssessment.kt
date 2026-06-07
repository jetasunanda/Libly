package com.libly.app.importing

import com.libly.app.core.model.EbookStatus
import com.libly.app.core.model.RiskLevel
import com.libly.app.core.model.SecurityFinding

data class ImportAssessment(
    val canImport: Boolean,
    val statusAfterSave: EbookStatus,
    val riskLevel: RiskLevel,
    val summary: String,
    val findings: List<SecurityFinding>
) {
    val requiresUserConfirmation: Boolean = statusAfterSave == EbookStatus.QUARANTINED && canImport
}

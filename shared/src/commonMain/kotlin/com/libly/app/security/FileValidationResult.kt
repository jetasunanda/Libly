package com.libly.app.security

import com.libly.app.core.model.RiskLevel
import com.libly.app.core.model.SecurityFinding

data class FileValidationResult(
    val isSupportedFormat: Boolean,
    val canBeSaved: Boolean,
    val riskLevel: RiskLevel,
    val summary: String,
    val findings: List<SecurityFinding>
) {
    val isSafe: Boolean = riskLevel == RiskLevel.SAFE && findings.none { it.riskLevel != RiskLevel.SAFE }
    val needsUserDecision: Boolean = canBeSaved && !isSafe && findings.any { it.canOverride }
}

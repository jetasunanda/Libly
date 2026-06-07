package com.libly.app.importing

import com.libly.app.core.model.EbookStatus
import com.libly.app.security.EbookFileCandidate
import com.libly.app.security.EbookFileValidator
import com.libly.app.security.MalwareScanner
import com.libly.app.security.NoOpMalwareScanner
import com.libly.app.security.highestRisk

class EbookImportPolicy(
    private val validator: EbookFileValidator = EbookFileValidator(),
    private val scanner: MalwareScanner = NoOpMalwareScanner()
) {
    suspend fun assess(
        candidate: EbookFileCandidate,
        onlineScanEnabled: Boolean,
        userConsentedToUpload: Boolean
    ): ImportAssessment {
        val validation = validator.validate(candidate)
        val scanReport = when {
            !onlineScanEnabled -> null
            candidate.sha256 != null -> scanner.lookupHash(candidate.sha256) ?: scanner.scanFileWithConsent(candidate, userConsentedToUpload)
            else -> scanner.scanFileWithConsent(candidate, userConsentedToUpload)
        }
        val findings = validation.findings + scanReport.orEmptyFindings()
        val riskLevel = highestRisk(findings.map { it.riskLevel } + listOf(validation.riskLevel, scanReport?.riskLevel ?: validation.riskLevel))
        val canImport = validation.canBeSaved && findings.none { !it.canOverride }
        val status = if (riskLevel == com.libly.app.core.model.RiskLevel.SAFE) EbookStatus.AVAILABLE else EbookStatus.QUARANTINED
        val summary = when {
            !canImport -> validation.summary
            status == EbookStatus.QUARANTINED -> "Risky file detected. You can delete it or keep it quarantined."
            else -> "The file is safe and can be saved."
        }
        return ImportAssessment(
            canImport = canImport,
            statusAfterSave = status,
            riskLevel = riskLevel,
            summary = summary,
            findings = findings
        )
    }
}

private fun com.libly.app.core.model.SecurityScanReport?.orEmptyFindings() = this?.findings ?: emptyList()

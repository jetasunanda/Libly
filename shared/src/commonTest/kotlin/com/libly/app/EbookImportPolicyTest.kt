package com.libly.app

import com.libly.app.core.model.EbookStatus
import com.libly.app.core.model.RiskLevel
import com.libly.app.importing.EbookImportPolicy
import com.libly.app.security.EbookFileCandidate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EbookImportPolicyTest {
    @Test
    fun riskyButOverridableFileGoesToQuarantine() = kotlinx.coroutines.test.runTest {
        val policy = EbookImportPolicy()
        val assessment = policy.assess(
            candidate = EbookFileCandidate(
                fileName = "book.pdf",
                declaredMimeType = "text/plain",
                sizeBytes = 128,
                headerBytes = "%PDF-1.7".encodeToByteArray(),
                sha256 = "hash"
            ),
            onlineScanEnabled = false,
            userConsentedToUpload = false
        )

        assertTrue(assessment.canImport)
        assertTrue(assessment.requiresUserConfirmation)
        assertEquals(EbookStatus.QUARANTINED, assessment.statusAfterSave)
        assertEquals(RiskLevel.MEDIUM, assessment.riskLevel)
    }
}

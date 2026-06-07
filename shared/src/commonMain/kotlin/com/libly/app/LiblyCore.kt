package com.libly.app

import com.libly.app.importing.EbookImportPolicy
import com.libly.app.importing.ImportAssessment
import com.libly.app.security.EbookFileCandidate
import com.libly.app.security.EbookFileValidator
import com.libly.app.security.MalwareScanner
import com.libly.app.security.NoOpMalwareScanner

class LiblyCore(
    scanner: MalwareScanner = NoOpMalwareScanner()
) {
    private val importPolicy = EbookImportPolicy(EbookFileValidator(), scanner)

    suspend fun assessImport(
        fileName: String,
        declaredMimeType: String?,
        sizeBytes: Long,
        headerBytes: ByteArray,
        archiveEntries: List<String>,
        sha256: String?,
        onlineScanEnabled: Boolean,
        userConsentedToUpload: Boolean
    ): ImportAssessment = importPolicy.assess(
        candidate = EbookFileCandidate(
            fileName = fileName,
            declaredMimeType = declaredMimeType,
            sizeBytes = sizeBytes,
            headerBytes = headerBytes,
            archiveEntries = archiveEntries,
            sha256 = sha256
        ),
        onlineScanEnabled = onlineScanEnabled,
        userConsentedToUpload = userConsentedToUpload
    )
}

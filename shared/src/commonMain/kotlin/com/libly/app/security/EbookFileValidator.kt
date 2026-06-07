package com.libly.app.security

import com.libly.app.core.model.EbookFormat
import com.libly.app.core.model.RiskLevel
import com.libly.app.core.model.SecurityFinding

class EbookFileValidator(
    private val maxFileSizeBytes: Long = 500L * 1024L * 1024L,
    private val maxArchiveEntries: Int = 2_000,
    private val maxArchiveDepth: Int = 8
) {
    fun validate(candidate: EbookFileCandidate): FileValidationResult {
        val findings = mutableListOf<SecurityFinding>()
        val format = candidate.detectFormat()

        if (format == null) {
            findings += SecurityFinding(
                code = "unsupported_format",
                title = "Unsupported format",
                detail = "The MVP only supports PDF and EPUB.",
                riskLevel = RiskLevel.CRITICAL,
                canOverride = false
            )
            return result(false, false, findings)
        }

        if (candidate.sizeBytes <= 0L) {
            findings += SecurityFinding(
                code = "empty_file",
                title = "Empty file",
                detail = "The file does not contain readable content.",
                riskLevel = RiskLevel.CRITICAL,
                canOverride = false
            )
        }

        if (candidate.sizeBytes > maxFileSizeBytes) {
            findings += SecurityFinding(
                code = "file_too_large",
                title = "File is too large",
                detail = "The file exceeds the safe size limit of ${maxFileSizeBytes / 1024L / 1024L} MB.",
                riskLevel = RiskLevel.HIGH,
                canOverride = true
            )
        }

        when (format) {
            EbookFormat.PDF -> validatePdf(candidate, findings)
            EbookFormat.EPUB -> validateEpub(candidate, findings)
        }

        return result(true, findings.none { !it.canOverride }, findings)
    }

    private fun validatePdf(candidate: EbookFileCandidate, findings: MutableList<SecurityFinding>) {
        val startsWithPdfHeader = candidate.headerBytes.take(5).map { it.toInt().toChar() }.joinToString("") == "%PDF-"
        if (!startsWithPdfHeader) {
            findings += SecurityFinding(
                code = "invalid_pdf_header",
                title = "Invalid PDF header",
                detail = "The file has a PDF extension, but its signature does not match the PDF format.",
                riskLevel = RiskLevel.CRITICAL,
                canOverride = false
            )
        }

        if (!candidate.declaredMimeType.isNullOrBlank() && candidate.declaredMimeType != "application/pdf") {
            findings += SecurityFinding(
                code = "mime_mismatch",
                title = "MIME type mismatch",
                detail = "The PDF file was reported as ${candidate.declaredMimeType}.",
                riskLevel = RiskLevel.MEDIUM,
                canOverride = true
            )
        }
    }

    private fun validateEpub(candidate: EbookFileCandidate, findings: MutableList<SecurityFinding>) {
        val isZip = candidate.headerBytes.size >= 4 && candidate.headerBytes[0] == 0x50.toByte() && candidate.headerBytes[1] == 0x4B.toByte()
        if (!isZip) {
            findings += SecurityFinding(
                code = "invalid_epub_zip",
                title = "Invalid EPUB",
                detail = "An EPUB must be a valid ZIP archive.",
                riskLevel = RiskLevel.CRITICAL,
                canOverride = false
            )
        }

        val hasMimetype = candidate.archiveEntries.any { it == "mimetype" }
        val hasContainer = candidate.archiveEntries.any { it == "META-INF/container.xml" }
        if (candidate.archiveEntries.isEmpty() || !hasMimetype || !hasContainer) {
            findings += SecurityFinding(
                code = "invalid_epub_structure",
                title = "Incomplete EPUB structure",
                detail = "An EPUB must contain mimetype and META-INF/container.xml.",
                riskLevel = RiskLevel.CRITICAL,
                canOverride = false
            )
        }

        if (candidate.archiveEntries.size > maxArchiveEntries) {
            findings += SecurityFinding(
                code = "too_many_archive_entries",
                title = "Too many files inside EPUB",
                detail = "The number of archive entries exceeds the safe limit of $maxArchiveEntries.",
                riskLevel = RiskLevel.HIGH,
                canOverride = true
            )
        }

        val deepEntry = candidate.archiveEntries.firstOrNull { entry -> entry.split('/').count { it.isNotBlank() } > maxArchiveDepth }
        if (deepEntry != null) {
            findings += SecurityFinding(
                code = "deep_archive_path",
                title = "Suspicious EPUB folder structure",
                detail = "Entry $deepEntry has excessive folder depth.",
                riskLevel = RiskLevel.MEDIUM,
                canOverride = true
            )
        }

        val remoteResource = candidate.archiveEntries.firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
        if (remoteResource != null) {
            findings += SecurityFinding(
                code = "remote_resource",
                title = "Remote resource detected",
                detail = "The EPUB contains a remote resource reference: $remoteResource.",
                riskLevel = RiskLevel.MEDIUM,
                canOverride = true
            )
        }

        if (!candidate.declaredMimeType.isNullOrBlank() && candidate.declaredMimeType !in epubMimeTypes) {
            findings += SecurityFinding(
                code = "mime_mismatch",
                title = "MIME type mismatch",
                detail = "The EPUB file was reported as ${candidate.declaredMimeType}.",
                riskLevel = RiskLevel.MEDIUM,
                canOverride = true
            )
        }
    }

    private fun result(isSupportedFormat: Boolean, hardReject: Boolean, findings: List<SecurityFinding>): FileValidationResult {
        val riskLevel = highestRisk(findings.map { it.riskLevel })
        val canBeSaved = isSupportedFormat && hardReject
        val summary = when {
            findings.isEmpty() -> "The file passed the initial safety validation."
            findings.any { !it.canOverride } -> "The file cannot be imported because a required validation check failed."
            else -> "The file has risks and will be kept in quarantine if saved."
        }
        return FileValidationResult(
            isSupportedFormat = isSupportedFormat,
            canBeSaved = canBeSaved,
            riskLevel = riskLevel,
            summary = summary,
            findings = findings
        )
    }

    private companion object {
        val epubMimeTypes = setOf(
            "application/epub+zip",
            "application/zip",
            "application/octet-stream",
            "binary/octet-stream"
        )
    }
}

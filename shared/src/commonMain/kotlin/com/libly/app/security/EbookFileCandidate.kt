package com.libly.app.security

import com.libly.app.core.model.EbookFormat

data class EbookFileCandidate(
    val fileName: String,
    val declaredMimeType: String?,
    val sizeBytes: Long,
    val headerBytes: ByteArray,
    val archiveEntries: List<String> = emptyList(),
    val sha256: String? = null
) {
    val extension: String = fileName.substringAfterLast('.', "").lowercase()

    fun detectFormat(): EbookFormat? = when (extension) {
        "pdf" -> EbookFormat.PDF
        "epub" -> EbookFormat.EPUB
        else -> null
    }
}

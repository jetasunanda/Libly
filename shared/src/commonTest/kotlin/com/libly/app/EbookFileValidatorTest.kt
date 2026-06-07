package com.libly.app

import com.libly.app.core.model.RiskLevel
import com.libly.app.security.EbookFileCandidate
import com.libly.app.security.EbookFileValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EbookFileValidatorTest {
    private val validator = EbookFileValidator(maxFileSizeBytes = 1024 * 1024)

    @Test
    fun validPdfIsSafe() {
        val result = validator.validate(
            EbookFileCandidate(
                fileName = "book.pdf",
                declaredMimeType = "application/pdf",
                sizeBytes = 128,
                headerBytes = "%PDF-1.7".encodeToByteArray()
            )
        )

        assertTrue(result.canBeSaved)
        assertTrue(result.isSafe)
        assertEquals(RiskLevel.SAFE, result.riskLevel)
    }

    @Test
    fun pdfWithWrongMimeNeedsDecision() {
        val result = validator.validate(
            EbookFileCandidate(
                fileName = "book.pdf",
                declaredMimeType = "text/plain",
                sizeBytes = 128,
                headerBytes = "%PDF-1.7".encodeToByteArray()
            )
        )

        assertTrue(result.canBeSaved)
        assertTrue(result.needsUserDecision)
        assertEquals(RiskLevel.MEDIUM, result.riskLevel)
    }

    @Test
    fun invalidPdfCannotBeSaved() {
        val result = validator.validate(
            EbookFileCandidate(
                fileName = "book.pdf",
                declaredMimeType = "application/pdf",
                sizeBytes = 128,
                headerBytes = "hello".encodeToByteArray()
            )
        )

        assertFalse(result.canBeSaved)
        assertEquals(RiskLevel.CRITICAL, result.riskLevel)
    }

    @Test
    fun validEpubIsSafe() {
        val result = validator.validate(
            EbookFileCandidate(
                fileName = "book.epub",
                declaredMimeType = "application/epub+zip",
                sizeBytes = 256,
                headerBytes = byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte()),
                archiveEntries = listOf("mimetype", "META-INF/container.xml", "OPS/content.opf")
            )
        )

        assertTrue(result.canBeSaved)
        assertEquals(RiskLevel.SAFE, result.riskLevel)
    }
}

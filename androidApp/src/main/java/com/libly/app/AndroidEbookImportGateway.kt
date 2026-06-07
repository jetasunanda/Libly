package com.libly.app

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.libly.app.core.model.Book
import com.libly.app.core.model.EbookFormat
import com.libly.app.core.model.EbookStatus
import com.libly.app.core.model.RiskLevel
import com.libly.app.security.EbookFileCandidate
import com.libly.app.security.EbookFileValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipInputStream

sealed interface ImportUiResult {
    data class Imported(val book: Book) : ImportUiResult
    data class NeedsDecision(val stagedImport: StagedImport) : ImportUiResult
    data class Rejected(val message: String) : ImportUiResult
}

data class StagedImport(
    val id: String,
    val tempFile: File,
    val fileName: String,
    val title: String,
    val fileSizeBytes: Long,
    val candidate: EbookFileCandidate,
    val assessment: com.libly.app.importing.ImportAssessment
)

object AndroidEbookImportGateway {
    suspend fun stage(
        context: Context,
        uri: Uri,
        onlineScanEnabled: Boolean,
        userConsentedToUpload: Boolean
    ): ImportUiResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val fileName = resolver.displayName(uri) ?: "ebook"
        val extension = fileName.substringAfterLast('.', "").lowercase()
        val id = UUID.randomUUID().toString()
        val tempDir = File(context.cacheDir, "imports").apply { mkdirs() }
        val tempFile = File(tempDir, "$id.$extension")
        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input -> tempFile.outputStream().use { output -> input.copyTo(output) } } != null
        }.getOrDefault(false)
        if (!copied) return@withContext ImportUiResult.Rejected("The file could not be opened.")

        val candidate = EbookFileCandidate(
            fileName = fileName,
            declaredMimeType = resolver.getType(uri),
            sizeBytes = tempFile.length(),
            headerBytes = tempFile.readHeaderBytes(),
            archiveEntries = if (extension == "epub") tempFile.readZipEntries() else emptyList(),
            sha256 = tempFile.sha256()
        )
        val assessment = com.libly.app.importing.EbookImportPolicy(EbookFileValidator()).assess(
            candidate = candidate,
            onlineScanEnabled = onlineScanEnabled,
            userConsentedToUpload = userConsentedToUpload
        )

        if (!assessment.canImport) {
            tempFile.delete()
            return@withContext ImportUiResult.Rejected(assessment.summary)
        }

        val staged = StagedImport(
            id = id,
            tempFile = tempFile,
            fileName = fileName,
            title = fileName.substringBeforeLast('.').ifBlank { fileName },
            fileSizeBytes = tempFile.length(),
            candidate = candidate,
            assessment = assessment
        )

        if (assessment.requiresUserConfirmation) ImportUiResult.NeedsDecision(staged) else ImportUiResult.Imported(save(context, staged))
    }

    suspend fun save(context: Context, stagedImport: StagedImport): Book = withContext(Dispatchers.IO) {
        val format = stagedImport.candidate.detectFormat() ?: error("Unsupported format")
        val bookDir = publicBookDirectory(stagedImport.id).takeIf { directory -> runCatching { directory.mkdirs() || directory.exists() }.getOrDefault(false) } ?: File(context.filesDir, "ebooks/${stagedImport.id}").apply { mkdirs() }
        val preferredFile = File(bookDir, "original.${format.name.lowercase()}")
        val savedFile = runCatching {
            stagedImport.tempFile.copyTo(preferredFile, overwrite = true)
            preferredFile
        }.getOrElse {
            val fallbackDir = File(context.filesDir, "ebooks/${stagedImport.id}").apply { mkdirs() }
            stagedImport.tempFile.copyTo(File(fallbackDir, "original.${format.name.lowercase()}"), overwrite = true)
        }
        stagedImport.tempFile.delete()
        val now = System.currentTimeMillis()
        Book(
            id = stagedImport.id,
            title = stagedImport.title,
            author = null,
            fileName = stagedImport.fileName,
            filePath = savedFile.absolutePath,
            format = format,
            fileSizeBytes = stagedImport.fileSizeBytes,
            coverPath = null,
            status = stagedImport.assessment.statusAfterSave,
            riskLevel = stagedImport.assessment.riskLevel,
            riskSummary = stagedImport.assessment.summary,
            addedAt = now,
            lastOpenedAt = null
        )
    }

    suspend fun deleteBookFiles(book: Book) = withContext(Dispatchers.IO) {
        File(book.filePath).parentFile?.deleteRecursively()
    }

    suspend fun recoverPublicBooks(): List<Book> = withContext(Dispatchers.IO) {
        val root = publicBooksRoot()
        val now = System.currentTimeMillis()
        runCatching { root.listFiles().orEmpty().toList() }.getOrDefault(emptyList()).mapNotNull { directory ->
            val file = listOf(
                File(directory, "original.pdf"),
                File(directory, "original.epub")
            ).firstOrNull { it.exists() } ?: return@mapNotNull null
            val format = when (file.extension.lowercase()) {
                "pdf" -> EbookFormat.PDF
                "epub" -> EbookFormat.EPUB
                else -> return@mapNotNull null
            }
            Book(
                id = directory.name,
                title = file.nameWithoutExtension.ifBlank { directory.name },
                author = null,
                fileName = file.name,
                filePath = file.absolutePath,
                format = format,
                fileSizeBytes = file.length(),
                coverPath = null,
                status = EbookStatus.AVAILABLE,
                riskLevel = RiskLevel.UNKNOWN,
                riskSummary = "Recovered from public Libly folder after reinstall.",
                addedAt = now,
                lastOpenedAt = null
            )
        }
    }

    private fun publicBooksRoot(): File = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Libly/ebooks")

    private fun publicBookDirectory(bookId: String): File = File(publicBooksRoot(), bookId)

    private fun android.content.ContentResolver.displayName(uri: Uri): String? {
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment
    }

    private fun File.readHeaderBytes(limit: Int = 64): ByteArray = FileInputStream(this).use { input ->
        val buffer = ByteArray(limit)
        val read = input.read(buffer)
        if (read <= 0) ByteArray(0) else buffer.copyOf(read)
    }

    private fun File.readZipEntries(limit: Int = 2_500): List<String> = runCatching {
        val entries = mutableListOf<String>()
        ZipInputStream(FileInputStream(this)).use { zip ->
            while (entries.size < limit) {
                val entry = zip.nextEntry ?: break
                entries += entry.name
                zip.closeEntry()
            }
        }
        entries
    }.getOrDefault(emptyList())

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

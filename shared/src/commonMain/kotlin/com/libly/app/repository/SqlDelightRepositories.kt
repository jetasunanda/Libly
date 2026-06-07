package com.libly.app.repository

import com.libly.app.core.model.Book
import com.libly.app.core.model.EbookFormat
import com.libly.app.core.model.EbookStatus
import com.libly.app.core.model.HighlightColor
import com.libly.app.core.model.ReadingPosition
import com.libly.app.core.model.RiskLevel
import com.libly.app.core.model.SecurityFinding
import com.libly.app.core.model.SecurityScanReport
import com.libly.app.core.model.TextHighlight
import com.libly.app.database.LiblyDatabase
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SqlDelightBookRepository(private val database: LiblyDatabase) : BookRepository {
    override suspend fun getBooks(): List<Book> = database.bookQueries.selectAll().executeAsList().map {
        Book(
            id = it.id,
            title = it.title,
            author = it.author,
            fileName = it.fileName,
            filePath = it.filePath,
            format = EbookFormat.valueOf(it.format),
            fileSizeBytes = it.fileSizeBytes,
            coverPath = it.coverPath,
            status = EbookStatus.valueOf(it.status),
            riskLevel = RiskLevel.valueOf(it.riskLevel),
            riskSummary = it.riskSummary,
            addedAt = it.addedAt,
            lastOpenedAt = it.lastOpenedAt
        )
    }

    override suspend fun searchBooks(query: String): List<Book> = database.bookQueries.search(query, query).executeAsList().map {
        Book(
            id = it.id,
            title = it.title,
            author = it.author,
            fileName = it.fileName,
            filePath = it.filePath,
            format = EbookFormat.valueOf(it.format),
            fileSizeBytes = it.fileSizeBytes,
            coverPath = it.coverPath,
            status = EbookStatus.valueOf(it.status),
            riskLevel = RiskLevel.valueOf(it.riskLevel),
            riskSummary = it.riskSummary,
            addedAt = it.addedAt,
            lastOpenedAt = it.lastOpenedAt
        )
    }

    override suspend fun getBook(id: String): Book? = database.bookQueries.selectById(id).executeAsOneOrNull()?.let {
        Book(
            id = it.id,
            title = it.title,
            author = it.author,
            fileName = it.fileName,
            filePath = it.filePath,
            format = EbookFormat.valueOf(it.format),
            fileSizeBytes = it.fileSizeBytes,
            coverPath = it.coverPath,
            status = EbookStatus.valueOf(it.status),
            riskLevel = RiskLevel.valueOf(it.riskLevel),
            riskSummary = it.riskSummary,
            addedAt = it.addedAt,
            lastOpenedAt = it.lastOpenedAt
        )
    }

    override suspend fun saveBook(book: Book) {
        database.bookQueries.insertBook(
            book.id,
            book.title,
            book.author,
            book.fileName,
            book.filePath,
            book.format.name,
            book.fileSizeBytes,
            book.coverPath,
            book.status.name,
            book.riskLevel.name,
            book.riskSummary,
            book.addedAt,
            book.lastOpenedAt
        )
    }

    override suspend fun markOpened(bookId: String, openedAt: Long) {
        database.bookQueries.updateLastOpened(openedAt, bookId)
    }

    override suspend fun deleteBook(bookId: String) {
        database.bookQueries.deleteById(bookId)
    }
}

class SqlDelightReadingPositionRepository(private val database: LiblyDatabase) : ReadingPositionRepository {
    override suspend fun getPosition(bookId: String): ReadingPosition? = database.readingPositionQueries.selectPosition(bookId).executeAsOneOrNull()?.let {
        ReadingPosition(
            bookId = it.bookId,
            locator = it.locator,
            pageIndex = it.pageIndex,
            progress = it.progress,
            updatedAt = it.updatedAt
        )
    }

    override suspend fun savePosition(position: ReadingPosition) {
        database.readingPositionQueries.upsertPosition(
            position.bookId,
            position.locator,
            position.pageIndex,
            position.progress,
            position.updatedAt
        )
    }

    override suspend fun deletePosition(bookId: String) {
        database.readingPositionQueries.deletePosition(bookId)
    }
}

class SqlDelightHighlightRepository(private val database: LiblyDatabase) : HighlightRepository {
    override suspend fun getHighlights(bookId: String): List<TextHighlight> = database.highlightQueries.selectHighlightsByBook(bookId).executeAsList().map {
        TextHighlight(
            id = it.id,
            bookId = it.bookId,
            color = HighlightColor.valueOf(it.color),
            text = it.text,
            locator = it.locator,
            pageIndex = it.pageIndex,
            rangeStart = it.rangeStart,
            rangeEnd = it.rangeEnd,
            note = it.note,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt
        )
    }

    override suspend fun getHighlight(id: String): TextHighlight? = database.highlightQueries.selectHighlightById(id).executeAsOneOrNull()?.let {
        TextHighlight(
            id = it.id,
            bookId = it.bookId,
            color = HighlightColor.valueOf(it.color),
            text = it.text,
            locator = it.locator,
            pageIndex = it.pageIndex,
            rangeStart = it.rangeStart,
            rangeEnd = it.rangeEnd,
            note = it.note,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt
        )
    }

    override suspend fun saveHighlight(highlight: TextHighlight) {
        database.highlightQueries.upsertHighlight(
            highlight.id,
            highlight.bookId,
            highlight.color.name,
            highlight.text,
            highlight.locator,
            highlight.pageIndex,
            highlight.rangeStart,
            highlight.rangeEnd,
            highlight.note,
            highlight.createdAt,
            highlight.updatedAt
        )
    }

    override suspend fun updateNote(id: String, note: String, updatedAt: Long) {
        database.highlightQueries.updateNote(note, updatedAt, id)
    }

    override suspend fun deleteHighlight(id: String) {
        database.highlightQueries.deleteHighlight(id)
    }

    override suspend fun deleteHighlightsByBook(bookId: String) {
        database.highlightQueries.deleteHighlightsByBook(bookId)
    }
}

class SqlDelightScanReportRepository(
    private val database: LiblyDatabase,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : ScanReportRepository {
    override suspend fun getLatestByHash(fileHash: String): SecurityScanReport? = database.scanReportQueries.selectLatestByHash(fileHash).executeAsOneOrNull()?.let {
        SecurityScanReport(
            id = it.id,
            bookId = it.bookId,
            fileHash = it.fileHash,
            riskLevel = RiskLevel.valueOf(it.riskLevel),
            summary = it.summary,
            findings = json.decodeFromString<List<SecurityFinding>>(it.findingsJson),
            scannerName = it.scannerName,
            scannedAt = it.scannedAt
        )
    }

    override suspend fun saveReport(report: SecurityScanReport) {
        database.scanReportQueries.insertScanReport(
            report.id,
            report.bookId,
            report.fileHash,
            report.riskLevel.name,
            report.summary,
            json.encodeToString(report.findings),
            report.scannerName,
            report.scannedAt
        )
    }
}

package com.libly.app.backup

import com.libly.app.core.model.Book
import com.libly.app.core.model.ReadingPosition
import com.libly.app.core.model.TextHighlight
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LiblyBackup(
    val version: Int,
    val exportedAt: Long,
    val books: List<Book>,
    val readingPositions: List<ReadingPosition>,
    val highlights: List<TextHighlight>
)

class BackupCodec(
    private val json: Json = Json { prettyPrint = true; ignoreUnknownKeys = true }
) {
    fun encode(backup: LiblyBackup): String = json.encodeToString(backup)

    fun decode(content: String): LiblyBackup = json.decodeFromString(content)
}

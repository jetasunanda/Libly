package com.libly.app.storage

import com.libly.app.core.model.EbookFormat

class EbookStorageLayout(private val rootPath: String) {
    fun bookDirectory(bookId: String): String = "$rootPath/ebooks/$bookId"

    fun originalFilePath(bookId: String, format: EbookFormat): String = "${bookDirectory(bookId)}/original.${format.name.lowercase()}"

    fun coverPath(bookId: String): String = "${bookDirectory(bookId)}/cover.jpg"

    fun cacheDirectory(bookId: String): String = "${bookDirectory(bookId)}/cache"

    fun extractedDirectory(bookId: String): String = "${bookDirectory(bookId)}/extracted"

    fun quarantineDirectory(): String = "$rootPath/quarantine"

    fun tempDirectory(): String = "$rootPath/temp"

    fun backupDirectory(): String = "$rootPath/backups"
}

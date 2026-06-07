package com.libly.app.storage

interface EbookFileStore {
    suspend fun saveImportedFile(tempPath: String, finalPath: String)

    suspend fun deleteFile(path: String)

    suspend fun deleteDirectory(path: String)
}

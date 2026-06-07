package com.libly.app

import com.libly.app.backup.BackupCodec
import com.libly.app.backup.LiblyBackup
import kotlin.test.Test
import kotlin.test.assertEquals

class BackupCodecTest {
    @Test
    fun encodesAndDecodesBackup() {
        val backup = LiblyBackup(
            version = 1,
            exportedAt = 100,
            books = emptyList(),
            readingPositions = emptyList(),
            highlights = emptyList()
        )
        val decoded = BackupCodec().decode(BackupCodec().encode(backup))

        assertEquals(backup, decoded)
    }
}

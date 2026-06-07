package com.libly.app

import com.libly.app.core.model.ReadingPosition
import com.libly.app.reader.ReadingPositionPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadingPositionPolicyTest {
    @Test
    fun normalizesProgress() {
        val policy = ReadingPositionPolicy()
        val position = policy.normalize(
            ReadingPosition(
                bookId = "book-1",
                locator = " page:1 ",
                pageIndex = 1,
                progress = 1.5,
                updatedAt = 10
            )
        )

        assertEquals(1.0, position.progress)
        assertEquals("page:1", position.locator)
        assertTrue(policy.canRestore(position))
    }
}

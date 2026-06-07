package com.libly.app.reader

import com.libly.app.core.model.ReadingPosition
import kotlin.math.max
import kotlin.math.min

class ReadingPositionPolicy {
    fun normalize(position: ReadingPosition): ReadingPosition = position.copy(
        progress = min(1.0, max(0.0, position.progress)),
        locator = position.locator.trim()
    )

    fun canRestore(position: ReadingPosition): Boolean = position.locator.isNotBlank() || position.pageIndex != null
}

package com.libly.app.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class EbookFormat {
    PDF,
    EPUB
}

@Serializable
enum class EbookStatus {
    AVAILABLE,
    QUARANTINED
}

@Serializable
enum class RiskLevel {
    SAFE,
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
    UNKNOWN
}

@Serializable
enum class HighlightColor {
    YELLOW,
    GREEN,
    BLUE,
    PINK,
    PURPLE
}

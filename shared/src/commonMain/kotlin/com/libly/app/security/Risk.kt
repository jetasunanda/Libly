package com.libly.app.security

import com.libly.app.core.model.RiskLevel

fun highestRisk(levels: Iterable<RiskLevel>): RiskLevel = levels.maxByOrNull { it.weight } ?: RiskLevel.SAFE

val RiskLevel.weight: Int
    get() = when (this) {
        RiskLevel.SAFE -> 0
        RiskLevel.LOW -> 1
        RiskLevel.UNKNOWN -> 2
        RiskLevel.MEDIUM -> 3
        RiskLevel.HIGH -> 4
        RiskLevel.CRITICAL -> 5
    }

package com.libly.app.database

import app.cash.sqldelight.db.SqlDriver

interface LiblyDatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createLiblyDatabase(factory: LiblyDatabaseDriverFactory): LiblyDatabase = LiblyDatabase(factory.createDriver())

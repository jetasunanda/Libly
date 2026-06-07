package com.libly.app.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class IosDatabaseDriverFactory : LiblyDatabaseDriverFactory {
    override fun createDriver(): SqlDriver = NativeSqliteDriver(LiblyDatabase.Schema, "libly.db")
}

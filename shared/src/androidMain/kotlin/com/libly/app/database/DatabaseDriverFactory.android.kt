package com.libly.app.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class AndroidDatabaseDriverFactory(private val context: Context) : LiblyDatabaseDriverFactory {
    override fun createDriver(): SqlDriver = AndroidSqliteDriver(LiblyDatabase.Schema, context, "libly.db")
}

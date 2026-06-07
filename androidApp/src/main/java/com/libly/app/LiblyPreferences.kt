package com.libly.app

import android.content.Context

class LiblyPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("libly_preferences", Context.MODE_PRIVATE)

    var darkMode: Boolean
        get() = preferences.getBoolean("dark_mode", false)
        set(value) = preferences.edit().putBoolean("dark_mode", value).apply()

    var readingMode: ReadingMode
        get() = ReadingMode.valueOf(preferences.getString("reading_mode", ReadingMode.SCROLL.name) ?: ReadingMode.SCROLL.name)
        set(value) = preferences.edit().putString("reading_mode", value.name).apply()
}

enum class ReadingMode {
    SCROLL,
    PAGE
}

package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.domain.ReminderTime

// shortcut: SharedPreferences thay cho DataStore (đủ cho 2 giá trị); đổi khi cần Flow hoặc nhiều cài đặt.
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var reminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", true)
        set(v) = prefs.edit().putBoolean("reminder_enabled", v).apply()

    var paletteId: String
        get() = prefs.getString("palette_id", "blue") ?: "blue"
        set(v) = prefs.edit().putString("palette_id", v).apply()

    var fontId: String
        get() = prefs.getString("font_id", "default") ?: "default"
        set(v) = prefs.edit().putString("font_id", v).apply()

    var reminderMinutes: Int
        get() = prefs.getInt("reminder_minutes", ReminderTime.DEFAULT)
        set(v) = prefs.edit().putInt("reminder_minutes", v).apply()
}

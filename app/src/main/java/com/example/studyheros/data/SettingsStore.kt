package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.domain.LockScreenVocab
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

    // "system" | "light" | "dark", xem ThemeMode
    var themeModeId: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(v) = prefs.edit().putString("theme_mode", v).apply()

    var reminderMinutes: Int
        get() = prefs.getInt("reminder_minutes", ReminderTime.DEFAULT)
        set(v) = prefs.edit().putInt("reminder_minutes", v).apply()

    // Từ vựng trên màn hình khoá: mặc định tắt vì là thông báo luôn hiện.
    var lockVocabEnabled: Boolean
        get() = prefs.getBoolean("lock_vocab_enabled", false)
        set(v) = prefs.edit().putBoolean("lock_vocab_enabled", v).apply()

    var lockVocabMinutes: Int
        get() = prefs.getInt("lock_vocab_minutes", LockScreenVocab.DEFAULT_INTERVAL)
        set(v) = prefs.edit().putInt("lock_vocab_minutes", v).apply()

    var lockVocabLastId: Int
        get() = prefs.getInt("lock_vocab_last_id", -1)
        set(v) = prefs.edit().putInt("lock_vocab_last_id", v).apply()
}

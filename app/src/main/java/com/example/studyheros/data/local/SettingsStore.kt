package com.example.studyheros.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.ReminderTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Cài đặt của app (chung cho mọi tài khoản trên máy). */
data class Settings(
    val reminderEnabled: Boolean = true,
    val reminderMinutes: Int = ReminderTime.DEFAULT,
    val paletteId: String = "blue",
    val fontId: String = "default",
    /** "system" | "light" | "dark", xem ThemeMode. */
    val themeModeId: String = "system",
    /** Từ vựng trên màn hình khoá: mặc định tắt vì là thông báo luôn hiện. */
    val lockVocabEnabled: Boolean = false,
    val lockVocabMinutes: Int = LockScreenVocab.DEFAULT_INTERVAL,
    val lockVocabLastId: Int = -1,
    /** Đến giờ nhắc mà hôm nay chưa học thì cũng nhắc (giữ chuỗi ngày học). */
    val streakReminderEnabled: Boolean = true,
    /** Người học đã đồng ý gửi chữ câu trả lời cho Google Gemini để nhận xét. */
    val aiConsent: Boolean = false,
)

// Một DataStore cho cả app; lần đầu chép cài đặt cũ từ SharedPreferences "settings" (cùng tên khoá) rồi xoá tệp cũ.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { listOf(SharedPreferencesMigration(it, "settings")) },
)

/** Cài đặt lưu bằng Jetpack DataStore (Preferences): đọc dạng Flow, ghi bằng hàm suspend. */
class SettingsStore(context: Context) {
    private val ds = context.applicationContext.settingsDataStore

    val data: Flow<Settings> = ds.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it } // tệp hỏng: dùng mặc định
        .map(::toSettings)

    suspend fun current(): Settings = data.first()

    suspend fun setReminderEnabled(v: Boolean) = ds.edit { it[REMINDER_ENABLED] = v }
    suspend fun setReminderMinutes(v: Int) = ds.edit { it[REMINDER_MINUTES] = v }
    suspend fun setPaletteId(v: String) = ds.edit { it[PALETTE_ID] = v }
    suspend fun setFontId(v: String) = ds.edit { it[FONT_ID] = v }
    suspend fun setThemeModeId(v: String) = ds.edit { it[THEME_MODE] = v }
    suspend fun setLockVocabEnabled(v: Boolean) = ds.edit { it[LOCK_VOCAB_ENABLED] = v }
    suspend fun setLockVocabMinutes(v: Int) = ds.edit { it[LOCK_VOCAB_MINUTES] = v }
    suspend fun setLockVocabLastId(v: Int) = ds.edit { it[LOCK_VOCAB_LAST_ID] = v }
    suspend fun setStreakReminderEnabled(v: Boolean) = ds.edit { it[STREAK_REMINDER] = v }
    suspend fun setAiConsent(v: Boolean) = ds.edit { it[AI_CONSENT] = v }

    companion object {
        private val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        private val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        private val PALETTE_ID = stringPreferencesKey("palette_id")
        private val FONT_ID = stringPreferencesKey("font_id")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val LOCK_VOCAB_ENABLED = booleanPreferencesKey("lock_vocab_enabled")
        private val LOCK_VOCAB_MINUTES = intPreferencesKey("lock_vocab_minutes")
        private val LOCK_VOCAB_LAST_ID = intPreferencesKey("lock_vocab_last_id")
        private val STREAK_REMINDER = booleanPreferencesKey("streak_reminder_enabled")
        private val AI_CONSENT = booleanPreferencesKey("ai_consent")

        fun toSettings(p: Preferences): Settings {
            val d = Settings()
            return Settings(
                p[REMINDER_ENABLED] ?: d.reminderEnabled, p[REMINDER_MINUTES] ?: d.reminderMinutes,
                p[PALETTE_ID] ?: d.paletteId, p[FONT_ID] ?: d.fontId, p[THEME_MODE] ?: d.themeModeId,
                p[LOCK_VOCAB_ENABLED] ?: d.lockVocabEnabled, p[LOCK_VOCAB_MINUTES] ?: d.lockVocabMinutes, p[LOCK_VOCAB_LAST_ID] ?: d.lockVocabLastId,
                p[STREAK_REMINDER] ?: d.streakReminderEnabled,
                p[AI_CONSENT] ?: d.aiConsent,
            )
        }
    }
}

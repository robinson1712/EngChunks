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
import com.example.studyheros.domain.LockSpot
import com.example.studyheros.domain.ShownWord
import com.example.studyheros.domain.ReminderTime
import com.example.studyheros.domain.ReviewMode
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
    /** Từ vựng trên thanh thông báo: mặc định tắt vì là thông báo luôn hiện. */
    val lockVocabEnabled: Boolean = false,
    val lockVocabMinutes: Int = LockScreenVocab.DEFAULT_INTERVAL,
    /** Từ đang hiện ở từng chỗ; chỗ chưa có từ (hoặc id âm) thì không có trong map. */
    val shownWords: Map<LockSpot, ShownWord> = emptyMap(),
    /** Từ trên màn hình khoá do app gợi ý hay lấy trong các từ tự chọn. */
    val lockVocabSource: ReviewMode = ReviewMode.SMART,
    /** Bật màn hình thì hiện trang từ vựng toàn màn hình trên màn hình khoá. */
    val lockPageEnabled: Boolean = false,
    /** Đến giờ nhắc mà hôm nay chưa học thì cũng nhắc (giữ chuỗi ngày học). */
    val streakReminderEnabled: Boolean = true,
)

// Một DataStore cho cả app; lần đầu chép cài đặt cũ từ SharedPreferences "settings" (cùng tên khoá) rồi xoá tệp cũ.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { listOf(SharedPreferencesMigration(it, "settings")) },
)

/** Cài đặt lưu bằng Jetpack DataStore (Preferences): đọc dạng Flow, ghi bằng hàm suspend. */
// AI GỌI: ProfileViewModel, ReviewHomeViewModel, Appearance, LockPageService, LockScreenNotifier, ReminderWorker
// ĐỌC/GHI: tệp DataStore "settings" trên máy; không đồng bộ lên Firestore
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
    /** Ghi từ đang hiện ở [spot]; [word] = null thì xoá (chỗ đó vừa tắt). */
    suspend fun setShownWord(spot: LockSpot, word: ShownWord?) {
        ds.edit {
            if (word == null) {
                it.remove(lastIdKey(spot))
                it.remove(revealedKey(spot))
            } else {
                it[lastIdKey(spot)] = word.id
                it[revealedKey(spot)] = word.revealed
            }
        }
    }
    suspend fun setLockVocabSource(v: ReviewMode) = ds.edit { it[LOCK_VOCAB_SOURCE] = v.name }
    suspend fun setLockPageEnabled(v: Boolean) = ds.edit { it[LOCK_PAGE_ENABLED] = v }
    suspend fun setStreakReminderEnabled(v: Boolean) = ds.edit { it[STREAK_REMINDER] = v }

    companion object {
        private val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        private val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        private val PALETTE_ID = stringPreferencesKey("palette_id")
        private val FONT_ID = stringPreferencesKey("font_id")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val LOCK_VOCAB_ENABLED = booleanPreferencesKey("lock_vocab_enabled")
        private val LOCK_VOCAB_MINUTES = intPreferencesKey("lock_vocab_minutes")
        private val LOCK_VOCAB_SOURCE = stringPreferencesKey("lock_vocab_source")
        private val LOCK_PAGE_ENABLED = booleanPreferencesKey("lock_page_enabled")
        private val STREAK_REMINDER = booleanPreferencesKey("streak_reminder_enabled")

        private fun lastIdKey(spot: LockSpot) = intPreferencesKey("${spot.key}_last_id")
        private fun revealedKey(spot: LockSpot) = booleanPreferencesKey("${spot.key}_revealed")

        private fun shownWords(p: Preferences): Map<LockSpot, ShownWord> = buildMap {
            LockSpot.entries.forEach { spot ->
                val id = p[lastIdKey(spot)] ?: -1
                if (id >= 0) put(spot, ShownWord(id, p[revealedKey(spot)] ?: false))
            }
        }

        fun toSettings(p: Preferences): Settings {
            val d = Settings()
            return Settings(
                p[REMINDER_ENABLED] ?: d.reminderEnabled, p[REMINDER_MINUTES] ?: d.reminderMinutes,
                p[PALETTE_ID] ?: d.paletteId, p[FONT_ID] ?: d.fontId, p[THEME_MODE] ?: d.themeModeId,
                p[LOCK_VOCAB_ENABLED] ?: d.lockVocabEnabled, p[LOCK_VOCAB_MINUTES] ?: d.lockVocabMinutes,
                shownWords(p), p[LOCK_VOCAB_SOURCE]?.let(ReviewMode::of) ?: d.lockVocabSource,
                p[LOCK_PAGE_ENABLED] ?: d.lockPageEnabled,
                p[STREAK_REMINDER] ?: d.streakReminderEnabled,
            )
        }
    }
}

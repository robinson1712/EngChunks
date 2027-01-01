package com.example.studyheros.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.studyheros.domain.AiUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.aiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_suggest")

/**
 * Lựa chọn đồng ý gửi chữ cho Google và số lượt khách đã hỏi Gemini trong ngày; lượt của người đã đăng nhập đếm trên Firestore
 * (data/remote/CloudAiUsage.kt). Của máy chứ không theo tài khoản; tệp DataStore riêng "ai_suggest", không chung với "settings",
 * để loại khỏi bản sao lưu lên Google (xem res/xml/backup_rules.xml, data_extraction_rules.xml).
 */
// AI GỌI: PhraseRepository, AiConsentViewModel, MyLessonEditViewModel, AppStartup (deleteOldKeys)
// ĐỌC/GHI: tệp DataStore "ai_suggest" trên máy; không lên Firestore
// LUẬT DÙNG (domain): AiUsage (đếm lượt trong ngày)
class AiStore(private val context: Context) {
    private val ds get() = context.applicationContext.aiDataStore

    val consent: Flow<Boolean> get() = ds.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it } // tệp hỏng: coi như chưa đồng ý
        .map { it[CONSENT] ?: false }

    suspend fun setConsent(v: Boolean) {
        ds.edit { it[CONSENT] = v }
    }

    /** Trừ một lượt của ngày [today]; false (và không đổi gì) nếu đã hết lượt. Kiểm tra và ghi trong cùng một giao dịch DataStore. */
    suspend fun takeTurn(today: LocalDate): Boolean {
        var taken = false
        ds.edit { p ->
            val day = p[DAY]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val next = (if (day == null) AiUsage(today, 0) else AiUsage(day, p[USED] ?: 0)).take(today)
            taken = next != null
            if (next != null) {
                p[DAY] = next.day.toString()
                p[USED] = next.used
            }
        }
        return taken
    }

    companion object {
        /** Xoá tệp khoá Gemini người dùng dán ở bản app cũ (AC-3 việc 93); không có tệp thì thôi. */
        fun deleteOldKeys(context: Context) {
            context.preferencesDataStoreFile("gemini_keys").delete()
        }

        private val CONSENT = booleanPreferencesKey("consent")
        private val DAY = stringPreferencesKey("day")
        private val USED = intPreferencesKey("used")
    }
}

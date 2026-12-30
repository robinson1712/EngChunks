package com.example.studyheros.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.studyheros.domain.GeminiKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Tệp riêng, không chung với "settings", để loại khỏi bản sao lưu lên Google (xem res/xml/backup_rules.xml, data_extraction_rules.xml).
private val Context.geminiKeyDataStore: DataStore<Preferences> by preferencesDataStore(name = "gemini_keys")

/** Khoá Gemini người dùng tự dán, chỉ lưu trong vùng riêng của app trên máy này: không đồng bộ, không ghi log. */
class GeminiKeyStore(context: Context) {
    private val ds = context.applicationContext.geminiKeyDataStore

    val keys: Flow<List<String>> = ds.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::read)

    suspend fun current(): List<String> = keys.first()

    suspend fun add(new: List<String>) { ds.edit { it[KEYS] = GeminiKeys.add(read(it), new).joinToString("\n") } }

    suspend fun remove(key: String) { ds.edit { it[KEYS] = (read(it) - key).joinToString("\n") } }

    private fun read(p: Preferences) = p[KEYS].orEmpty().split('\n').filter { it.isNotEmpty() }

    private companion object { val KEYS = stringPreferencesKey("keys") }
}

package com.example.studyheros.data.local

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.studyheros.domain.LockSpot
import com.example.studyheros.domain.ShownWord
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsStoreTest {
    @Test fun emptyStoreGivesDefaults() {
        assertEquals(Settings(), SettingsStore.toSettings(emptyPreferences()))
    }

    @Test fun readsSavedValuesWithOldKeyNames() {
        // cùng tên khoá với SharedPreferences cũ để SharedPreferencesMigration chép sang nguyên vẹn
        val p = preferencesOf(
            booleanPreferencesKey("reminder_enabled") to false,
            intPreferencesKey("reminder_minutes") to 21 * 60,
            stringPreferencesKey("theme_mode") to "dark",
            booleanPreferencesKey("lock_vocab_enabled") to true,
            intPreferencesKey("lock_vocab_last_id") to 42,
            booleanPreferencesKey("streak_reminder_enabled") to false,
        )
        val s = SettingsStore.toSettings(p)
        assertEquals(false, s.reminderEnabled)
        assertEquals(21 * 60, s.reminderMinutes)
        assertEquals("dark", s.themeModeId)
        assertEquals(true, s.lockVocabEnabled)
        assertEquals(ShownWord(42, revealed = false), s.shownWords[LockSpot.NOTICE])
        assertEquals(false, s.streakReminderEnabled)
        assertEquals(Settings().paletteId, s.paletteId)
    }
}

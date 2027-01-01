package com.example.studyheros.data.local

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.example.studyheros.domain.LockSpot
import com.example.studyheros.domain.ShownWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShownWordsTest {
    private fun id(key: String, value: Int) = intPreferencesKey("${key}_last_id") to value
    private fun mo(key: String, value: Boolean) = booleanPreferencesKey("${key}_revealed") to value

    // AC-18
    @Test fun chua_luu_gi_thi_khong_cho_nao_co_tu() {
        assertEquals(emptyMap<LockSpot, ShownWord>(), SettingsStore.toSettings(emptyPreferences()).shownWords)
    }

    // AC-18
    @Test fun khoa_ban_cu_thanh_tu_cua_thong_bao_con_cho_khac_chua_co() {
        val p = preferencesOf(
            intPreferencesKey("lock_vocab_last_id") to 42,
            booleanPreferencesKey("lock_vocab_revealed") to true,
        )
        assertEquals(mapOf(LockSpot.NOTICE to ShownWord(42, true)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-18
    @Test fun thieu_trang_thai_mo_nghia_thi_coi_la_chua_mo() {
        val p = preferencesOf(intPreferencesKey("lock_vocab_last_id") to 42)
        assertEquals(mapOf(LockSpot.NOTICE to ShownWord(42, false)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-5, AC-17
    @Test fun ba_cho_doc_rieng_tu_va_trang_thai_mo_nghia() {
        val p = preferencesOf(
            id("lock_vocab", 1), mo("lock_vocab", false),
            id("widget_vocab", 2), mo("widget_vocab", true),
            id("lock_page", 3), mo("lock_page", false),
        )
        assertEquals(
            mapOf(
                LockSpot.NOTICE to ShownWord(1, false),
                LockSpot.WIDGET to ShownWord(2, true),
                LockSpot.PAGE to ShownWord(3, false),
            ),
            SettingsStore.toSettings(p).shownWords,
        )
    }

    // AC-5: hai chỗ trùng từ vẫn giữ trạng thái mở nghĩa riêng
    @Test fun hai_cho_trung_tu_thi_mo_nghia_khong_lan_sang_nhau() {
        val p = preferencesOf(id("lock_vocab", 5), id("widget_vocab", 5), mo("widget_vocab", true))
        assertEquals(
            mapOf(LockSpot.NOTICE to ShownWord(5, false), LockSpot.WIDGET to ShownWord(5, true)),
            SettingsStore.toSettings(p).shownWords,
        )
    }

    // AC-5
    @Test fun chi_co_widget_thi_cho_khac_khong_co_tu() {
        val p = preferencesOf(id("widget_vocab", 9), mo("widget_vocab", true))
        assertEquals(mapOf(LockSpot.WIDGET to ShownWord(9, true)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-5
    @Test fun chi_co_trang_thi_cho_khac_khong_co_tu() {
        val p = preferencesOf(id("lock_page", 9))
        assertEquals(mapOf(LockSpot.PAGE to ShownWord(9, false)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-18
    @Test fun co_mo_nghia_ma_khong_co_id_thi_cho_do_khong_co_tu() {
        val p = preferencesOf(mo("lock_vocab", true), mo("widget_vocab", true), mo("lock_page", true))
        assertEquals(emptyMap<LockSpot, ShownWord>(), SettingsStore.toSettings(p).shownWords)
    }

    // AC-18: biên id âm
    @Test fun id_am_thi_cho_do_khong_co_tu() {
        val p = preferencesOf(
            id("lock_vocab", -1), mo("lock_vocab", true),
            id("widget_vocab", Int.MIN_VALUE),
            id("lock_page", 4),
        )
        assertEquals(mapOf(LockSpot.PAGE to ShownWord(4, false)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-18: biên id 0 là từ hợp lệ
    @Test fun id_0_van_la_tu_hop_le() {
        val p = preferencesOf(id("lock_vocab", 0))
        assertEquals(mapOf(LockSpot.NOTICE to ShownWord(0, false)), SettingsStore.toSettings(p).shownWords)
    }

    // AC-8
    @Test fun ten_cho_dung_thi_tim_ra_cho() {
        assertEquals(LockSpot.NOTICE, LockSpot.of("NOTICE"))
        assertEquals(LockSpot.WIDGET, LockSpot.of("WIDGET"))
        assertEquals(LockSpot.PAGE, LockSpot.of("PAGE"))
    }

    // AC-8
    @Test fun khong_ghi_ro_cho_hoac_ten_la_thi_tra_null() {
        listOf(null, "", " ", "abc", "NOTICE ", "NOTICE2", "lock_vocab").forEach {
            assertNull("\"$it\"", LockSpot.of(it))
        }
    }

    // AC-18: khoá của thông báo phải là khoá bản app cũ
    @Test fun khoa_cua_thong_bao_la_khoa_ban_cu() {
        assertEquals("lock_vocab", LockSpot.NOTICE.key)
        assertEquals("widget_vocab", LockSpot.WIDGET.key)
        assertEquals("lock_page", LockSpot.PAGE.key)
    }
}

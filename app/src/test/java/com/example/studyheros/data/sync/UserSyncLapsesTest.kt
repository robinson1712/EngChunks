package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.VocabProgressEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gộp đồng bộ: số lần sai, lúc sai và ngày bắt đầu mức chỉ lưu trên máy (AC-25 của việc 86, AC-35 của việc 88). */
class UserSyncLapsesTest {
    private val at = "2026-12-26T09:30:00"
    private val since = "2026-12-20"

    private fun vocab(
        updated: Long, level: Int = 0, mastered: Boolean = false, lapses: Int = 0, lapsedAt: String? = null, id: Int = 1,
        next: String = "2026-12-27", levelSince: String? = null,
    ) = VocabProgressEntity("u_1", id, level, next, mastered, updated, lapses, lapsedAt, levelSince)

    // AC-35
    @Test fun tu_vung_may_chu_moi_hon_o_muc_0_chua_thuoc_giu_so_lan_sai_tren_may() {
        val diff = UserSyncMerge.vocab(listOf(vocab(10, lapses = 2, lapsedAt = at)), listOf(vocab(20)))
        assertEquals(listOf(vocab(20, lapses = 2, lapsedAt = at)), diff.toLocal)
        assertTrue(diff.toRemote.isEmpty())
    }

    // AC-35
    @Test fun tu_vung_may_chu_moi_hon_da_len_muc_hoac_da_thuoc_thi_so_lan_sai_ve_0() {
        for (remote in listOf(vocab(20, level = 1), vocab(20, level = 3, mastered = true), vocab(20, mastered = true))) {
            val diff = UserSyncMerge.vocab(listOf(vocab(10, lapses = 2, lapsedAt = at)), listOf(remote))
            assertEquals(listOf(remote), diff.toLocal)
        }
    }

    // AC-35
    @Test fun tu_vung_may_chu_ngay_on_muon_hon_thi_so_lan_sai_ve_0_nhung_giu_ngay_bat_dau_muc() {
        val diff = UserSyncMerge.vocab(
            listOf(vocab(10, level = 2, lapses = 2, lapsedAt = at, levelSince = since)),
            listOf(vocab(20, level = 2, next = "2026-12-28")),
        )
        assertEquals(listOf(vocab(20, level = 2, next = "2026-12-28", levelSince = since)), diff.toLocal)
    }

    // AC-35
    @Test fun tu_vung_muc_thap_hon_giu_so_lan_sai_nhung_bo_ngay_bat_dau_muc() {
        val diff = UserSyncMerge.vocab(
            listOf(vocab(10, level = 2, lapses = 2, lapsedAt = at, levelSince = since)),
            listOf(vocab(20, level = 1)),
        )
        assertEquals(listOf(vocab(20, level = 1, lapses = 2, lapsedAt = at)), diff.toLocal)
    }

    // AC-35
    @Test fun tu_vung_cung_muc_chua_thuoc_giu_ngay_bat_dau_muc_da_thuoc_thi_bo() {
        val local = listOf(vocab(10, level = 3, levelSince = since))
        assertEquals(since, UserSyncMerge.vocab(local, listOf(vocab(20, level = 3))).toLocal.single().levelSince)
        assertEquals(null, UserSyncMerge.vocab(local, listOf(vocab(20, level = 3, mastered = true))).toLocal.single().levelSince)
    }

    // AC-35
    @Test fun so_lan_sai_cua_tu_nao_giu_cho_tu_do() {
        val diff = UserSyncMerge.vocab(
            listOf(vocab(10, lapses = 1, lapsedAt = at, id = 1), vocab(10, lapses = 4, lapsedAt = at, id = 2)),
            listOf(vocab(20, id = 2), vocab(20, id = 1)),
        )
        assertEquals(mapOf(1 to 1, 2 to 4), diff.toLocal.associate { it.vocabId to it.lapses })
    }

    // AC-35
    @Test fun tu_vung_chi_co_tren_may_chu_thi_so_lan_sai_la_0() {
        val diff = UserSyncMerge.vocab(emptyList(), listOf(vocab(20)))
        assertEquals(listOf(vocab(20)), diff.toLocal)
    }

    // AC-35
    @Test fun tu_vung_tren_may_moi_hon_thi_khong_ghi_de_may() {
        val diff = UserSyncMerge.vocab(listOf(vocab(20, lapses = 2, lapsedAt = at)), listOf(vocab(10, level = 2)))
        assertTrue(diff.toLocal.isEmpty())
        assertEquals(listOf(1), diff.toRemote.map { it.vocabId })
    }
}

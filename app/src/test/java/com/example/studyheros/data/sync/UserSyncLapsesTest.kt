package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.CardEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gộp đồng bộ: số lần sai và lúc sai chỉ lưu trên máy (AC-25). */
class UserSyncLapsesTest {
    private val at = "2026-12-26T09:30:00"

    private fun card(updated: Long, level: Int = 0, mastered: Boolean = false, lapses: Int = 0, lapsedAt: String? = null, id: String = "a") =
        CardEntity("u_1", id, "t", "m", "free", "", level, "2026-12-27", mastered, updated, false, lapses, lapsedAt)

    private fun vocab(updated: Long, level: Int = 0, mastered: Boolean = false, lapses: Int = 0, lapsedAt: String? = null, id: Int = 1) =
        VocabProgressEntity("u_1", id, level, "2026-12-27", mastered, updated, lapses, lapsedAt)

    // AC-25
    @Test fun the_may_chu_moi_hon_o_muc_0_chua_thuoc_giu_so_lan_sai_tren_may() {
        val diff = UserSyncMerge.cards(listOf(card(10, lapses = 3, lapsedAt = at)), listOf(card(20)))
        assertEquals(listOf(card(20, lapses = 3, lapsedAt = at)), diff.toLocal)
        assertTrue(diff.toRemote.isEmpty())
    }

    // AC-25
    @Test fun the_may_chu_moi_hon_da_len_muc_thi_so_lan_sai_ve_0() {
        for (level in 1..3) {
            val diff = UserSyncMerge.cards(listOf(card(10, lapses = 3, lapsedAt = at)), listOf(card(20, level = level)))
            assertEquals(listOf(card(20, level = level)), diff.toLocal)
        }
    }

    // AC-25
    @Test fun the_may_chu_moi_hon_da_thuoc_thi_so_lan_sai_ve_0() {
        for (level in listOf(0, 3)) {
            val remote = card(20, level = level, mastered = true)
            val diff = UserSyncMerge.cards(listOf(card(10, lapses = 5, lapsedAt = at)), listOf(remote))
            assertEquals(listOf(remote), diff.toLocal)
        }
    }

    // AC-25
    @Test fun the_chi_co_tren_may_chu_thi_so_lan_sai_la_0() {
        val diff = UserSyncMerge.cards(emptyList(), listOf(card(20)))
        assertEquals(listOf(card(20)), diff.toLocal)
    }

    // AC-25
    @Test fun the_tren_may_moi_hon_hoac_bang_thi_khong_ghi_de_may() {
        val local = card(20, lapses = 2, lapsedAt = at)
        assertTrue(UserSyncMerge.cards(listOf(local), listOf(card(10))).toLocal.isEmpty())
        val equal = UserSyncMerge.cards(listOf(local), listOf(card(20)))
        assertTrue(equal.toLocal.isEmpty())
        assertTrue(equal.toRemote.isEmpty())
    }

    // AC-25
    @Test fun so_lan_sai_cua_the_nao_giu_cho_the_do() {
        val diff = UserSyncMerge.cards(
            listOf(card(10, lapses = 1, lapsedAt = at, id = "a"), card(10, lapses = 4, lapsedAt = at, id = "b")),
            listOf(card(20, id = "b"), card(20, id = "a")),
        )
        assertEquals(mapOf("a" to 1, "b" to 4), diff.toLocal.associate { it.id to it.lapses })
    }

    // AC-25
    @Test fun tu_vung_may_chu_moi_hon_o_muc_0_chua_thuoc_giu_so_lan_sai_tren_may() {
        val diff = UserSyncMerge.vocab(listOf(vocab(10, lapses = 2, lapsedAt = at)), listOf(vocab(20)))
        assertEquals(listOf(vocab(20, lapses = 2, lapsedAt = at)), diff.toLocal)
        assertTrue(diff.toRemote.isEmpty())
    }

    // AC-25
    @Test fun tu_vung_may_chu_moi_hon_da_len_muc_hoac_da_thuoc_thi_so_lan_sai_ve_0() {
        for (remote in listOf(vocab(20, level = 1), vocab(20, level = 3, mastered = true), vocab(20, mastered = true))) {
            val diff = UserSyncMerge.vocab(listOf(vocab(10, lapses = 2, lapsedAt = at)), listOf(remote))
            assertEquals(listOf(remote), diff.toLocal)
        }
    }

    // AC-25
    @Test fun tu_vung_chi_co_tren_may_chu_thi_so_lan_sai_la_0() {
        val diff = UserSyncMerge.vocab(emptyList(), listOf(vocab(20)))
        assertEquals(listOf(vocab(20)), diff.toLocal)
    }

    // AC-25
    @Test fun tu_vung_tren_may_moi_hon_thi_khong_ghi_de_may() {
        val diff = UserSyncMerge.vocab(listOf(vocab(20, lapses = 2, lapsedAt = at)), listOf(vocab(10, level = 2)))
        assertTrue(diff.toLocal.isEmpty())
        assertEquals(listOf(1), diff.toRemote.map { it.vocabId })
    }
}

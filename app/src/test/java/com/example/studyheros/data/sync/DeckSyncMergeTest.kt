package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.DeckEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DeckSyncMergeTest {
    private fun deck(id: String, at: Long, name: String = id, deleted: Boolean = false) = DeckEntity("u_a", id, name, at, deleted)
    private val nothing = emptyList<DeckEntity>()

    private fun check(local: List<DeckEntity>, remote: List<DeckEntity>, toLocal: List<DeckEntity>, toRemote: List<DeckEntity>) {
        val d = UserSyncMerge.decks(local, remote)
        assertEquals(toLocal, d.toLocal)
        assertEquals(toRemote, d.toRemote)
    }

    // AC-36
    @Test fun bo_chi_co_tren_may_duoc_gui_len() {
        val a = deck("deck-a", 1)
        check(listOf(a), nothing, nothing, listOf(a))
    }

    // AC-36
    @Test fun bo_chi_co_tren_may_chu_duoc_tai_ve() {
        val a = deck("deck-a", 1)
        check(nothing, listOf(a), listOf(a), nothing)
    }

    // AC-36
    @Test fun ten_moi_hon_tren_may_chu_thang() {
        val new = deck("deck-a", 2, "mới")
        check(listOf(deck("deck-a", 1, "cũ")), listOf(new), listOf(new), nothing)
    }

    // AC-36
    @Test fun ten_moi_hon_tren_may_thang() {
        val new = deck("deck-a", 2, "mới")
        check(listOf(new), listOf(deck("deck-a", 1, "cũ")), nothing, listOf(new))
    }

    // AC-36
    @Test fun xoa_tren_may_duoc_dong_bo_len() {
        val gone = deck("deck-a", 2, deleted = true)
        check(listOf(gone), listOf(deck("deck-a", 1)), nothing, listOf(gone))
    }

    // AC-36
    @Test fun xoa_tu_may_khac_duoc_dong_bo_ve() {
        val gone = deck("deck-a", 2, deleted = true)
        check(listOf(deck("deck-a", 1)), listOf(gone), listOf(gone), nothing)
    }

    // AC-36
    @Test fun sua_sau_khi_xoa_thi_ban_moi_hon_thang() {
        val revived = deck("deck-a", 3, "giữ lại")
        check(listOf(deck("deck-a", 2, deleted = true)), listOf(revived), listOf(revived), nothing)
    }

    // AC-36
    @Test fun hai_ben_giong_nhau_thi_khong_ghi_gi() {
        val a = deck("deck-a", 1)
        check(listOf(a), listOf(a), nothing, nothing)
    }
}

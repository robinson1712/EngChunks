package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.DeckEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class DeckSyncTieTest {
    // AC-36
    @Test fun cung_updatedAt_khac_noi_dung_thi_moi_ben_giu_ban_cua_minh() {
        val d = UserSyncMerge.decks(
            listOf(DeckEntity("u_a", "deck-a", "trên máy", 5)),
            listOf(DeckEntity("u_a", "deck-a", "trên máy chủ", 5, deleted = true)),
        )
        assertEquals(emptyList<DeckEntity>(), d.toLocal)
        assertEquals(emptyList<DeckEntity>(), d.toRemote)
    }
}

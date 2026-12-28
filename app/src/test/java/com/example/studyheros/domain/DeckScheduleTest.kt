package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DeckScheduleTest {
    private val today = LocalDate.of(2026, 12, 27)
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, today.plusDays(next), mastered)
    private fun practice(x: SpacedRepetition.Schedule, correct: Boolean, on: LocalDate = today) = SpacedRepetition.practice(x, correct, on)
    private val forgotten = SpacedRepetition.Schedule(0, today.plusDays(1))

    // AC-25
    @Test fun the_moi_khong_den_han_vao_bat_ky_ngay_nao() {
        assertTrue(SpacedRepetition.NEW.isNew)
        assertFalse(SpacedRepetition.isDue(SpacedRepetition.NEW, today))
        assertFalse(SpacedRepetition.isDue(SpacedRepetition.NEW, today.plusYears(100)))
    }

    // AC-25
    @Test fun den_han_khi_ngay_on_khong_sau_hom_nay_va_chua_thuoc() {
        assertTrue(SpacedRepetition.isDue(s(1, 0), today))
        assertTrue(SpacedRepetition.isDue(s(1, -10), today))
        assertFalse(SpacedRepetition.isDue(s(1, 1), today))
        assertFalse(SpacedRepetition.isDue(s(3, -10, true), today))
    }

    // AC-26
    @Test fun the_moi_nho_len_muc_1_on_sau_3_ngay() {
        val r = practice(SpacedRepetition.NEW, true)
        assertEquals(SpacedRepetition.Schedule(1, today.plusDays(3)), r)
        assertFalse(r.isNew)
    }

    // AC-26
    @Test fun the_moi_chua_nho_muc_0_on_ngay_mai() {
        val r = practice(SpacedRepetition.NEW, false)
        assertEquals(forgotten, r)
        assertFalse(r.isNew)
    }

    // AC-27
    @Test fun den_han_nho_len_mot_muc() {
        assertEquals(s(1, 3), practice(s(0, 0), true))
        assertEquals(s(2, 7), practice(s(1, 0), true))
        assertEquals(s(3, 14), practice(s(2, 0), true))
    }

    // AC-27
    @Test fun the_tre_han_tinh_lich_tu_hom_nay() {
        assertEquals(s(2, 7), practice(s(1, -20), true))
    }

    // AC-27
    @Test fun nho_o_muc_14_ngay_thi_da_thuoc() {
        val r = practice(s(3, 0), true)
        assertTrue(r.mastered)
        assertEquals(today, r.nextReview)
        assertFalse(SpacedRepetition.isDue(r, today.plusYears(1)))
    }

    // AC-27
    @Test fun den_han_chua_nho_ve_muc_0() {
        for (level in 0..3) assertEquals(forgotten, practice(s(level, 0), false))
    }

    // AC-28
    @Test fun con_nho_tra_loi_dung_khong_doi_lich() {
        assertEquals(s(2, 4), practice(s(2, 4), true))
        assertEquals(s(3, -5, true), practice(s(3, -5, true), true))
    }

    // AC-28
    @Test fun con_nho_chua_nho_ve_muc_0_on_ngay_mai() {
        assertEquals(forgotten, practice(s(2, 4), false))
    }

    // AC-28
    @Test fun da_thuoc_chua_nho_thi_het_thuoc() {
        assertEquals(forgotten, practice(s(3, -5, true), false))
    }

    // AC-29
    @Test fun chua_nho_roi_nho_trong_cung_phien_van_on_ngay_mai() {
        for (start in listOf(SpacedRepetition.NEW, s(2, 0))) {
            assertEquals(forgotten, practice(practice(start, false), true))
        }
    }

    // AC-26, AC-27
    @Test fun the_di_tu_moi_den_da_thuoc_theo_dung_ngay() {
        var x = practice(SpacedRepetition.NEW, true)
        // ngày ôn: +3, rồi +7 nữa, rồi +14 nữa
        for ((day, level, next) in listOf(Triple(3L, 2, 10L), Triple(10L, 3, 24L))) {
            val on = today.plusDays(day)
            assertFalse(SpacedRepetition.isDue(x, on.minusDays(1)))
            assertTrue(SpacedRepetition.isDue(x, on))
            x = practice(x, true, on)
            assertEquals(s(level, next), x)
        }
        assertFalse(SpacedRepetition.isDue(x, today.plusDays(23)))
        x = practice(x, true, today.plusDays(24))
        assertTrue(x.mastered)
        assertEquals(today.plusDays(24), x.nextReview)
    }

    // AC-30
    @Test fun app_goi_y_tron_the_cua_bo_voi_tu_vung_theo_muc_nho_tang_dan() {
        fun card(id: String, x: SpacedRepetition.Schedule) = Flashcard(id, id, "nghĩa $id", "deck-1", x)
        val words = (1..2).associateWith { VocabEntry(it, "w$it", "n", "", "nghĩa $it") }
        val progress = mapOf(1 to s(3, -1), 2 to s(0, -5))           // 0,79 và 0,26
        val due = listOf(card("card-80", s(0, 0)), card("card-41", s(0, -3)))
        val q = ReviewPlan.smart(due, words, progress, today)
        assertEquals(listOf("w2", "card-41", "w1", "card-80"), q.map { it.text })
    }

    private fun entry(word: String, meaning: String = "nghĩa", id: Int = 0) = VocabEntry(id, word, "", "", meaning)

    // AC-23
    @Test fun go_chu_bo_qua_hoa_thuong_dau_phu_va_dau_cau() {
        assertTrue(Vocab.isCorrect("APPLE", entry("apple")))
        assertTrue(Vocab.isCorrect("cafe", entry("café")))
        assertTrue(Vocab.isCorrect("how are you", entry("How are you?")))
    }

    // AC-23
    @Test fun go_sai_chu_thi_sai() {
        assertFalse(Vocab.isCorrect("appel", entry("apple")))
    }

    // AC-23
    @Test fun mat_truoc_cua_the_cung_mat_sau_cung_dung() {
        val big = entry("big", "to lớn", 1)
        assertTrue(Vocab.isCorrect("Large", big, listOf(entry("large", "to lớn", 2))))
    }

    // AC-23
    @Test fun mat_truoc_chi_co_ky_hieu_go_y_nguyen_la_dung() {
        assertTrue(Vocab.isCorrect("?!", entry("?!")))
        assertTrue(Vocab.isCorrect("+", entry("+")))
    }

    // AC-23
    @Test fun mat_truoc_ky_hieu_go_ky_hieu_khac_la_sai() {
        assertFalse(Vocab.isCorrect("-", entry("+")))
        assertFalse(Vocab.isCorrect("!?", entry("?!")))
    }

    // AC-23
    @Test fun o_trong_khong_bao_gio_dung() {
        for (input in listOf("", "   ")) {
            assertFalse(Vocab.isCorrect(input, entry("apple")))
            assertFalse(Vocab.isCorrect(input, entry("?!")))
        }
    }

    // AC-21
    @Test fun noi_tu_moi_vong_toi_da_5_cap_va_moi_the_dung_mot_lan() {
        val cards = (1..12).map { it to "m$it" }
        val rounds = Vocab.rounds(cards, 5) { it.second }
        assertTrue(rounds.all { it.size in 1..5 })
        assertEquals(cards, rounds.flatten().sortedBy { it.first })
    }

    // AC-21
    @Test fun noi_tu_khong_xep_hai_the_cung_mat_sau_vao_mot_vong() {
        val cards = (1..4).map { it to "trùng" } + (5..8).map { it to "m$it" }
        val rounds = Vocab.rounds(cards, 5) { it.second }
        assertTrue(rounds.all { r -> r.size <= 5 && r.map { it.second }.distinct().size == r.size })
        assertEquals(cards, rounds.flatten().sortedBy { it.first })
    }
}

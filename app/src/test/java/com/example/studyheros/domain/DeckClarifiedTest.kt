package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class DeckClarifiedTest {
    private val today = LocalDate.of(2026, 12, 27)
    private fun s(level: Int, next: Long) = SpacedRepetition.Schedule(level, today.plusDays(next))
    private fun card(id: String, schedule: SpacedRepetition.Schedule = SpacedRepetition.NEW, meaning: String = "nghĩa $id") =
        Flashcard(id, id, meaning, "deck-1", schedule)

    // AC-20
    @Test fun noi_tu_khoa_khi_mat_sau_chi_khac_hoa_thuong_va_khoang_trang() {
        val cards = listOf(card("a", meaning = "quả táo"), card("b", meaning = "  Quả    TÁO "))
        assertFalse(Decks.canStudy(cards, StudyMode.MATCH))
    }

    // AC-21
    @Test fun noi_tu_tach_vong_cac_mat_sau_trung_sau_chuan_hoa() {
        val cards = listOf("quả táo", "Quả  Táo", " QUẢ TÁO ", "lê", "mận")
        val rounds = Vocab.rounds(cards, 5) { Decks.key(it) }
        assertTrue(rounds.all { r -> r.map { Decks.key(it) }.distinct().size == r.size })
        assertEquals(cards.sorted(), rounds.flatten().sorted())
    }

    // AC-11
    @Test fun gio_va_url_van_tach_o_hai_cham() {
        val p = DeckImport.parse("10:30\nhttp://example.com", emptyList())
        assertEquals(listOf(CardDraft("10", "30"), CardDraft("http", "//example.com")), p.cards)
    }

    // AC-11
    @Test fun muon_giu_gio_thi_dung_gach_ngang() {
        val p = DeckImport.parse("10:30 - mười rưỡi", emptyList())
        assertEquals(listOf(CardDraft("10:30", "mười rưỡi")), p.cards)
    }

    // AC-13
    @Test fun chu_thich_sau_khoang_trang_duoc_bo_qua() {
        val p = DeckImport.parse("   # ghi chú: abc\n\t#separator:tab", emptyList())
        assertEquals(ImportPreview(emptyList(), emptyList(), 0), p)
    }

    // AC-15, AC-16
    @Test fun dong_trung_voi_dong_trong_phan_du_la_trung_khong_phai_du() {
        val existing = (1..499).map { card("old$it") }
        val p = DeckImport.parse("a: 1\nb: 2\n B : 3", existing)
        assertEquals(listOf(CardDraft("a", "1")), p.cards)
        assertEquals(listOf(SkippedLine(3, SkipReason.DUPLICATE)), p.skipped)
        assertEquals(1, p.overflow)
    }

    // AC-19
    @Test fun nhom_moi_giu_thu_tu_truyen_vao() {
        val cards = (30 downTo 1).map { card("n$it") }
        assertEquals((30 downTo 11).map { "n$it" }, Decks.session(cards, today, Random(5)).map { it.id })
    }

    // AC-19
    @Test fun the_con_nho_duoc_chon_ngau_nhien_khong_chi_theo_muc_nho() {
        // 40 thẻ còn nhớ với mức nhớ khác nhau, chỉ có 20 chỗ
        val cards = (1..40).map { card("r$it", s(3, 1L + it % 13)) }
        val picks = (1..10).map { seed -> Decks.session(cards, today, Random(seed)).map { it.id }.toSet() }
        assertTrue(picks.all { it.size == 20 })
        assertTrue(picks.distinct().size > 1)
    }

    // AC-23
    @Test fun chu_d_gach_khong_coi_la_d() {
        val entry = VocabEntry(0, "đi", "", "", "go")
        assertFalse(Vocab.isCorrect("di", entry))
        assertTrue(Vocab.isCorrect("ĐI", entry))
    }

    // AC-27
    @Test fun da_thuoc_thi_muc_giu_nguyen_3() {
        val r = SpacedRepetition.practice(s(3, 0), true, today)
        assertTrue(r.mastered)
        assertEquals(3, r.level)
    }
}

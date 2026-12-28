package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class DecksTest {
    private val today = LocalDate.of(2026, 12, 27)
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, today.plusDays(next), mastered)
    private fun card(id: String, schedule: SpacedRepetition.Schedule = SpacedRepetition.NEW, text: String = id, meaning: String = "nghĩa $id") =
        Flashcard(id, text, meaning, "deck-1", schedule)

    private val decks = listOf(Deck("deck-1", "Du lịch"), Deck("deck-2", "Cong viec"))

    // AC-2
    @Test fun ten_bo_dai_1_den_60_ky_tu_la_hop_le() {
        assertNull(Decks.validateName("a", "", decks))
        assertNull(Decks.validateName("a".repeat(60), "", decks))
    }

    // AC-2
    @Test fun ten_bo_61_ky_tu_bi_tu_choi() {
        assertNotNull(Decks.validateName("a".repeat(61), "", decks))
    }

    // AC-2
    @Test fun ten_bo_chi_co_khoang_trang_bi_tu_choi() {
        assertNotNull(Decks.validateName("", "", decks))
        assertNotNull(Decks.validateName("    ", "", decks))
    }

    // AC-2
    @Test fun do_dai_ten_dem_sau_khi_bo_khoang_trang_dau_cuoi() {
        assertNull(Decks.validateName("   " + "a".repeat(60) + "   ", "", decks))
    }

    // AC-2
    @Test fun ten_trung_khac_hoa_thuong_va_khoang_trang_bi_tu_choi() {
        assertNotNull(Decks.validateName("  du    LỊCH ", "", decks))
    }

    // AC-2
    @Test fun giu_nguyen_ten_bo_dang_sua_khong_bao_trung() {
        assertNull(Decks.validateName("Du lịch", "deck-1", decks))
    }

    // AC-2
    @Test fun doi_ten_thanh_ten_bo_khac_bi_tu_choi() {
        assertNotNull(Decks.validateName("cong viec", "deck-1", decks))
    }

    // AC-2, AC-7
    @Test fun khoa_trung_gop_khoang_trang_va_bo_hoa_thuong() {
        assertEquals(Decks.key("apple pie"), Decks.key("  Apple \t  PIE  "))
        assertNotEquals(Decks.key("apple pie"), Decks.key("applepie"))
    }

    // AC-6
    @Test fun the_dung_gioi_han_200_500_500_la_hop_le() {
        val e = Decks.validateCard("a".repeat(200), "b".repeat(500), "c".repeat(500), "", emptyList())
        assertTrue(e.ok)
    }

    // AC-6
    @Test fun mat_truoc_201_ky_tu_bao_loi_dung_o() {
        val e = Decks.validateCard("a".repeat(201), "b", "", "", emptyList())
        assertNotNull(e.text)
        assertNull(e.meaning)
        assertNull(e.example)
    }

    // AC-6
    @Test fun mat_sau_501_ky_tu_bao_loi_dung_o() {
        val e = Decks.validateCard("a", "b".repeat(501), "", "", emptyList())
        assertNull(e.text)
        assertNotNull(e.meaning)
        assertNull(e.example)
    }

    // AC-6
    @Test fun vi_du_501_ky_tu_bao_loi_dung_o() {
        val e = Decks.validateCard("a", "b", "c".repeat(501), "", emptyList())
        assertNull(e.text)
        assertNull(e.meaning)
        assertNotNull(e.example)
    }

    // AC-6
    @Test fun hai_mat_chi_co_khoang_trang_bao_loi_ca_hai_o() {
        val e = Decks.validateCard("   ", "  ", "", "", emptyList())
        assertNotNull(e.text)
        assertNotNull(e.meaning)
        assertNull(e.example)
    }

    // AC-6
    @Test fun khoang_trang_dau_cuoi_khong_tinh_vao_do_dai_the() {
        val e = Decks.validateCard("  " + "a".repeat(200) + "  ", "  " + "b".repeat(500) + "  ", "  " + "c".repeat(500) + "  ", "", emptyList())
        assertTrue(e.ok)
    }

    // AC-6
    @Test fun vi_du_khong_can_chua_mat_truoc() {
        assertTrue(Decks.validateCard("apple", "táo", "I like fruit.", "", emptyList()).ok)
    }

    // AC-7
    @Test fun mat_truoc_trung_trong_bo_bao_loi() {
        val cards = listOf(card("c1", text = "ice cream"))
        assertNotNull(Decks.validateCard("  Ice    CREAM ", "kem", "", "", cards).text)
    }

    // AC-7
    @Test fun sua_the_giu_mat_truoc_cu_khong_bao_trung() {
        val cards = listOf(card("c1", text = "apple"), card("c2", text = "pear"))
        assertTrue(Decks.validateCard("apple", "táo mới", "", "c1", cards).ok)
    }

    // AC-7
    @Test fun sua_the_thanh_mat_truoc_cua_the_khac_bao_loi() {
        val cards = listOf(card("c1", text = "apple"), card("c2", text = "pear"))
        assertNotNull(Decks.validateCard("Pear", "lê", "", "c1", cards).text)
    }

    // AC-5
    @Test fun so_lieu_dem_tong_moi_den_han_da_thuoc() {
        val st = Decks.stats(
            listOf(card("n1"), card("n2"), card("d1", s(0, 0)), card("d2", s(1, -2)), card("r1", s(1, 2)), card("m1", s(3, -60, true))),
            today,
        )
        assertEquals(6, st.total)
        assertEquals(2, st.fresh)
        assertEquals(2, st.due)
        assertEquals(1, st.mastered)
    }

    // AC-5
    @Test fun muc_nho_trung_binh_chi_tinh_the_da_hoc_gom_ca_da_thuoc() {
        // 0,8 (đến hạn) + 1,0 (vừa ôn) + 0,8 (thuộc, 60 ngày trước) = 2,6 / 3 = 86,67% -> 87
        val st = Decks.stats(listOf(card("n"), card("d", s(0, 0)), card("r", s(1, 3)), card("m", s(3, -60, true))), today)
        assertEquals(87, st.memory)
    }

    // AC-5
    @Test fun chua_hoc_the_nao_thi_khong_co_muc_nho_va_ngay_on() {
        val st = Decks.stats(listOf(card("n1"), card("n2")), today)
        assertNull(st.memory)
        assertNull(st.nextReview)
    }

    // AC-31 (số liệu cho gợi ý)
    @Test fun ngay_on_gan_nhat_bo_qua_the_moi_va_the_da_thuoc() {
        val st = Decks.stats(listOf(card("n"), card("a", s(1, 3)), card("b", s(2, 2)), card("m", s(3, -5, true))), today)
        assertEquals(today.plusDays(2), st.nextReview)
    }

    // AC-31 (số liệu cho gợi ý)
    @Test fun tat_ca_da_thuoc_thi_khong_con_ngay_on() {
        val st = Decks.stats(listOf(card("m1", s(3, -1, true)), card("m2", s(3, -9, true))), today)
        assertEquals(2, st.mastered)
        assertEquals(0, st.due)
        assertEquals(0, st.fresh)
        assertNull(st.nextReview)
    }

    // AC-32
    @Test fun danh_sach_xep_den_han_roi_moi_roi_con_nho_muc_nho_thap_truoc() {
        val cards = listOf(
            card("conNho-100", s(1, 3)),     // 1,0
            card("den-80", s(0, 0)),         // 0,8
            card("moi"),
            card("thuoc-80", s(3, -60, true)), // 0,8
            card("den-41", s(0, -3)),        // 0,8^4
            card("conNho-86", s(1, 1)),      // 0,8^(2/3)
            card("den-79", s(3, -1)),        // 0,8^(15/14)
        )
        assertEquals(
            listOf("den-41", "den-79", "den-80", "moi", "thuoc-80", "conNho-86", "conNho-100"),
            Decks.items(cards, today).map { it.id },
        )
    }

    // AC-25
    @Test fun the_moi_trong_danh_sach_co_nhan_moi_va_khong_co_lich() {
        val items = Decks.items(listOf(card("n"), card("d", s(0, 0))), today)
        val fresh = items.single { it.id == "n" }
        assertTrue(fresh.isNew)
        assertNull(fresh.schedule)
        assertFalse(items.single { it.id == "d" }.isNew)
    }

    // AC-19
    @Test fun phien_toi_da_20_the_lay_the_de_quen_nhat() {
        // e1..e25 trễ 1..25 ngày: trễ càng lâu mức nhớ càng thấp
        val cards = (1..25).map { card("e$it", s(0, -it.toLong())) }.shuffled(Random(3))
        assertEquals((25 downTo 6).map { "e$it" }, Decks.session(cards, today, Random(1)).map { it.id })
    }

    // AC-19
    @Test fun phien_lay_den_han_truoc_roi_bu_bang_the_moi() {
        val due = listOf(card("d1", s(0, -2)), card("d2", s(0, -1)), card("d3", s(0, 0)))
        val fresh = (1..30).map { card("n$it") }
        val rest = (1..5).map { card("r$it", s(1, 2)) }
        val q = Decks.session(rest + fresh + due, today, Random(1))
        assertEquals(20, q.size)
        assertEquals(listOf("d1", "d2", "d3"), q.take(3).map { it.id })
        assertTrue(q.drop(3).all { it.isNew })
    }

    // AC-19
    @Test fun phien_it_the_lay_moi_the_dung_mot_lan_con_nho_dung_cuoi() {
        val q = Decks.session(listOf(card("r", s(1, 2)), card("m", s(3, -1, true)), card("n"), card("d", s(0, 0))), today, Random(1))
        assertEquals(listOf("d", "n"), q.take(2).map { it.id })
        assertEquals(listOf("m", "r"), q.drop(2).map { it.id }.sorted())
    }

    // AC-19
    @Test fun the_con_nho_duoc_xao_tron() {
        val cards = (1..10).map { card("r$it", s(1, 2)) }
        val orders = (1..10).map { seed -> Decks.session(cards, today, Random(seed)).map { it.id } }
        assertTrue(orders.distinct().size > 1)
    }

    // AC-20
    @Test fun bo_rong_khoa_ca_ba_che_do() {
        StudyMode.entries.forEach { assertFalse(Decks.canStudy(emptyList(), it)) }
    }

    // AC-20
    @Test fun mot_the_du_cho_flashcard_va_go_chu_nhung_khong_du_noi_tu() {
        val one = listOf(card("c1"))
        assertTrue(Decks.canStudy(one, StudyMode.FLASHCARD))
        assertTrue(Decks.canStudy(one, StudyMode.TYPING))
        assertFalse(Decks.canStudy(one, StudyMode.MATCH))
    }

    // AC-20
    @Test fun noi_tu_khoa_khi_moi_the_cung_mat_sau() {
        assertFalse(Decks.canStudy(listOf(card("a", meaning = "táo"), card("b", meaning = "táo")), StudyMode.MATCH))
    }

    // AC-20
    @Test fun noi_tu_mo_khi_co_hai_mat_sau_khac_nhau() {
        assertTrue(Decks.canStudy(listOf(card("a", meaning = "táo"), card("b", meaning = "lê")), StudyMode.MATCH))
    }

    // AC-18
    @Test fun ten_che_do_la_thi_ve_flashcard() {
        StudyMode.entries.forEach { assertEquals(it, StudyMode.of(it.name)) }
        assertEquals(StudyMode.FLASHCARD, StudyMode.of("junk"))
    }
}

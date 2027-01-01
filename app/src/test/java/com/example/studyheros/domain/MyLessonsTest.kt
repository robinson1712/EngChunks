package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MyLessonsTest {
    private val a = 0x60000001
    private val b = 0x60000002
    private val c = 0x60000003
    private val d = 0x60000004

    private fun word(id: Int, text: String = "word $id", example: String = "", exampleVi: String = "") =
        VocabEntry(id, text, "nghĩa $id", example = example, exampleVi = exampleVi)

    private fun lesson(id: String, vararg words: VocabEntry, at: Long = 1, title: String = "Bài $id") =
        MyLesson(id, title, words.toList(), at)

    private fun phrase(text: String, example: String = "I see $text.", exampleVi: String = "Tôi thấy.") =
        Phrase(text, "nghĩa", example, exampleVi)

    // ---- merge ----

    // việc 102, AC-13
    @Test fun khong_co_bai_nao_thi_danh_sach_rong() {
        assertEquals(emptyList<MyLesson>(), MyLessons.merge(emptyList(), emptyList()))
    }

    // việc 102, AC-13
    @Test fun chi_co_bai_cho_thi_bai_cho_van_hien() {
        val waiting = lesson("w", word(a))
        assertEquals(listOf(waiting), MyLessons.merge(emptyList(), listOf(waiting)))
    }

    // việc 102, AC-13
    @Test fun bai_tren_may_chu_cung_id_thi_dung_ban_may_chu_du_ban_cho_moi_hon() {
        val server = lesson("l1", word(a), at = 1, title = "Bản máy chủ")
        val waiting = lesson("l1", word(a), word(b), at = 900, title = "Bản chờ")
        assertEquals(listOf(server), MyLessons.merge(listOf(server), listOf(waiting)))
    }

    // việc 102, AC-4, AC-13
    @Test fun bai_moi_sua_xep_truoc_ke_ca_khi_la_bai_cho() {
        val old = lesson("s1", word(a), at = 100)
        val new = lesson("s2", word(b), at = 300)
        val waiting = lesson("w", word(c), at = 200)
        assertEquals(listOf(new, waiting, old), MyLessons.merge(listOf(old, new), listOf(waiting)))
    }

    // việc 102, AC-4
    @Test fun cung_updatedAt_thi_xep_theo_id_tang_dan() {
        val x = lesson("a", word(a), at = 5)
        val y = lesson("b", word(b), at = 5)
        val z = lesson("c", word(c), at = 5)
        assertEquals(listOf(x, y, z), MyLessons.merge(listOf(z, x), listOf(y)))
    }

    // ---- words ----

    // việc 102, AC-6
    @Test fun khong_co_bai_thi_khong_co_tu() {
        assertEquals(emptyList<VocabEntry>(), MyLessons.words(emptyList()))
    }

    // việc 102, AC-6
    @Test fun tu_theo_thu_tu_bai_roi_thu_tu_tu() {
        val lessons = listOf(lesson("l2", word(d), word(b)), lesson("l1", word(c), word(a)))
        assertEquals(listOf(d, b, c, a), MyLessons.words(lessons).map { it.id })
    }

    // việc 102, AC-6
    @Test fun tu_lap_id_o_hai_bai_chi_tinh_mot_lan_va_lay_ban_gap_truoc() {
        val lessons = listOf(lesson("l1", word(a, "first")), lesson("l2", word(a, "second"), word(b)))
        val words = MyLessons.words(lessons)
        assertEquals(listOf(a, b), words.map { it.id })
        assertEquals("first", words[0].word)
    }

    // ---- toSend ----

    // việc 102, AC-15
    @Test fun khong_co_bai_cho_thi_khong_gui_gi() {
        assertEquals(emptyList<MyLesson>(), MyLessons.toSend(emptyList(), listOf(lesson("s", word(a)))))
    }

    // việc 102, AC-14, AC-15
    @Test fun may_chu_chua_co_gi_thi_gui_nguyen_ca_cac_bai() {
        val waiting = listOf(lesson("w2", word(b), word(a), at = 7), lesson("w1", word(c), at = 900))
        assertEquals(waiting, MyLessons.toSend(waiting, emptyList()))
    }

    // việc 102, AC-15
    @Test fun bai_co_id_da_co_tren_may_chu_thi_khong_gui_du_tu_khac() {
        val waiting = listOf(lesson("l1", word(a), word(b)))
        assertTrue(MyLessons.toSend(waiting, listOf(lesson("l1", word(c)))).isEmpty())
    }

    // việc 102, AC-15
    @Test fun tu_da_nam_trong_bai_tren_may_chu_thi_bo_va_giu_thu_tu_ten_updatedAt() {
        val waiting = listOf(lesson("w", word(c), word(a), word(b), at = 77, title = "Bài chờ"))
        val sent = MyLessons.toSend(waiting, listOf(lesson("s", word(a))))
        assertEquals(listOf(lesson("w", word(c), word(b), at = 77, title = "Bài chờ")), sent)
    }

    // việc 102, AC-15
    @Test fun bai_khong_con_tu_nao_thi_khong_gui_bai_con_lai_giu_thu_tu() {
        val waiting = listOf(lesson("w1", word(c)), lesson("w2", word(a), word(b)), lesson("w3", word(d)))
        val server = listOf(lesson("s1", word(a)), lesson("s2", word(b)))
        assertEquals(listOf(waiting[0], waiting[2]), MyLessons.toSend(waiting, server))
    }

    // việc 102, AC-15
    @Test fun bai_cho_rong_thi_khong_gui() {
        assertTrue(MyLessons.toSend(listOf(lesson("w")), emptyList()).isEmpty())
    }

    // việc 102, AC-15, AC-16: không nhân đôi
    @Test fun tu_da_co_o_bai_cho_dung_truoc_thi_bai_sau_bo() {
        val waiting = listOf(lesson("w1", word(a), word(b)), lesson("w2", word(b), word(c)), lesson("w3", word(a)))
        assertEquals(listOf(waiting[0], lesson("w2", word(c))), MyLessons.toSend(waiting, emptyList()))
    }

    // việc 102, AC-16: lần sau làm tiếp với những gì đã gửi
    @Test fun gui_lai_sau_khi_may_chu_da_nhan_thi_khong_con_gi() {
        val waiting = listOf(lesson("w1", word(a)), lesson("w2", word(b)))
        val first = MyLessons.toSend(waiting, emptyList())
        assertTrue(MyLessons.toSend(waiting, first).isEmpty())
    }

    // ---- withExamples ----

    // việc 102, AC-22, AC-4
    @Test fun dien_cau_vao_tu_chua_co_cau_va_khong_doi_updatedAt() {
        val lessons = listOf(lesson("l1", word(a, "hot dog"), word(b, "cat"), at = 55))
        val got = MyLessons.withExamples(lessons, mapOf(a to phrase("hot dog", "I eat a hot dog.", "Tôi ăn xúc xích.")))
        assertEquals(
            listOf(lesson("l1", word(a, "hot dog", "I eat a hot dog.", "Tôi ăn xúc xích."), word(b, "cat"), at = 55)),
            got,
        )
    }

    // việc 102, AC-22
    @Test fun chi_tra_ve_bai_co_thay_doi() {
        val lessons = listOf(lesson("l1", word(a, "one")), lesson("l2", word(b, "two")), lesson("l3", word(c, "three")))
        val got = MyLessons.withExamples(lessons, mapOf(b to phrase("two")))
        assertEquals(listOf("l2"), got.map { it.id })
    }

    // việc 102, AC-22
    @Test fun khong_tim_duoc_cau_nao_thi_khong_bai_nao_doi() {
        assertTrue(MyLessons.withExamples(listOf(lesson("l1", word(a))), emptyMap()).isEmpty())
        assertTrue(MyLessons.withExamples(emptyList(), mapOf(a to phrase("one"))).isEmpty())
    }

    // việc 102, AC-22
    @Test fun tu_khong_con_trong_bai_thi_khong_ghi() {
        assertTrue(MyLessons.withExamples(listOf(lesson("l1", word(a, "one"))), mapOf(b to phrase("one"))).isEmpty())
    }

    // việc 102, AC-22
    @Test fun chu_da_doi_thi_khong_ghi_ke_ca_khac_hoa_thuong() {
        val lessons = listOf(lesson("l1", word(a, "won")), lesson("l2", word(b, "Two")))
        assertTrue(MyLessons.withExamples(lessons, mapOf(a to phrase("one"), b to phrase("two"))).isEmpty())
    }

    // việc 102, AC-22
    @Test fun tu_da_co_cau_thi_giu_cau_cu() {
        val lessons = listOf(lesson("l1", word(a, "one", "I have one cat.", "cũ")))
        assertTrue(MyLessons.withExamples(lessons, mapOf(a to phrase("one"))).isEmpty())
    }

    // việc 102, AC-22
    @Test fun cau_trong_thi_khong_ghi_du_co_nghia_cau() {
        val lessons = listOf(lesson("l1", word(a, "one")))
        assertTrue(MyLessons.withExamples(lessons, mapOf(a to phrase("one", "", "Nghĩa câu."))).isEmpty())
    }

    // ---- dropped ----

    // việc 102, AC-21
    @Test fun bai_moi_thi_khong_bo_tu_nao() {
        assertTrue(MyLessons.dropped(null, lesson("l1", word(a))).isEmpty())
    }

    // việc 102, AC-21: bài chưa tải được thì không xoá từ tự chọn
    @Test fun khong_co_ban_cu_lan_ban_moi_thi_khong_bo_tu_nao() {
        assertTrue(MyLessons.dropped(null, null).isEmpty())
    }

    // việc 102, AC-21
    @Test fun xoa_ca_bai_thi_bo_moi_tu() {
        assertEquals(listOf(a, b), MyLessons.dropped(lesson("l1", word(b), word(a)), null).sorted())
    }

    // việc 102, AC-21
    @Test fun bo_tu_khoi_bai_thi_chi_tra_ve_tu_bi_bo() {
        val before = lesson("l1", word(a), word(b), word(c))
        val after = lesson("l1", word(c), word(d), word(a))
        assertEquals(listOf(b), MyLessons.dropped(before, after))
    }

    // việc 102, AC-21
    @Test fun sua_chu_hay_doi_thu_tu_ma_giu_id_thi_khong_bo_tu_nao() {
        val before = lesson("l1", word(a, "one"), word(b))
        val after = lesson("l1", word(b), word(a, "won"))
        assertTrue(MyLessons.dropped(before, after).isEmpty())
    }
}

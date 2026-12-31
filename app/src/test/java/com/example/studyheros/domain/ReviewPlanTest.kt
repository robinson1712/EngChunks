package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

class ReviewPlanTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun word(id: Int, w: String = "w$id") = VocabEntry(id, w, "nghĩa $id")
    private val words = (0 until 20).associateWith { word(it) }
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, today.plusDays(next), mastered)
    private fun card(id: String, next: Long) = Flashcard(id, id, "nghĩa", "", s(0, next))

    // AC-10
    @Test fun muc_nho_giam_dan_va_con_80_phan_tram_khi_den_han() {
        assertEquals(1.0, ForgettingCurve.retention(s(2, 7), today), 1e-9) // vừa ôn hôm nay
        for (lv in 0..3) assertEquals(0.8, ForgettingCurve.retention(s(lv, 0), today), 1e-9)
        assertTrue(ForgettingCurve.retention(s(1, -2), today) < ForgettingCurve.retention(s(1, -1), today))
    }

    @Test fun cang_on_nhieu_cang_quen_cham() {
        // cùng trễ 3 ngày: mức cao vẫn nhớ hơn
        assertTrue(ForgettingCurve.retention(s(3, -3), today) > ForgettingCurve.retention(s(0, -3), today))
        assertEquals(1.0, ForgettingCurve.retention(s(3, 0, mastered = true), today), 1e-9)
    }

    @Test fun app_goi_y_xep_de_quen_nhat_truoc_va_bo_tu_chua_den_han() {
        val progress = mapOf(1 to s(3, 0), 2 to s(0, -5), 3 to s(1, 2), 4 to s(3, -1, mastered = true))
        val q = ReviewPlan.smart(listOf(card("chunk-a", -1)), words, progress, today)
        assertEquals(listOf("w2", "chunk-a", "w1"), q.map { it.text })
        assertEquals(q.size, ReviewPlan.smartCount(setOf("chunk-a"), words.values.toList(), progress, today))
    }

    @Test fun tu_co_ca_trong_so_tay_chi_hoi_mot_lan() {
        val progress = mapOf(1 to s(0, 0))
        val q = ReviewPlan.smart(listOf(card("vocab-1", 0)), words, progress, today)
        assertEquals(1, q.size)
        assertEquals("vocab-1", q[0].card!!.id)
        assertEquals(1, q[0].vocab!!.id)
        assertEquals(1, ReviewPlan.smartCount(setOf("vocab-1"), words.values.toList(), progress, today))
    }

    @Test fun tien_do_cua_bo_tu_cu_khong_tinh_vao_so_can_on() {
        val progress = mapOf(1 to s(0, 0), 5000 to s(0, -3))
        assertEquals(1, ReviewPlan.smartCount(emptySet(), words.values.toList(), progress, today))
        assertEquals(1, ReviewPlan.smart(emptyList(), words, progress, today).size)
    }

    @Test fun tu_chon_den_han_roi_tu_moi_roi_tu_con_nho() {
        val progress = mapOf(1 to s(1, 2), 2 to s(0, -1))
        val q = ReviewPlan.picked(listOf(word(1), word(5), word(2)), progress, today, Random(1))
        assertEquals(listOf(2, 5, 1), q.map { it.vocab!!.id })
        assertTrue(q[1].isNew)
    }

    @Test fun goi_y_tu_moi_on_dinh_va_bo_tu_da_hoc() {
        val all = words.values.toList()
        val a = ReviewPlan.suggestNew(all, setOf(1, 2, 3), 7, 10)
        assertEquals(a, ReviewPlan.suggestNew(all, setOf(1, 2, 3), 7, 10))
        assertEquals(10, a.size)
        assertFalse(a.any { it.id in setOf(1, 2, 3) })
    }

    // AC-1, AC-3, AC-5
    @Test fun on_them_khong_day_lich_khi_chua_den_han() {
        val fresh = s(1, 2)
        assertEquals(fresh, SpacedRepetition.practice(fresh, Recall.REMEMBERED, today, time))
        assertEquals(
            SpacedRepetition.Schedule(0, today, false, 1, today.atTime(time)),
            SpacedRepetition.practice(fresh, Recall.FORGOT, today, time),
        )
        assertEquals(2, SpacedRepetition.practice(s(1, 0), Recall.REMEMBERED, today, time).level)
    }

    @Test fun man_hinh_khoa_lay_tu_dang_hoc_roi_moi_tu_moi() {
        val all = words.values.toList()
        val five = (0 until 5).associateWith { s(1, 2) }
        repeat(20) { assertTrue(LockScreenVocab.next(all, five, today, lastId = 9, rnd = Random(it))!!.id in 0 until 5) }
        // mới học 2 từ: xen từ chưa học
        repeat(20) { assertTrue(LockScreenVocab.next(all, mapOf(0 to s(1, 2), 1 to s(1, 2)), today, rnd = Random(it))!!.id > 1) }
    }

    @Test fun man_hinh_khoa_lay_trong_tu_tu_chon() {
        val picks = listOf(word(3), word(8))
        repeat(20) { assertEquals(8, LockScreenVocab.nextPicked(picks, emptyMap(), today, lastId = 3, rnd = Random(it))!!.id) }
        assertEquals(3, LockScreenVocab.nextPicked(listOf(word(3)), emptyMap(), today, lastId = 3)!!.id)
        assertNull(LockScreenVocab.nextPicked(emptyList(), emptyMap(), today))
    }

    @Test fun tim_tu_theo_tieng_anh_va_nghia() {
        val all = listOf(word(1, "abandon"), word(2, "band"), word(3, "Band"), VocabEntry(4, "leave", "Rời bỏ"))
        assertEquals(listOf(2, 3, 1), Vocab.search(all, "band", 10).map { it.id })
        assertEquals(listOf(4), Vocab.search(all, "rời", 10).map { it.id })
        assertTrue(Vocab.search(all, "  ", 10).isEmpty())
    }
}

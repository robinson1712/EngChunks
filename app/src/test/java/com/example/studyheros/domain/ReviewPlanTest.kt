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
    private val all = words.values.toList()
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, today.plusDays(next), mastered)
    private val masteredToday = SpacedRepetition.practice(s(3, 0), Recall.REMEMBERED, today, time)

    // AC-19
    @Test fun muc_nho_giam_dan_va_con_80_phan_tram_khi_den_han() {
        assertEquals(1.0, ForgettingCurve.retention(s(2, 7), today), 1e-9) // vừa ôn hôm nay
        for (lv in 0..3) assertEquals(0.8, ForgettingCurve.retention(s(lv, 0), today), 1e-9)
        assertTrue(ForgettingCurve.retention(s(1, -2), today) < ForgettingCurve.retention(s(1, -1), today))
    }

    // AC-19
    @Test fun cang_on_nhieu_cang_quen_cham() {
        // cùng trễ 3 ngày: mức cao vẫn nhớ hơn
        assertTrue(ForgettingCurve.retention(s(3, -3), today) > ForgettingCurve.retention(s(0, -3), today))
        assertEquals(1.0, ForgettingCurve.retention(masteredToday, today), 1e-9)
    }

    // AC-1
    @Test fun app_goi_y_xep_de_quen_nhat_truoc_va_bo_tu_chua_den_han() {
        val schedules = mapOf(1 to s(3, 0), 2 to s(0, -5), 3 to s(1, 2), 4 to masteredToday, 100 to s(0, -1))
        val q = ReviewPlan.smart(all + word(100, "chunk-a"), schedules, today)
        assertEquals(listOf("w2", "chunk-a", "w1"), q.map { it.text })
    }

    // AC-29
    @Test fun tien_do_cua_bo_tu_cu_khong_tinh_vao_so_can_on() {
        val schedules = mapOf(1 to s(0, 0), 5000 to s(0, -3))
        assertEquals(1, ReviewPlan.smart(all, schedules, today).size)
    }

    // AC-1
    @Test fun tu_chon_den_han_roi_tu_moi_roi_tu_con_nho() {
        val schedules = mapOf(1 to s(1, 2), 2 to s(0, -1))
        val q = ReviewPlan.picked(listOf(word(1), word(5), word(2)), schedules, today, Random(1))
        assertEquals(listOf(2, 5, 1), q.map { it.word.id })
        assertTrue(q[1].isNew)
    }

    @Test fun goi_y_tu_moi_on_dinh_va_bo_tu_da_hoc() {
        val a = ReviewPlan.suggestNew(all, setOf(1, 2, 3), 7, 10)
        assertEquals(a, ReviewPlan.suggestNew(all, setOf(1, 2, 3), 7, 10))
        assertEquals(10, a.size)
        assertFalse(a.any { it.id in setOf(1, 2, 3) })
    }

    // AC-9, AC-10, AC-13
    @Test fun on_som_hen_lai_tu_hom_nay_sai_thi_den_han_ngay() {
        val fresh = s(1, 2)
        assertEquals(
            SpacedRepetition.Schedule(1, today.plusDays(3), since = today.minusDays(1)),
            SpacedRepetition.practice(fresh, Recall.REMEMBERED, today, time),
        )
        assertEquals(
            SpacedRepetition.Schedule(0, today, false, 1, today.atTime(time)),
            SpacedRepetition.practice(fresh, Recall.FORGOT, today, time),
        )
        assertEquals(2, SpacedRepetition.practice(s(1, 0), Recall.REMEMBERED, today, time).level)
    }

    @Test fun man_hinh_khoa_lay_tu_dang_hoc_roi_moi_tu_moi() {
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
        val list = listOf(word(1, "abandon"), word(2, "band"), word(3, "Band"), VocabEntry(4, "leave", "Rời bỏ"))
        assertEquals(listOf(2, 3, 1), Vocab.search(list, "band", 10).map { it.id })
        assertEquals(listOf(4), Vocab.search(list, "rời", 10).map { it.id })
        assertTrue(Vocab.search(list, "  ", 10).isEmpty())
    }
}

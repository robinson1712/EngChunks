package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/** Thứ tự ôn và lý do hiện dưới tên từ (AC-11 tới AC-14, AC-20). */
class ReviewUrgencyTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Long) = today.plusDays(n)
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, day(next), mastered)
    private fun lapsed(n: Int, next: Long, lapsed: Long, at: LocalTime = time) =
        SpacedRepetition.Schedule(0, day(next), false, n, day(lapsed).atTime(at))

    private fun word(id: Int) = VocabEntry(id, "w$id", "nghĩa $id")
    private val words = (0 until 20).associateWith { word(it) }
    private fun card(id: String, x: SpacedRepetition.Schedule) = Flashcard(id, id, "nghĩa", "", x)

    private fun sorted(vararg x: SpacedRepetition.Schedule) = x.toList().sortedWith(ReviewPlan.urgency(today))

    // AC-11
    @Test fun tu_con_sai_dung_truoc_tu_tre_rat_lau() {
        val justWrong = lapsed(1, 0, 0)          // 60%
        val veryLate = s(0, -30)                 // 0,8^31, dưới 1%
        assertEquals(listOf(justWrong, veryLate), sorted(veryLate, justWrong))
        assertTrue(ReviewPlan.urgency(today).compare(justWrong, veryLate) < 0)
        assertTrue(ReviewPlan.urgency(today).compare(veryLate, justWrong) > 0)
    }

    // AC-12
    @Test fun trong_nhom_con_sai_do_nho_thap_dung_truoc() {
        val one = lapsed(1, 0, 0)
        val two = lapsed(2, 0, 0)
        val five = lapsed(5, 0, 0)
        assertEquals(listOf(five, two, one), sorted(one, five, two))
    }

    // AC-12
    @Test fun sai_hom_qua_nho_kem_hon_nen_dung_truoc_sai_hom_nay() {
        val yesterday = lapsed(1, -1, -1)        // 48%
        val now = lapsed(1, 0, 0)                // 60%
        assertEquals(listOf(yesterday, now), sorted(now, yesterday))
    }

    // AC-12
    @Test fun do_nho_bang_nhau_thi_sai_gan_day_hon_dung_truoc() {
        val morning = lapsed(2, 0, 0, LocalTime.of(8, 0))
        val evening = lapsed(2, 0, 0, LocalTime.of(20, 0))
        assertEquals(listOf(evening, morning), sorted(morning, evening))
        assertEquals(listOf(evening, morning), sorted(evening, morning))
    }

    // AC-12
    @Test fun trong_nhom_khong_sai_do_nho_thap_dung_truoc() {
        val onTime = s(1, 0)
        val late = s(0, -3)
        val veryLate = s(0, -30)
        assertEquals(listOf(veryLate, late, onTime), sorted(onTime, veryLate, late))
    }

    // AC-11, AC-13
    @Test fun app_goi_y_xep_tu_con_sai_len_dau() {
        val progress = mapOf(1 to s(0, -30), 2 to lapsed(1, 0, 0), 3 to lapsed(2, 0, 0))
        val q = ReviewPlan.smart(listOf(card("chunk-a", s(0, -20))), words, progress, today)
        assertEquals(listOf("w3", "w2", "w1", "chunk-a"), q.map { it.text })
    }

    // AC-11, AC-13
    @Test fun app_goi_y_xep_the_so_tay_con_sai_truoc_tu_vung_tre_lau() {
        val progress = mapOf(1 to s(0, -30))
        val q = ReviewPlan.smart(listOf(card("chunk-a", lapsed(1, 0, 0))), words, progress, today)
        assertEquals(listOf("chunk-a", "w1"), q.map { it.text })
    }

    // AC-1, AC-13
    @Test fun tu_vua_sai_co_ngay_trong_app_goi_y_va_so_can_on() {
        val x = SpacedRepetition.practice(s(3, 10), Recall.FORGOT, today, time)
        val progress = mapOf(1 to x)
        assertEquals(listOf("w1"), ReviewPlan.smart(emptyList(), words, progress, today).map { it.text })
        assertEquals(1, ReviewPlan.smartCount(emptySet(), words.values.toList(), progress, today))
    }

    // AC-13
    @Test fun tu_chon_nhom_den_han_xep_tu_con_sai_truoc() {
        val progress = mapOf(1 to s(0, -30), 2 to lapsed(1, 0, 0), 3 to lapsed(3, 0, 0), 4 to s(1, 2))
        val q = ReviewPlan.picked(listOf(word(1), word(2), word(4), word(5), word(3)), progress, today, Random(1))
        assertEquals(listOf(3, 2, 1, 5, 4), q.map { it.vocab!!.id })
    }

    // AC-13
    @Test fun man_hinh_khoa_lay_10_ung_vien_la_tu_con_sai_truoc_tu_tre_lau() {
        // 10 từ trễ rất lâu (id 0..9) và 10 từ vừa sai (id 10..19): chỉ 10 từ vừa sai được làm ứng viên
        val progress = (0 until 10).associateWith { s(0, -30) } + (10 until 20).associateWith { lapsed(1, 0, 0) }
        repeat(200) {
            val id = LockScreenVocab.next(words.values.toList(), progress, today, rnd = Random(it))!!.id
            assertTrue("chọn từ $id", id in 10 until 20)
        }
    }

    private fun assertMerged(cardSide: SpacedRepetition.Schedule, wordSide: SpacedRepetition.Schedule, expected: SpacedRepetition.Schedule) {
        val q = ReviewPlan.smart(listOf(card("vocab-1", cardSide)), words, mapOf(1 to wordSide), today)
        assertEquals(1, q.size)
        assertEquals("vocab-1", q[0].card!!.id)
        assertEquals(1, q[0].vocab!!.id)
        assertEquals(expected, q[0].schedule)
        assertEquals(1, ReviewPlan.smartCount(setOf("vocab-1"), words.values.toList(), mapOf(1 to wordSide), today))
    }

    // AC-14
    @Test fun muc_gop_lay_ben_the_khi_the_con_sai() {
        assertMerged(cardSide = lapsed(2, 0, 0), wordSide = s(0, -30), expected = lapsed(2, 0, 0))
    }

    // AC-14
    @Test fun muc_gop_lay_ben_tu_vung_khi_tu_vung_con_sai() {
        assertMerged(cardSide = s(0, -30), wordSide = lapsed(1, 0, 0), expected = lapsed(1, 0, 0))
    }

    // AC-14
    @Test fun muc_gop_khong_ben_nao_sai_lay_ben_nho_kem_hon() {
        assertMerged(cardSide = s(0, -3), wordSide = s(0, 0), expected = s(0, -3))
        assertMerged(cardSide = s(0, 0), wordSide = s(0, -3), expected = s(0, -3))
    }

    // AC-14
    @Test fun muc_gop_ca_hai_con_sai_lay_ben_sai_nhieu_hon() {
        assertMerged(cardSide = lapsed(1, 0, 0), wordSide = lapsed(3, 0, 0), expected = lapsed(3, 0, 0))
        assertMerged(cardSide = lapsed(3, 0, 0), wordSide = lapsed(1, 0, 0), expected = lapsed(3, 0, 0))
    }

    // AC-14, AC-11: mục gộp xếp theo bên gấp hơn
    @Test fun muc_gop_dung_vi_tri_theo_ben_gap_hon() {
        val progress = mapOf(1 to s(1, 0), 2 to lapsed(1, 0, 0))
        val q = ReviewPlan.smart(listOf(card("vocab-1", lapsed(2, 0, 0))), words, progress, today)
        assertEquals(listOf("w1", "w2"), q.map { it.text })
    }

    // AC-20
    @Test fun ly_do_tu_con_sai_ghi_so_lan() {
        for (n in 1..4) assertEquals("Sai $n lần", ReviewPlan.reason(lapsed(n, 0, 0), today))
    }

    // AC-20
    @Test fun ly_do_du_5_lan_ghi_sai_tu_5_lan() {
        assertEquals("Sai từ 5 lần", ReviewPlan.reason(lapsed(5, 0, 0), today))
    }

    // AC-20
    @Test fun ly_do_tu_con_sai_van_ghi_so_lan_du_tre_hay_hen_ngay_mai() {
        assertEquals("Sai 2 lần", ReviewPlan.reason(lapsed(2, -4, -4), today))
        assertEquals("Sai 2 lần", ReviewPlan.reason(lapsed(2, 1, 0), today))
    }

    // AC-20
    @Test fun ly_do_tu_khong_sai_theo_ngay_on() {
        assertEquals("Đến hạn hôm nay", ReviewPlan.reason(s(1, 0), today))
        assertEquals("Trễ 1 ngày", ReviewPlan.reason(s(1, -1), today))
        assertEquals("Trễ 3 ngày", ReviewPlan.reason(s(1, -3), today))
        assertEquals("Ôn sau 1 ngày", ReviewPlan.reason(s(0, 1), today))
        assertEquals("Ôn sau 14 ngày", ReviewPlan.reason(s(3, 14), today))
    }

    // AC-20
    @Test fun ly_do_tu_da_thuoc() {
        assertEquals("Đã thuộc", ReviewPlan.reason(s(3, 0, mastered = true), today))
        assertEquals("Đã thuộc", ReviewPlan.reason(s(3, -40, mastered = true), today))
    }
}

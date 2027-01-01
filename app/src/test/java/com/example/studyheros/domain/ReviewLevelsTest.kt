package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Việc 106: chia từ theo mức cho biểu đồ "Mức ghi nhớ" và chữ ngày ôn trong bảng từ của mỗi mức. */
class ReviewLevelsTest {
    private val today = LocalDate.of(2027, 1, 1)
    private fun word(id: Int, w: String = "w$id") = VocabEntry(id, w, "nghĩa $id")
    private fun s(level: Int, next: Long) = SpacedRepetition.Schedule(level, today.plusDays(next))

    /** Từ đã thuộc, nhớ lần cuối cách đây [days] ngày. */
    private fun mastered(days: Long) = SpacedRepetition.Schedule(3, today.minusDays(days), mastered = true)
    private fun texts(levels: List<List<ReviewItem>>) = levels.map { l -> l.map { it.text } }

    @Test fun moi_tu_nam_dung_muc_cua_no() {
        val schedules = mapOf(1 to s(0, 1), 2 to s(1, 3), 3 to s(2, 7), 4 to s(3, 14), 5 to mastered(0), 6 to s(0, 1))
        val levels = ReviewPlan.byLevel((1..6).map { word(it) }, schedules)
        assertEquals(listOf(listOf("w1", "w6"), listOf("w2"), listOf("w3"), listOf("w4"), listOf("w5")), texts(levels))
    }

    @Test fun chua_hoc_tu_nao_thi_van_du_nam_nhom_rong() {
        assertEquals(List(5) { emptyList<String>() }, texts(ReviewPlan.byLevel(listOf(word(1)), emptyMap())))
        assertEquals(5, ReviewPlan.byLevel(emptyList(), emptyMap()).size)
    }

    @Test fun tu_da_thuoc_khong_bi_dem_o_lv4() {
        val levels = ReviewPlan.byLevel(listOf(word(1)), mapOf(1 to mastered(10)))
        assertTrue(levels[3].isEmpty())
        assertEquals(1, levels[4].size)
    }

    @Test fun bo_tu_chua_hoc_va_tien_do_cua_tu_khong_con() {
        val levels = ReviewPlan.byLevel(listOf(word(1), word(2)), mapOf(1 to s(0, 1), 99 to s(0, 1)))
        assertEquals(listOf("w1"), levels.flatten().map { it.text })
    }

    @Test fun tu_lap_lai_chi_dem_mot_lan() {
        assertEquals(1, ReviewPlan.byLevel(listOf(word(1), word(1)), mapOf(1 to s(0, 1)))[0].size)
    }

    @Test fun den_han_som_dung_truoc_cung_ngay_thi_theo_bang_chu_cai() {
        val words = listOf(word(1, "zoo"), word(2, "Banana"), word(3, "apple"), word(4, "late"))
        val levels = ReviewPlan.byLevel(words, mapOf(1 to s(1, 0), 2 to s(1, 3), 3 to s(1, 3), 4 to s(1, -2)))
        assertEquals(listOf("late", "zoo", "apple", "Banana"), levels[1].map { it.text })
    }

    @Test fun nhom_da_thuoc_xep_theo_ngay_nhac_lai() {
        val levels = ReviewPlan.byLevel(listOf(word(1), word(2)), mapOf(1 to mastered(5), 2 to mastered(50)))
        assertEquals(listOf("w2", "w1"), levels[4].map { it.text })
    }

    @Test fun chu_ngay_on_cua_tu_dang_hoc() {
        assertEquals("Trễ 2 ngày", ReviewPlan.dueText(s(1, -2), today))
        assertEquals("Đến hạn hôm nay", ReviewPlan.dueText(s(1, 0), today))
        assertEquals("Ôn sau 1 ngày", ReviewPlan.dueText(s(0, 1), today))
    }

    @Test fun tu_con_lan_sai_van_hien_ngay_on() {
        val wrong = SpacedRepetition.practice(s(1, 2), Recall.FORGOT, today)
        assertEquals("Đến hạn hôm nay", ReviewPlan.dueText(wrong, today))
        assertEquals("Sai 1 lần", ReviewPlan.reason(wrong, today)) // màn Ôn tập giữ chữ cũ
    }

    @Test fun tu_da_thuoc_dem_60_ngay_tu_lan_nho_cuoi() {
        assertEquals("Ôn sau 60 ngày", ReviewPlan.dueText(mastered(0), today))
        assertEquals("Ôn sau 1 ngày", ReviewPlan.dueText(mastered(59), today))
        assertEquals("Đến hạn hôm nay", ReviewPlan.dueText(mastered(60), today))
        assertEquals("Trễ 3 ngày", ReviewPlan.dueText(mastered(63), today))
    }
}

package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Lịch ôn khi có số lần sai (AC-1 tới AC-6). */
class LapseScheduleTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Long) = today.plusDays(n)

    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, day(next), mastered)

    /** Từ còn [n] lần sai, lần cuối vào ngày [lapsed] lúc 9:30. */
    private fun lapsed(n: Int, next: Long, lapsed: Long) =
        SpacedRepetition.Schedule(0, day(next), false, n, day(lapsed).atTime(time))

    private fun review(x: SpacedRepetition.Schedule, r: Recall, on: LocalDate = today) = SpacedRepetition.review(x, r, on, time)
    private fun practice(x: SpacedRepetition.Schedule, r: Recall, on: LocalDate = today) = SpacedRepetition.practice(x, r, on, time)
    private fun drill(x: SpacedRepetition.Schedule, r: Recall, on: LocalDate = today) = SpacedRepetition.drill(x, r, on, time)

    // AC-1
    @Test fun sai_o_bat_ky_muc_nao_ve_muc_0_den_han_ngay_va_cong_mot_lan() {
        val starts = listOf(SpacedRepetition.NEW, s(0, 0), s(1, 2), s(2, -3), s(3, 10), s(3, -5, mastered = true))
        for (start in starts) {
            for (r in listOf(review(start, Recall.FORGOT), practice(start, Recall.FORGOT), drill(start, Recall.FORGOT))) {
                assertEquals(lapsed(1, 0, 0), r)
                assertTrue(SpacedRepetition.isDue(r, today))
                assertFalse(r.isNew)
            }
        }
    }

    // AC-1
    @Test fun sai_lan_thu_nam_la_5_sai_them_van_la_5() {
        var x = s(2, 0)
        for (n in 1..5) {
            x = review(x, Recall.FORGOT)
            assertEquals(n, x.lapses)
        }
        x = review(x, Recall.FORGOT)
        assertEquals(5, x.lapses)
        x = review(x, Recall.FORGOT)
        assertEquals(lapsed(5, 0, 0), x)
    }

    // AC-1
    @Test fun sai_lai_thi_luc_sai_la_lan_moi_nhat_ke_ca_khi_da_toi_da() {
        val later = LocalTime.of(20, 15)
        val r = SpacedRepetition.review(lapsed(5, -2, -2), Recall.FORGOT, today, later)
        assertEquals(5, r.lapses)
        assertEquals(today.atTime(later), r.lapsedAt)
        assertEquals(today, r.nextReview)
    }

    // AC-2
    @Test fun nho_tu_con_nhieu_lan_sai_go_mot_lan_va_giu_luc_sai_cu() {
        assertEquals(lapsed(2, 1, -1), review(lapsed(3, -1, -1), Recall.REMEMBERED))
        assertEquals(lapsed(4, 1, 0), practice(lapsed(5, 0, 0), Recall.REMEMBERED))
    }

    // AC-2
    @Test fun nho_tu_con_mot_lan_sai_thi_het_sai_nhung_chua_len_muc() {
        val r = practice(lapsed(1, 0, 0), Recall.REMEMBERED)
        assertEquals(s(0, 1), r)
        assertNull(r.lapsedAt)
    }

    // AC-2, AC-3: sai 3 lần, ôn đúng qua nhiều ngày tới khi lên mức và thuộc
    @Test fun sai_ba_lan_go_dan_qua_cac_ngay_roi_moi_len_muc() {
        var x = s(2, 0)
        repeat(3) { x = practice(x, Recall.FORGOT) }
        assertEquals(lapsed(3, 0, 0), x)

        x = practice(x, Recall.REMEMBERED)
        assertEquals(lapsed(2, 1, 0), x)
        // AC-5: chưa đến hạn thì ôn thêm không gỡ tiếp
        assertEquals(x, practice(x, Recall.REMEMBERED))

        x = practice(x, Recall.REMEMBERED, day(1))
        assertEquals(lapsed(1, 2, 0), x)
        x = practice(x, Recall.REMEMBERED, day(2))
        assertEquals(s(0, 3), x)
        x = practice(x, Recall.REMEMBERED, day(3))
        assertEquals(s(1, 6), x)
        x = practice(x, Recall.REMEMBERED, day(6))
        assertEquals(s(2, 13), x)
        x = practice(x, Recall.REMEMBERED, day(13))
        assertEquals(s(3, 27), x)
        x = practice(x, Recall.REMEMBERED, day(27))
        assertTrue(x.mastered)
        assertEquals(day(27), x.nextReview)
    }

    // AC-4
    @Test fun chua_chac_ve_muc_0_on_ngay_mai_va_giu_so_lan_sai() {
        assertEquals(lapsed(3, 1, -2), review(lapsed(3, -2, -2), Recall.SHAKY))
        assertEquals(s(0, 1), review(s(2, 0), Recall.SHAKY))
        assertEquals(s(0, 1), review(s(3, -5, mastered = true), Recall.SHAKY))
        assertEquals(s(0, 1), review(SpacedRepetition.NEW, Recall.SHAKY))
        assertEquals(s(0, 1), practice(s(2, 4), Recall.SHAKY))
    }

    // AC-5
    @Test fun on_them_nho_tu_chua_den_han_khong_doi_gi() {
        for (x in listOf(s(0, 1), s(2, 4), s(3, -5, mastered = true), lapsed(2, 1, 0))) {
            assertEquals(x, practice(x, Recall.REMEMBERED))
        }
    }

    // AC-6
    @Test fun luyen_the_nho_hoac_chua_chac_tu_sai_hom_nay_khong_doi_lich() {
        val justWrong = lapsed(2, 0, 0)
        assertEquals(justWrong, drill(justWrong, Recall.REMEMBERED))
        assertEquals(justWrong, drill(justWrong, Recall.SHAKY))
        // đã gỡ một lần trong Ôn tập nhưng vẫn là sai trong hôm nay
        val partly = lapsed(1, 1, 0)
        assertEquals(partly, drill(partly, Recall.REMEMBERED))
        assertEquals(partly, drill(partly, Recall.SHAKY))
    }

    // AC-6
    @Test fun luyen_the_sai_them_tu_da_sai_hom_nay_van_cong() {
        assertEquals(lapsed(3, 0, 0), drill(lapsed(2, 0, 0), Recall.FORGOT))
        assertEquals(lapsed(5, 0, 0), drill(lapsed(5, 0, 0), Recall.FORGOT))
    }

    // AC-6, AC-2: sai hôm qua thì hôm nay làm đúng được gỡ
    @Test fun luyen_the_tu_sai_hom_qua_nho_thi_go_mot_lan() {
        assertEquals(lapsed(1, 1, -1), drill(lapsed(2, -1, -1), Recall.REMEMBERED))
        assertEquals(lapsed(2, 1, -1), drill(lapsed(2, -1, -1), Recall.SHAKY))
    }

    // AC-6, AC-5
    @Test fun luyen_the_tu_khong_sai_hom_nay_tinh_nhu_on_them() {
        assertEquals(s(2, 4), drill(s(2, 4), Recall.REMEMBERED))
        assertEquals(s(2, 7), drill(s(1, 0), Recall.REMEMBERED))
        assertEquals(s(1, 3), drill(SpacedRepetition.NEW, Recall.REMEMBERED))
        assertEquals(s(0, 1), drill(s(2, 4), Recall.SHAKY))
    }

    // AC-6: phiên mới ("Ôn tiếp") dùng practice nên gỡ được ngay trong ngày
    @Test fun on_tiep_trong_ngay_nho_tu_vua_sai_thi_go_mot_lan() {
        assertEquals(lapsed(1, 1, 0), practice(lapsed(2, 0, 0), Recall.REMEMBERED))
    }

    // AC-1
    @Test fun lapsedOn_chi_dung_voi_ngay_cua_lan_sai() {
        val x = review(s(1, 0), Recall.FORGOT)
        assertTrue(x.lapsedOn(today))
        assertFalse(x.lapsedOn(day(-1)))
        assertFalse(x.lapsedOn(day(1)))
    }
}

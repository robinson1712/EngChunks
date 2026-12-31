package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Lịch ôn khi có số lần sai (AC-1 tới AC-6 của việc 86, sửa theo AC-8 tới AC-18 của việc 88). */
class LapseScheduleTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Long) = today.plusDays(n)

    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, day(next), mastered)

    /** Từ ở mức 0 còn [n] lần sai, lần cuối vào ngày [lapsed] lúc 9:30. */
    private fun lapsed(n: Int, next: Long, lapsed: Long) =
        SpacedRepetition.Schedule(0, day(next), false, n, day(lapsed).atTime(time))

    private fun practice(x: SpacedRepetition.Schedule?, r: Recall, on: LocalDate = today) = SpacedRepetition.practice(x, r, on, time)
    private fun drill(x: SpacedRepetition.Schedule?, r: Recall, on: LocalDate = today) = SpacedRepetition.drill(x, r, on, time)

    // AC-8, AC-13 (việc 88): lùi một mức (mức 0 giữ 0, "Đã thuộc" về mức 3), đến hạn hôm nay, 1 lần sai
    @Test fun sai_lan_dau_lui_mot_muc_den_han_ngay_va_cong_mot_lan() {
        val starts = listOf(
            null to 0, s(0, 0) to 0, s(1, 2) to 0, s(2, -3) to 1, s(3, 10) to 2, s(3, -5, mastered = true) to 3,
        )
        for ((start, level) in starts) {
            for (r in listOf(practice(start, Recall.FORGOT), drill(start, Recall.FORGOT))) {
                assertEquals(lapsed(1, 0, 0).copy(level = level), r)
                assertTrue(SpacedRepetition.isDue(r, today))
            }
        }
    }

    // AC-13, AC-14 (việc 88)
    @Test fun sai_lan_thu_nam_la_5_sai_them_van_la_5() {
        var x = s(2, 0)
        for (n in 1..5) {
            x = practice(x, Recall.FORGOT)
            assertEquals(n, x.lapses)
        }
        x = practice(x, Recall.FORGOT)
        assertEquals(5, x.lapses)
        x = practice(x, Recall.FORGOT)
        assertEquals(lapsed(5, 0, 0), x)
    }

    // AC-14 (việc 88)
    @Test fun sai_lai_thi_luc_sai_la_lan_moi_nhat_ke_ca_khi_da_toi_da() {
        val later = LocalTime.of(20, 15)
        val r = SpacedRepetition.practice(lapsed(5, -2, -2), Recall.FORGOT, today, later)
        assertEquals(5, r.lapses)
        assertEquals(today.atTime(later), r.lapsedAt)
        assertEquals(today, r.nextReview)
    }

    // AC-15 (việc 88)
    @Test fun nho_tu_con_nhieu_lan_sai_go_mot_lan_va_giu_luc_sai_cu() {
        assertEquals(lapsed(2, 1, -1), practice(lapsed(3, -1, -1), Recall.REMEMBERED))
        assertEquals(lapsed(4, 1, 0), practice(lapsed(5, 0, 0), Recall.REMEMBERED))
    }

    // AC-15 (việc 88)
    @Test fun nho_tu_con_mot_lan_sai_thi_het_sai_nhung_chua_len_muc() {
        val r = practice(lapsed(1, 0, 0), Recall.REMEMBERED)
        assertEquals(s(0, 1), r)
        assertNull(r.lapsedAt)
    }

    // AC-9, AC-12, AC-15, AC-18 (việc 88): sai 3 lần, ôn đúng qua nhiều ngày tới khi lên mức và thuộc
    @Test fun sai_ba_lan_go_dan_qua_cac_ngay_roi_moi_len_muc() {
        var x = s(2, 0)
        repeat(3) { x = practice(x, Recall.FORGOT) }
        assertEquals(lapsed(3, 0, 0), x)

        x = practice(x, Recall.REMEMBERED)
        assertEquals(lapsed(2, 1, 0), x)
        // AC-12 (việc 88): đã nhớ trong hôm nay thì ôn thêm không gỡ tiếp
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
        assertEquals(day(87), x.dueOn) // 27 + 60
    }

    // AC-16 (việc 88): lùi một mức, hẹn theo mức mới, giữ số lần sai
    @Test fun chua_chac_lui_mot_muc_hen_theo_muc_moi_va_giu_so_lan_sai() {
        assertEquals(lapsed(3, 1, -2), practice(lapsed(3, -2, -2), Recall.SHAKY)) // mức 0 giữ 0, +1
        assertEquals(s(1, 3), practice(s(2, 0), Recall.SHAKY)) // mức 1, +3
        assertEquals(s(3, 14), practice(s(3, -5, mastered = true), Recall.SHAKY)) // "Đã thuộc" về mức 3, +14
        assertEquals(s(0, 1), practice(null, Recall.SHAKY)) // AC-8
        assertEquals(s(1, 3), practice(s(2, 4), Recall.SHAKY))
    }

    // AC-10, AC-12, AC-18 (việc 88)
    @Test fun on_them_nho_tu_chua_den_han_giu_muc_va_hen_lai_tu_hom_nay() {
        // trả lời gần nhất là hôm nay (1 - 1 = 0, và sai hôm nay đã gỡ một lần): không đổi
        for (x in listOf(s(0, 1), lapsed(2, 1, 0))) {
            assertEquals(x, practice(x, Recall.REMEMBERED))
        }
        // mức 2 hẹn +4 (bắt đầu 4 - 7 = -3): hẹn lại 0 + 7
        assertEquals(s(2, 7).copy(since = day(-3)), practice(s(2, 4), Recall.REMEMBERED))
        // "Đã thuộc" nhớ lần cuối 5 ngày trước: vẫn thuộc, đếm lại 60 ngày
        val mastered = practice(s(3, -5), Recall.REMEMBERED, day(-5))
        val r = practice(mastered, Recall.REMEMBERED)
        assertTrue(r.mastered)
        assertEquals(0, r.lapses)
        assertEquals(day(60), r.dueOn)
    }

    // AC-17 (việc 88)
    @Test fun luyen_the_nho_hoac_chua_chac_tu_sai_hom_nay_khong_doi_lich() {
        val justWrong = lapsed(2, 0, 0)
        assertEquals(justWrong, drill(justWrong, Recall.REMEMBERED))
        assertEquals(justWrong, drill(justWrong, Recall.SHAKY))
        // đã gỡ một lần trong Ôn tập nhưng vẫn là sai trong hôm nay
        val partly = lapsed(1, 1, 0)
        assertEquals(partly, drill(partly, Recall.REMEMBERED))
        assertEquals(partly, drill(partly, Recall.SHAKY))
    }

    // AC-14, AC-17 (việc 88)
    @Test fun luyen_the_sai_them_tu_da_sai_hom_nay_van_cong() {
        assertEquals(lapsed(3, 0, 0), drill(lapsed(2, 0, 0), Recall.FORGOT))
        assertEquals(lapsed(5, 0, 0), drill(lapsed(5, 0, 0), Recall.FORGOT))
    }

    // AC-15, AC-16, AC-17 (việc 88): sai hôm qua thì hôm nay làm đúng được tính
    @Test fun luyen_the_tu_sai_hom_qua_nho_thi_go_mot_lan() {
        assertEquals(lapsed(1, 1, -1), drill(lapsed(2, -1, -1), Recall.REMEMBERED))
        assertEquals(lapsed(2, 1, -1), drill(lapsed(2, -1, -1), Recall.SHAKY))
    }

    // AC-8, AC-9, AC-10, AC-16 (việc 88)
    @Test fun luyen_the_tu_khong_sai_hom_nay_tinh_nhu_on_tap() {
        assertEquals(s(2, 7).copy(since = day(-3)), drill(s(2, 4), Recall.REMEMBERED)) // ôn sớm: 0 + 7
        assertEquals(s(2, 7), drill(s(1, 0), Recall.REMEMBERED)) // đến hạn: lên mức 2
        assertEquals(s(0, 1), drill(null, Recall.REMEMBERED)) // từ mới: mức 0, mai ôn
        assertEquals(s(1, 3), drill(s(2, 4), Recall.SHAKY)) // lùi về mức 1, +3
    }

    // AC-17 (việc 88): phiên mới ("Ôn tiếp") dùng practice nên gỡ được ngay trong ngày
    @Test fun on_tiep_trong_ngay_nho_tu_vua_sai_thi_go_mot_lan() {
        assertEquals(lapsed(1, 1, 0), practice(lapsed(2, 0, 0), Recall.REMEMBERED))
    }

    // AC-13 (việc 88)
    @Test fun lapsedOn_chi_dung_voi_ngay_cua_lan_sai() {
        val x = practice(s(1, 0), Recall.FORGOT)
        assertTrue(x.lapsedOn(today))
        assertFalse(x.lapsedOn(day(-1)))
        assertFalse(x.lapsedOn(day(1)))
    }
}

package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.pow

/** Độ nhớ theo số lần sai và số ngày (AC-7 tới AC-10 của việc 86; công thức giữ theo AC-19 của việc 88). */
class LapseRetentionTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Long) = today.plusDays(n)
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, day(next), mastered)
    private fun lapsed(n: Int, next: Long, lapsed: Long) =
        SpacedRepetition.Schedule(0, day(next), false, n, day(lapsed).atTime(time))

    private fun r(x: SpacedRepetition.Schedule, on: LocalDate = today) = ForgettingCurve.retention(x, on)
    private fun pct(x: SpacedRepetition.Schedule, on: LocalDate = today) = ForgettingCurve.percent(x, on)

    // AC-8, AC-19 (việc 88)
    @Test fun vua_sai_1_den_5_lan_con_60_36_22_13_8_phan_tram() {
        var x = s(2, 0)
        for (expected in listOf(60, 36, 22, 13, 8)) {
            x = SpacedRepetition.practice(x, Recall.FORGOT, today, time)
            assertEquals(expected, pct(x))
        }
    }

    // AC-8, AC-19 (việc 88)
    @Test fun sai_mot_lan_de_them_mot_ngay_con_48_phan_tram() {
        assertEquals(48, pct(lapsed(1, 0, 0), day(1)))
        assertEquals(0.48, r(lapsed(1, 0, 0), day(1)), 1e-9)
    }

    // AC-7, AC-19 (việc 88): lần trả lời gần nhất không sớm hơn ngày sai
    @Test fun tu_sai_ba_ngay_truoc_chua_on_tinh_tu_ngay_sai() {
        // 0,6 × 0,8^3 = 0,3072
        assertEquals(0.3072, r(lapsed(1, -3, -3)), 1e-9)
    }

    // AC-7, AC-19 (việc 88): ôn (chưa chắc) sau ngày sai thì tính từ lần ôn
    @Test fun tu_con_sai_vua_on_lai_hom_nay_tinh_tu_hom_nay() {
        assertEquals(0.6, r(lapsed(1, 1, -3)), 1e-9)
    }

    // AC-9, AC-15, AC-19 (việc 88)
    @Test fun vua_go_mot_lan_sai_hien_36_phan_tram_va_ngay_mai_29() {
        val x = SpacedRepetition.practice(lapsed(3, -1, -1), Recall.REMEMBERED, today, time)
        assertEquals(36, pct(x))
        assertEquals(29, pct(x, day(1)))
    }

    // AC-7, AC-19 (việc 88)
    @Test fun khoang_on_1_3_7_14_ngay_tre_them_mot_khoang_con_64_phan_tram() {
        for ((level, interval) in listOf(0 to 1L, 1 to 3L, 2 to 7L, 3 to 14L)) {
            assertEquals(0.64, r(s(level, -interval)), 1e-9)
        }
    }

    // AC-7, AC-19 (việc 88)
    @Test fun tre_le_ngay_tinh_theo_ti_le_voi_khoang_on() {
        // mức 1: ngày ôn cách 2 ngày trước, trả lời gần nhất 5 ngày trước
        assertEquals(0.8.pow(5.0 / 3.0), r(s(1, -2)), 1e-9)
    }

    // AC-7, AC-18, AC-19 (việc 88): 0,8^(số ngày từ lần nhớ cuối / 60)
    @Test fun da_thuoc_dung_khoang_60_ngay_tinh_tu_lan_nho_cuoi() {
        val mastered = SpacedRepetition.practice(s(3, 0), Recall.REMEMBERED, today, time)
        assertEquals(1.0, r(mastered), 1e-9)
        assertEquals(0.8.pow(0.5), r(mastered, day(30)), 1e-9)
        assertEquals(0.8, r(mastered, day(60)), 1e-9)
        assertEquals(0.64, r(mastered, day(120)), 1e-9)
    }

    // AC-10, AC-19 (việc 88)
    @Test fun khong_sai_lan_nao_vua_on_100_dung_han_80() {
        assertEquals(100, pct(s(1, 3)))
        assertEquals(80, pct(s(1, 0)))
        assertEquals(80, pct(s(3, 0)))
    }

    // AC-10, AC-15, AC-19 (việc 88): gỡ hết lần sai thì trở lại công thức thường
    @Test fun go_het_lan_sai_thi_hien_100_phan_tram() {
        val x = SpacedRepetition.practice(lapsed(1, 0, 0), Recall.REMEMBERED, today, time)
        assertEquals(100, pct(x))
        assertEquals(80, pct(x, day(1)))
    }
}

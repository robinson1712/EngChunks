package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ôn sớm, ôn lặp trong ngày, "Đã thuộc" và XP (AC-10 tới AC-12, AC-16 tới AC-19, AC-33). */
class EarlyReviewTest {
    private val d = LocalDate.of(2026, 12, 10)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Long) = d.plusDays(n)
    private fun s(level: Int, next: Long, since: Long? = null) =
        SpacedRepetition.Schedule(level, day(next), since = since?.let { day(it) })
    private fun lapsed(level: Int, n: Int, next: Long, at: Long) =
        SpacedRepetition.Schedule(level, day(next), false, n, day(at).atTime(time))

    private fun practice(x: SpacedRepetition.Schedule?, r: Recall, on: Long = 0) =
        SpacedRepetition.practice(x, r, day(on), time)
    private fun drill(x: SpacedRepetition.Schedule?, r: Recall, on: Long = 0) =
        SpacedRepetition.drill(x, r, day(on), time)

    /** "Đã thuộc", lần nhớ cuối là ngày [on]. */
    private fun masteredOn(on: Long) = practice(s(3, on), Recall.REMEMBERED, on)

    // AC-10: mức 1 hẹn d+2, nhớ hôm nay thì hẹn d+3, mức bắt đầu từ d-1
    @Test fun on_som_ma_nho_thi_giu_muc_va_hen_lai_tu_hom_nay() {
        assertEquals(s(1, 3, since = -1), practice(s(1, 2), Recall.REMEMBERED))
    }

    // AC-10
    @Test fun on_som_ma_nho_thi_giu_so_lan_sai() {
        val r = practice(lapsed(1, 2, 2, -1), Recall.REMEMBERED)
        assertEquals(1, r.level)
        assertEquals(2, r.lapses)
        assertEquals(day(-1).atTime(time), r.lapsedAt)
        assertEquals(day(3), r.nextReview)
    }

    // AC-10
    @Test fun on_som_khong_bao_gio_keo_ngay_on_som_lai() {
        assertFalse(practice(s(1, 10), Recall.REMEMBERED).nextReview.isBefore(day(10)))
    }

    // AC-11: mức 1 bắt đầu d, ôn d+1 và d+2 chưa đủ 3 ngày, d+3 thì lên mức 2 (hẹn d+10)
    @Test fun on_som_lien_tiep_du_khoang_on_thi_len_muc() {
        val first = practice(s(1, 3), Recall.REMEMBERED, 1)
        assertEquals(s(1, 4, since = 0), first)
        val second = practice(first, Recall.REMEMBERED, 2)
        assertEquals(s(1, 5, since = 0), second)
        assertEquals(s(2, 10), practice(second, Recall.REMEMBERED, 3))
    }

    // AC-11
    @Test fun du_khoang_on_dung_ngay_thi_san_sang_thieu_mot_ngay_thi_chua() {
        val x = s(1, 5, since = 0)
        assertFalse(SpacedRepetition.isReady(x, day(2)))
        assertTrue(SpacedRepetition.isReady(x, day(3)))
        assertFalse(SpacedRepetition.isDue(x, day(3)))
    }

    // AC-11: không có since thì tính từ lần trả lời gần nhất (d+4-7 = d-3), đủ 7 ngày vào d+4
    @Test fun chua_luu_ngay_bat_dau_muc_thi_lay_ngay_tra_loi_gan_nhat() {
        assertFalse(SpacedRepetition.isReady(s(2, 4), day(0)))
        assertFalse(SpacedRepetition.isReady(s(2, 4), day(3)))
        assertTrue(SpacedRepetition.isReady(s(2, 4), day(4)))
    }

    // AC-11
    @Test fun tu_den_han_thi_san_sang() {
        assertTrue(SpacedRepetition.isReady(s(1, 0), d))
        assertTrue(SpacedRepetition.isReady(s(1, -5), d))
    }

    // AC-11, AC-15: đủ khoảng ôn thì lần nhớ sớm gỡ được một lần sai, rồi đếm lại
    @Test fun du_khoang_on_thi_nho_som_go_mot_lan_sai_va_dem_lai() {
        val x = lapsed(1, 1, 2, -4).copy(since = day(-3))
        assertEquals(s(1, 3), practice(x, Recall.REMEMBERED))
    }

    // AC-11, AC-16
    @Test fun chua_chac_thi_dem_lai_ngay_bat_dau_muc() {
        val r = practice(s(2, 2, since = -20), Recall.SHAKY)
        assertEquals(s(1, 3), r)
        assertNull(r.since)
        assertFalse(SpacedRepetition.isReady(r, day(2)))
    }

    // AC-12
    @Test fun nho_them_lan_nua_sau_khi_len_muc_cung_ngay_thi_khong_doi() {
        val up = practice(s(1, 0), Recall.REMEMBERED)
        assertEquals(s(2, 7), up)
        assertEquals(up, practice(up, Recall.REMEMBERED))
        assertEquals(up, drill(up, Recall.REMEMBERED))
    }

    // AC-12
    @Test fun nho_them_lan_nua_sau_on_som_cung_ngay_thi_khong_doi() {
        val once = practice(s(1, 2), Recall.REMEMBERED)
        assertEquals(once, practice(once, Recall.REMEMBERED))
    }

    // AC-12, AC-15: sau chưa chắc (mức 1, hẹn d+3) mà nhớ thì không đổi
    @Test fun nho_sau_khi_chua_chac_cung_ngay_thi_khong_doi() {
        val shaky = practice(s(2, 0), Recall.SHAKY)
        assertEquals(shaky, practice(shaky, Recall.REMEMBERED))
    }

    // AC-12, AC-13, AC-15: mức 2, sai thì mức 1; nhớ thì gỡ và hẹn d+3; nhớ nữa không đổi
    @Test fun sai_xen_giua_thi_tinh_lai_tu_lan_sai() {
        val up = practice(s(1, 0), Recall.REMEMBERED)
        val wrong = practice(up, Recall.FORGOT)
        assertEquals(lapsed(1, 1, 0, 0), wrong)
        val fixed = practice(wrong, Recall.REMEMBERED)
        assertEquals(s(1, 3), fixed)
        assertEquals(fixed, practice(fixed, Recall.REMEMBERED))
    }

    // AC-16
    @Test fun chua_chac_lui_mot_muc_va_hen_theo_muc_moi() {
        assertEquals(s(2, 7), practice(s(3, 0), Recall.SHAKY))
        assertEquals(s(0, 1), practice(s(1, 0), Recall.SHAKY))
        assertEquals(s(0, 1), practice(s(0, 0), Recall.SHAKY))
    }

    // AC-16
    @Test fun chua_chac_giu_so_lan_sai_va_luc_sai() {
        val r = practice(lapsed(2, 3, -1, -1), Recall.SHAKY)
        assertEquals(1, r.level)
        assertEquals(day(3), r.nextReview)
        assertEquals(3, r.lapses)
        assertEquals(day(-1).atTime(time), r.lapsedAt)
    }

    // AC-16, AC-18
    @Test fun da_thuoc_ma_chua_chac_thi_ve_muc_3() {
        assertEquals(s(3, 14), practice(masteredOn(-60), Recall.SHAKY))
    }

    // AC-16: d+7-7 = d, hôm nay đã trả lời
    @Test fun hom_nay_da_nho_thi_chua_chac_khong_doi_gi() {
        val x = s(2, 7)
        assertEquals(x, practice(x, Recall.SHAKY))
    }

    // AC-16
    @Test fun hom_nay_da_sai_thi_chua_chac_khong_doi_gi() {
        val x = lapsed(1, 1, 0, 0)
        assertEquals(x, practice(x, Recall.SHAKY))
        assertEquals(x, drill(x, Recall.SHAKY))
    }

    // AC-16
    @Test fun hom_nay_da_chua_chac_thi_chua_chac_nua_khong_doi() {
        val once = practice(s(3, 0), Recall.SHAKY)
        assertEquals(once, practice(once, Recall.SHAKY))
    }

    // AC-17
    @Test fun drill_tu_da_sai_hom_nay_ma_dung_thi_giu_nguyen() {
        val x = lapsed(1, 2, 0, 0)
        assertEquals(x, drill(x, Recall.REMEMBERED))
        assertEquals(x, drill(x, Recall.SHAKY))
        assertTrue(SpacedRepetition.isDue(x, d))
    }

    // AC-17, AC-15
    @Test fun drill_tu_sai_tu_hom_qua_ma_nho_thi_go_nhu_on_tap() {
        assertEquals(s(0, 1), drill(lapsed(0, 1, -1, -1), Recall.REMEMBERED))
    }

    // AC-17, AC-14: sai nữa trong drill vẫn tính
    @Test fun drill_sai_tiep_trong_ngay_van_tinh() {
        assertEquals(lapsed(0, 2, 0, 0), drill(lapsed(1, 1, 0, 0), Recall.FORGOT))
    }

    // AC-18
    @Test fun da_thuoc_den_han_dung_60_ngay_sau_lan_nho_cuoi() {
        val x = masteredOn(0)
        assertTrue(x.mastered)
        assertEquals(day(0), x.lastAnswered)
        assertEquals(day(60), x.dueOn)
        assertFalse(SpacedRepetition.isDue(x, day(59)))
        assertTrue(SpacedRepetition.isDue(x, day(60)))
        assertTrue(SpacedRepetition.isDue(x, day(61)))
    }

    // AC-18
    @Test fun da_thuoc_den_han_ma_nho_thi_van_da_thuoc_va_dem_lai_60_ngay() {
        val r = practice(masteredOn(-60), Recall.REMEMBERED)
        assertTrue(r.mastered)
        assertEquals(day(60), r.dueOn)
        assertEquals(100, ForgettingCurve.percent(r, d))
    }

    // AC-18
    @Test fun da_thuoc_tu_on_som_ma_nho_cung_ve_100_phan_tram() {
        val r = practice(masteredOn(-10), Recall.REMEMBERED)
        assertTrue(r.mastered)
        assertEquals(day(60), r.dueOn)
        assertEquals(100, ForgettingCurve.percent(r, d))
    }

    // AC-19
    @Test fun dung_ngay_den_han_con_80_phan_tram() {
        assertEquals(80, ForgettingCurve.percent(s(2, 0), d))
        assertEquals(80, ForgettingCurve.percent(masteredOn(-60), d))
    }

    // AC-19: 0,6 và 0,6 x 0,8
    @Test fun con_lan_sai_thi_do_nho_giam_theo_so_lan_sai() {
        assertEquals(0.6, ForgettingCurve.retention(lapsed(0, 1, 0, 0), d), 1e-9)
        assertEquals(0.48, ForgettingCurve.retention(lapsed(0, 1, -1, -1), d), 1e-9)
    }

    // AC-10, AC-11
    @Test fun ngay_den_han_cua_tu_chua_thuoc_la_ngay_on() {
        assertEquals(day(5), s(1, 5, since = 0).dueOn)
    }

    // AC-19: lần trả lời gần nhất = ngày ôn - khoảng ôn
    @Test fun lan_tra_loi_gan_nhat_suy_tu_ngay_on() {
        assertEquals(day(1), s(0, 2).lastAnswered)
        assertEquals(day(-2), s(1, 1).lastAnswered)
        assertEquals(day(-3), s(2, 4).lastAnswered)
        assertEquals(day(-10), s(3, 4).lastAnswered)
    }

    // AC-19: mức 2 vừa sai hôm nay: d-7 sớm hơn ngày sai nên lấy ngày sai
    @Test fun con_lan_sai_thi_lan_tra_loi_gan_nhat_khong_som_hon_ngay_sai() {
        assertEquals(d, lapsed(2, 1, 0, 0).lastAnswered)
        assertEquals(d, lapsed(1, 1, 3, -5).lastAnswered)
    }

    // AC-33
    @Test fun tu_chua_tung_co_lich_duoc_xp() {
        assertTrue(SpacedRepetition.earnsXp(null, d))
    }

    // AC-33
    @Test fun tu_den_han_duoc_xp() {
        assertTrue(SpacedRepetition.earnsXp(s(1, 0), d))
        assertTrue(SpacedRepetition.earnsXp(s(1, -1), d))
        assertTrue(SpacedRepetition.earnsXp(masteredOn(-60), d))
    }

    // AC-33, AC-11
    @Test fun on_som_du_khoang_on_duoc_xp() {
        assertTrue(SpacedRepetition.earnsXp(s(1, 2, since = -3), d))
    }

    // AC-33
    @Test fun on_som_khong_co_xp() {
        assertFalse(SpacedRepetition.earnsXp(s(1, 1), d))
        assertFalse(SpacedRepetition.earnsXp(s(1, 2, since = -2), d))
        assertFalse(SpacedRepetition.earnsXp(masteredOn(-59), d))
    }

    // AC-33
    @Test fun on_lap_trong_ngay_khong_co_xp() {
        assertFalse(SpacedRepetition.earnsXp(practice(s(1, 0), Recall.REMEMBERED), d))
    }

    // AC-33
    @Test fun tu_da_sai_hom_nay_khong_co_xp() {
        assertFalse(SpacedRepetition.earnsXp(lapsed(1, 1, 0, 0), d))
    }
}

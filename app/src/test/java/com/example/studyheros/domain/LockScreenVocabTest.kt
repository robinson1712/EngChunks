package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class LockScreenVocabTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun word(id: Int, w: String = "w$id") = VocabEntry(id, w, "nghĩa $id")
    private val words = (0 until 10).map { word(it) }

    @Test fun uu_tien_tu_den_han_on() {
        val progress = (0 until 10).associateWith { SpacedRepetition.Schedule(1, today.plusDays(3)) } +
            (7 to SpacedRepetition.Schedule(1, today.minusDays(1)))
        repeat(20) { assertEquals(7, LockScreenVocab.next(words, progress, today, rnd = Random(it))!!.id) }
    }

    @Test fun khong_lap_lai_tu_vua_hien() {
        val progress = mapOf(3 to SpacedRepetition.Schedule(1, today))
        repeat(20) { assertNotEquals(3, LockScreenVocab.next(words, progress, today, lastId = 3, rnd = Random(it))!!.id) }
    }

    @Test fun da_thuoc_het_van_co_tu() {
        val progress = words.associate { it.id to SpacedRepetition.Schedule(4, today, mastered = true) }
        repeat(20) { assertNotEquals(5, LockScreenVocab.next(words, progress, today, lastId = 5, rnd = Random(it))!!.id) }
    }

    @Test fun bo_tu_rong_tra_null() {
        assertNull(LockScreenVocab.next(emptyList(), emptyMap(), today))
    }

    @Test fun mot_tu_duy_nhat_van_hien() {
        assertEquals(0, LockScreenVocab.next(listOf(word(0)), emptyMap(), today, lastId = 0)!!.id)
    }

    // AC-8: đúng hai đầu mút thì hợp lệ
    @Test fun nhap_dung_gioi_han_thi_hop_le() {
        assertEquals(1, LockScreenVocab.parseInterval("1"))
        assertEquals(1440, LockScreenVocab.parseInterval("1440"))
    }

    // AC-8
    @Test fun nhap_vuot_gioi_han_mot_don_vi_thi_khong_hop_le() {
        assertNull(LockScreenVocab.parseInterval("0"))
        assertNull(LockScreenVocab.parseInterval("000"))
        assertNull(LockScreenVocab.parseInterval("1441"))
    }

    // AC-8
    @Test fun nhap_co_so_0_dung_dau_thi_lay_gia_tri_so() {
        assertEquals(30, LockScreenVocab.parseInterval("030"))
    }

    // AC-8
    @Test fun nhap_trong_hoac_khoang_trang_thi_khong_hop_le() {
        listOf("", " ", " 20", "20 ", "2 0", "20\n").forEach {
            assertNull("\"$it\"", LockScreenVocab.parseInterval(it))
        }
    }

    // AC-8
    @Test fun nhap_co_ky_tu_khac_chu_so_thi_khong_hop_le() {
        listOf("-20", "+20", "1.5", "20.0", "1,000", "abc", "20a", "a20", "1e3", "0x20", "45 phút").forEach {
            assertNull("\"$it\"", LockScreenVocab.parseInterval(it))
        }
    }

    // AC-8: chữ số Ả Rập và chữ số toàn chiều rộng không phải 0–9
    @Test fun nhap_chu_so_khac_0_den_9_thi_khong_hop_le() {
        assertNull(LockScreenVocab.parseInterval("٣٠"))
        assertNull(LockScreenVocab.parseInterval("３０"))
        assertNull(LockScreenVocab.parseInterval("3٠"))
    }

    // AC-8: số quá dài không làm app lỗi
    @Test fun nhap_so_qua_dai_thi_khong_hop_le() {
        assertNull(LockScreenVocab.parseInterval("2147483648"))
        // 2^32 + 30: không được tràn số thành 30
        assertNull(LockScreenVocab.parseInterval("4294967326"))
        assertNull(LockScreenVocab.parseInterval("9".repeat(100)))
    }

    // AC-9
    @Test fun so_hop_le_khong_bi_lam_tron_ve_muc_co_san() {
        listOf(2, 5, 14, 16, 25, 45, 59, 61, 90, 179, 181, 1439).forEach {
            assertEquals(it, LockScreenVocab.parseInterval(it.toString()))
            assertEquals(it, LockScreenVocab.normalize(it))
        }
    }

    // AC-12
    @Test fun gia_tri_luu_nho_hon_1_thi_dung_1() {
        assertEquals(1, LockScreenVocab.normalize(0))
        assertEquals(1, LockScreenVocab.normalize(-1))
        assertEquals(1, LockScreenVocab.normalize(Int.MIN_VALUE))
    }

    // AC-12
    @Test fun gia_tri_luu_lon_hon_1440_thi_dung_1440() {
        assertEquals(1440, LockScreenVocab.normalize(1441))
        assertEquals(1440, LockScreenVocab.normalize(Int.MAX_VALUE))
    }

    // AC-12
    @Test fun gia_tri_luu_dung_gioi_han_thi_giu_nguyen() {
        assertEquals(1, LockScreenVocab.normalize(1))
        assertEquals(1440, LockScreenVocab.normalize(1440))
    }

    // AC-6: bốn mức có sẵn và tên của chúng
    @Test fun bon_muc_co_san_ghi_dung_ten() {
        assertEquals(listOf("15 phút", "30 phút", "1 giờ", "3 giờ"), LockScreenVocab.INTERVALS.map { LockScreenVocab.label(it) })
    }

    // AC-11
    @Test fun duoi_60_phut_ghi_so_phut() {
        assertEquals("1 phút", LockScreenVocab.label(1))
        assertEquals("15 phút", LockScreenVocab.label(15))
        assertEquals("45 phút", LockScreenVocab.label(45))
        assertEquals("59 phút", LockScreenVocab.label(59))
    }

    // AC-11
    @Test fun tron_gio_chi_ghi_so_gio() {
        assertEquals("1 giờ", LockScreenVocab.label(60))
        assertEquals("2 giờ", LockScreenVocab.label(120))
        assertEquals("24 giờ", LockScreenVocab.label(1440))
    }

    // AC-11
    @Test fun le_phut_ghi_ca_gio_va_phut() {
        assertEquals("1 giờ 1 phút", LockScreenVocab.label(61))
        assertEquals("1 giờ 30 phút", LockScreenVocab.label(90))
        assertEquals("23 giờ 59 phút", LockScreenVocab.label(1439))
    }
}

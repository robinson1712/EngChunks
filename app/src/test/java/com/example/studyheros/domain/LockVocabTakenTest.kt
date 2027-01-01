package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class LockVocabTakenTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun word(id: Int) = VocabEntry(id, "w$id", "nghĩa $id")
    private fun words(n: Int) = (0 until n).map { word(it) }

    private val denHan = SpacedRepetition.Schedule(1, today.minusDays(1))
    private val dangHoc = SpacedRepetition.Schedule(1, today.plusDays(3))
    private val daThuocChuaDenHan = SpacedRepetition.Schedule(4, today, mastered = true)

    private fun next(
        all: List<VocabEntry>,
        progress: Map<Int, SpacedRepetition.Schedule> = emptyMap(),
        lastId: Int? = null,
        taken: Set<Int> = emptySet(),
        seed: Int,
    ) = LockScreenVocab.next(all, progress, today, lastId, taken, Random(seed))?.id

    private fun picked(
        picks: List<VocabEntry>,
        progress: Map<Int, SpacedRepetition.Schedule> = emptyMap(),
        lastId: Int? = null,
        taken: Set<Int> = emptySet(),
        seed: Int,
    ) = LockScreenVocab.nextPicked(picks, progress, today, lastId, taken, Random(seed))?.id

    private fun assertTrong(mongDoi: Set<Int>, id: Int?, seed: Int) =
        assertTrue("hạt giống $seed: $id không thuộc $mongDoi", id in mongDoi)

    // AC-1
    @Test fun tu_den_han_dang_bi_giu_thi_lay_tu_den_han_khac() {
        val progress = (0 until 10).associateWith { dangHoc } + (2 to denHan) + (7 to denHan)
        repeat(200) { assertEquals(7, next(words(10), progress, taken = setOf(2), seed = it)) }
    }

    // AC-1
    @Test fun bo_ca_tu_vua_hien_va_tu_bi_giu_roi_moi_xet_tu_den_han() {
        val progress = (0 until 10).associateWith { dangHoc } + (2 to denHan) + (5 to denHan) + (7 to denHan)
        repeat(200) { assertEquals(7, next(words(10), progress, lastId = 5, taken = setOf(2), seed = it)) }
    }

    // AC-1
    @Test fun het_tu_den_han_vi_bi_giu_thi_chuyen_sang_tu_dang_hoc() {
        // 0..4 đang học (đủ 5), 5 đến hạn nhưng bị giữ, 6..9 là từ mới
        val progress = (0..4).associateWith { dangHoc } + (5 to denHan)
        repeat(200) { assertTrong((0..4).toSet(), next(words(10), progress, taken = setOf(5), seed = it), it) }
    }

    // AC-1: 5 từ đang học, 1 bị giữ -> còn 4, không đủ -> từ mới
    @Test fun tu_bi_giu_khong_duoc_tinh_vao_5_tu_dang_hoc() {
        val progress = (0..4).associateWith { dangHoc }
        repeat(200) { assertTrong((5..9).toSet(), next(words(10), progress, taken = setOf(0), seed = it), it) }
    }

    // AC-1
    @Test fun tu_vua_hien_khong_duoc_tinh_vao_5_tu_dang_hoc() {
        val progress = (0..4).associateWith { dangHoc }
        repeat(200) { assertTrong((5..9).toSet(), next(words(10), progress, lastId = 0, seed = it), it) }
    }

    // AC-1: đúng giới hạn, còn đúng 5 từ đang học sau khi bỏ
    @Test fun con_dung_5_tu_dang_hoc_sau_khi_bo_thi_van_uu_tien_tu_dang_hoc() {
        val progress = (0..6).associateWith { dangHoc }
        repeat(200) {
            assertTrong((2..6).toSet(), next(words(12), progress, lastId = 0, taken = setOf(1), seed = it), it)
        }
    }

    // AC-1
    @Test fun tu_moi_bi_giu_het_thi_chon_trong_cac_tu_con_lai() {
        // 0, 1 đã thuộc chưa đến hạn; 2, 3 từ mới đang bị giữ
        val progress = mapOf(0 to daThuocChuaDenHan, 1 to daThuocChuaDenHan)
        repeat(200) { assertTrong(setOf(0, 1), next(words(4), progress, taken = setOf(2, 3), seed = it), it) }
    }

    // AC-1
    @Test fun chi_con_mot_tu_khong_bi_giu_thi_lay_dung_tu_do() {
        repeat(200) { assertEquals(3, next(words(4), lastId = 0, taken = setOf(1, 2), seed = it)) }
    }

    // AC-1: từ tự chọn
    @Test fun tu_tu_chon_bo_tu_vua_hien_va_tu_bi_giu() {
        repeat(200) {
            assertTrong(setOf(2, 3), picked(words(4), lastId = 0, taken = setOf(1), seed = it), it)
        }
    }

    // AC-1
    @Test fun tu_tu_chon_chi_lay_trong_cac_tu_da_chon() {
        val picks = listOf(word(2), word(5), word(8))
        repeat(200) { assertEquals(8, picked(picks, lastId = 2, taken = setOf(5, 100), seed = it)) }
    }

    // AC-1: từ đến hạn trong danh sách tự chọn đang bị giữ thì cũng không lấy
    @Test fun tu_tu_chon_den_han_dang_bi_giu_thi_khong_lay() {
        val progress = mapOf(1 to denHan)
        repeat(200) { assertTrong(setOf(0, 2), picked(words(3), progress, taken = setOf(1), seed = it), it) }
    }

    // AC-2
    @Test fun moi_tu_khac_bi_giu_thi_giu_tu_vua_hien() {
        repeat(200) { assertEquals(2, next(words(5), lastId = 2, taken = setOf(0, 1, 3, 4), seed = it)) }
    }

    // AC-2: tự chọn 2 từ, bật 2 chỗ, bấm "Từ khác"
    @Test fun tu_chon_2_tu_2_cho_thi_tu_dung_yen() {
        repeat(200) { assertEquals(0, picked(words(2), lastId = 0, taken = setOf(1), seed = it)) }
    }

    // AC-2: giữ từ vừa hiện kể cả khi từ bị giữ đang đến hạn
    @Test fun tu_bi_giu_den_han_cung_khong_lay_trung() {
        val progress = mapOf(1 to denHan)
        repeat(200) {
            assertEquals(0, next(words(2), progress, lastId = 0, taken = setOf(1), seed = it))
            assertEquals(0, picked(words(2), progress, lastId = 0, taken = setOf(1), seed = it))
        }
    }

    // AC-3
    @Test fun moi_tu_deu_bi_giu_thi_uu_tien_tu_khac_tu_vua_hien() {
        repeat(200) {
            assertEquals(1, next(words(2), lastId = 0, taken = setOf(0, 1), seed = it))
            assertEquals(1, picked(words(2), lastId = 0, taken = setOf(0, 1), seed = it))
        }
    }

    // AC-3
    @Test fun moi_tu_deu_bi_giu_va_tu_vua_hien_den_han_thi_van_uu_tien_tu_khac() {
        val progress = mapOf(0 to denHan)
        repeat(200) {
            assertTrong(setOf(1, 2), next(words(3), progress, lastId = 0, taken = setOf(0, 1, 2), seed = it), it)
            assertTrong(setOf(1, 2), picked(words(3), progress, lastId = 0, taken = setOf(0, 1, 2), seed = it), it)
        }
    }

    // AC-3
    @Test fun mot_tu_duy_nhat_dang_bi_giu_thi_van_hien_tu_do() {
        repeat(200) {
            assertEquals(0, next(words(1), lastId = 0, taken = setOf(0), seed = it))
            assertEquals(0, picked(words(1), lastId = 0, taken = setOf(0), seed = it))
            assertEquals(0, next(words(1), taken = setOf(0), seed = it))
            assertEquals(0, picked(words(1), taken = setOf(0), seed = it))
        }
    }

    // AC-3
    @Test fun cho_chua_co_tu_ma_moi_tu_deu_bi_giu_thi_khong_de_trong() {
        repeat(200) {
            assertNotNull(next(words(2), taken = setOf(0, 1), seed = it))
            assertNotNull(picked(words(2), taken = setOf(0, 1), seed = it))
        }
    }

    // AC-3
    @Test fun nguon_rong_thi_khong_chon_tu_nao() {
        assertNull(next(emptyList(), seed = 1))
        assertNull(next(emptyList(), lastId = 3, taken = setOf(1, 2), seed = 1))
        assertNull(picked(emptyList(), seed = 1))
        assertNull(picked(emptyList(), lastId = 3, taken = setOf(1, 2), seed = 1))
    }
}

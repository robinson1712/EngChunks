package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FlashRunTest {
    private val run = FlashRun(listOf("a", "b", "c"))

    @Test fun cham_khong_theo_thu_tu_van_ghi_dung_vi_tri() {
        val r = run.grade(2, ok = true, once = false).grade(0, ok = true, once = false)
        assertEquals(listOf(true, null, true), r.grades)
        assertEquals(2, r.graded)
        assertEquals(2, r.remembered)
        assertEquals(listOf("a", "b", "c"), r.ids)
    }

    @Test fun cham_lai_the_da_cham_thi_khong_doi_gi() {
        val r = run.grade(0, ok = false, once = false)
        assertEquals(r, r.grade(0, ok = true, once = false))
        assertEquals(r, r.grade(0, ok = false, once = false))
    }

    @Test fun chua_nho_thi_xep_lai_cuoi_va_chua_cham() {
        val r = run.grade(1, ok = false, once = true)
        assertEquals(listOf("a", "b", "c", "b"), r.ids)
        assertEquals(listOf(null, false, null, null), r.grades)
    }

    @Test fun the_cua_bo_chi_quay_lai_dung_mot_lan() {
        val r = run.grade(1, ok = false, once = true).grade(3, ok = false, once = true)
        assertEquals(listOf("a", "b", "c", "b"), r.ids)
    }

    @Test fun tu_co_san_quay_lai_den_khi_nho() {
        val r = run.grade(1, ok = false, once = false).grade(3, ok = false, once = false)
        assertEquals(listOf("a", "b", "c", "b", "b"), r.ids)
    }

    @Test fun the_bi_xoa_thi_ket_qua_cac_the_con_lai_khong_lech() {
        val r = run.grade(0, ok = true, once = true).grade(2, ok = false, once = true).keep(setOf("a", "c"))
        assertEquals(FlashRun(listOf("a", "c", "c"), listOf(true, false, null)), r)
    }
}

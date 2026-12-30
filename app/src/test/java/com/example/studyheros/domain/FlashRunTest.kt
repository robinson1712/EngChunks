package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FlashRunTest {
    private val run = FlashRun(listOf(1, 2, 3))

    @Test fun cham_khong_theo_thu_tu_van_ghi_dung_vi_tri() {
        val r = run.grade(2, ok = true).grade(0, ok = true)
        assertEquals(listOf(true, null, true), r.grades)
        assertEquals(2, r.graded)
        assertEquals(2, r.remembered)
        assertEquals(listOf(1, 2, 3), r.ids)
    }

    @Test fun cham_lai_the_da_cham_thi_khong_doi_gi() {
        val r = run.grade(0, ok = false)
        assertEquals(r, r.grade(0, ok = true))
        assertEquals(r, r.grade(0, ok = false))
    }

    @Test fun chua_nho_thi_xep_lai_cuoi_va_chua_cham() {
        val r = run.grade(1, ok = false)
        assertEquals(listOf(1, 2, 3, 2), r.ids)
        assertEquals(listOf(null, false, null, null), r.grades)
    }

    @Test fun quay_lai_den_khi_nho() {
        val r = run.grade(1, ok = false).grade(3, ok = false)
        assertEquals(listOf(1, 2, 3, 2, 2), r.ids)
    }

    @Test fun the_bi_xoa_thi_ket_qua_cac_the_con_lai_khong_lech() {
        val r = run.grade(0, ok = true).grade(2, ok = false).keep(setOf(1, 3))
        assertEquals(FlashRun(listOf(1, 3, 3), listOf(true, false, null)), r)
    }
}

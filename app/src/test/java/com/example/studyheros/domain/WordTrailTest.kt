package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordTrailTest {
    private val trail = WordTrail()

    @Test fun lui_ve_tu_cu_roi_toi_lai_dung_thu_tu() {
        assertNull(trail.turn(1, forward = true)) // 1 → từ mới 2
        assertNull(trail.turn(2, forward = true)) // 2 → từ mới 3
        assertEquals(2, trail.turn(3, forward = false))
        assertEquals(1, trail.turn(2, forward = false))
        assertEquals(2, trail.turn(1, forward = true))
        assertEquals(3, trail.turn(2, forward = true))
        assertNull(trail.turn(3, forward = true))
    }

    @Test fun lui_khi_chua_co_tu_cu_thi_them_tu_moi_o_phia_truoc() {
        assertNull(trail.turn(1, forward = false)) // 1 → từ mới 9 nằm trước 1
        assertEquals(1, trail.turn(9, forward = true))
        assertEquals(9, trail.turn(1, forward = false))
    }

    @Test fun bo_phia_truoc_thi_toi_la_tu_moi_nhung_van_lui_duoc() {
        trail.turn(1, forward = true)
        assertEquals(1, trail.turn(2, forward = false))
        trail.forgetAhead()
        assertNull(trail.turn(1, forward = true))
        assertEquals(1, trail.turn(5, forward = false))
    }

    @Test fun chua_co_tu_nao_dang_hien() {
        assertNull(trail.turn(null, forward = true))
        assertNull(trail.turn(7, forward = false))
    }
}

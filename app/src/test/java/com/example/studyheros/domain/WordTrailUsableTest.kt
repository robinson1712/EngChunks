package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordTrailUsableTest {
    private val trail = WordTrail()

    /** Trang đã hiện 1, 2, 3 và đang ở 3. */
    private fun daHien123() {
        assertNull(trail.turn(1, forward = true))
        assertNull(trail.turn(2, forward = true))
    }

    /** Trang đã hiện 1, 2, 3 rồi lui về 1. */
    private fun veLai1() {
        daHien123()
        assertEquals(2, trail.turn(3, forward = false))
        assertEquals(1, trail.turn(2, forward = false))
    }

    // AC-14
    @Test fun lui_gap_tu_khong_dung_duoc_thi_sang_tu_ke_nua() {
        daHien123()
        assertEquals(1, trail.turn(3, forward = false) { it != 2 })
    }

    // AC-14
    @Test fun toi_gap_tu_khong_dung_duoc_thi_sang_tu_ke_nua() {
        veLai1()
        assertEquals(3, trail.turn(1, forward = true) { it != 2 })
    }

    // AC-14
    @Test fun tu_bi_bo_qua_khi_lui_khong_con_trong_danh_sach() {
        daHien123()
        assertEquals(1, trail.turn(3, forward = false) { it != 2 })
        // sau đó 2 dùng lại được cũng không quay lại
        assertEquals(3, trail.turn(1, forward = true))
        assertEquals(1, trail.turn(3, forward = false))
    }

    // AC-14
    @Test fun tu_bi_bo_qua_khi_toi_khong_con_trong_danh_sach() {
        veLai1()
        assertEquals(3, trail.turn(1, forward = true) { it != 2 })
        assertEquals(1, trail.turn(3, forward = false))
    }

    // AC-14
    @Test fun bo_qua_nhieu_tu_lien_tiep() {
        daHien123()
        assertNull(trail.turn(3, forward = true)) // 3 → từ mới 4
        assertEquals(1, trail.turn(4, forward = false) { it != 2 && it != 3 })
        assertEquals(4, trail.turn(1, forward = true))
    }

    // AC-14
    @Test fun lui_het_tu_dung_duoc_thi_tra_null_de_chon_tu_moi() {
        daHien123()
        assertNull(trail.turn(3, forward = false) { false })
        // từ mới 9 nằm phía trước 3; 1 và 2 đã bị bỏ
        assertEquals(3, trail.turn(9, forward = true))
        assertEquals(9, trail.turn(3, forward = false))
        assertNull(trail.turn(9, forward = false))
    }

    // AC-14
    @Test fun toi_het_tu_dung_duoc_thi_tra_null_de_chon_tu_moi() {
        veLai1()
        assertNull(trail.turn(1, forward = true) { false })
        // từ mới 9 nằm sau 1; 2 và 3 đã bị bỏ
        assertEquals(1, trail.turn(9, forward = false))
        assertEquals(9, trail.turn(1, forward = true))
        assertNull(trail.turn(9, forward = true))
    }

    // AC-14: chỉ bỏ từ cùng chiều đang vuốt, phía kia giữ nguyên
    @Test fun bo_qua_phia_lui_khong_dung_toi_phia_toi() {
        daHien123()
        assertEquals(2, trail.turn(3, forward = false))
        assertNull(trail.turn(2, forward = false) { it != 1 })
        assertEquals(2, trail.turn(8, forward = true))
        assertEquals(3, trail.turn(2, forward = true))
    }

    // AC-13: từ của trang bị đổi theo giờ (2 -> 7) vẫn lui lại được
    @Test fun tu_bi_doi_theo_gio_van_lui_lai_duoc() {
        assertNull(trail.turn(1, forward = true)) // 1 → từ mới 2
        trail.forgetAhead()
        assertNull(trail.turn(2, forward = true)) // giờ đổi: 2 → 7
        assertEquals(2, trail.turn(7, forward = false))
        assertEquals(1, trail.turn(2, forward = false))
    }

    // AC-13: đang có từ ở phía trước mà giờ đổi từ thì vuốt tới ra từ mới
    @Test fun doi_theo_gio_thi_vuot_toi_ra_tu_moi_chu_khong_ra_tu_phia_truoc_cu() {
        daHien123()
        assertEquals(2, trail.turn(3, forward = false)) // đang ở 2, phía trước còn 3
        trail.forgetAhead()
        assertNull(trail.turn(2, forward = true)) // giờ đổi: 2 → 7
        assertNull(trail.turn(7, forward = true)) // 7 → từ mới 8, không phải 3
        assertEquals(7, trail.turn(8, forward = false))
    }

    // AC-13: lui chỉ gặp từ trang đã hiện
    @Test fun lui_chi_gap_cac_tu_trang_da_hien() {
        daHien123()
        assertEquals(2, trail.turn(3, forward = false))
        assertEquals(1, trail.turn(2, forward = false))
        assertNull(trail.turn(1, forward = false))
    }

    // AC-14
    @Test fun danh_sach_rong_thi_tra_null_du_usable_the_nao() {
        assertNull(trail.turn(null, forward = true) { false })
        assertNull(trail.turn(null, forward = false) { false })
    }
}

package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordPickTest {
    private fun word(id: Int) = VocabEntry(id = id, word = "word$id", meaning = "nghĩa $id")

    private fun words(n: Int) = (1..n).map { word(it) }

    private fun ids(list: List<VocabEntry>) = list.map { it.id }

    @Test fun it_nhat_phai_con_3_tu() { // AC-3
        assertEquals(3, WordPick.MIN)
    }

    // canSkip

    @Test fun bai_rong_thi_khong_bo_tu_duoc() { // AC-4
        assertFalse(WordPick.canSkip(emptyList()))
    }

    @Test fun bai_1_den_3_tu_thi_khong_bo_tu_duoc() { // AC-4
        assertFalse(WordPick.canSkip(words(1)))
        assertFalse(WordPick.canSkip(words(2)))
        assertFalse(WordPick.canSkip(words(3)))
    }

    @Test fun bai_tu_4_tu_tro_len_thi_bo_tu_duoc() { // AC-1
        assertTrue(WordPick.canSkip(words(4)))
        assertTrue(WordPick.canSkip(words(10)))
        assertTrue(WordPick.canSkip(words(50)))
    }

    // picked

    @Test fun chua_bo_tu_nao_thi_hoc_du_tu() { // AC-1
        assertEquals(listOf(1, 2, 3, 4), ids(WordPick.picked(words(4), emptySet())))
        assertEquals(words(10), WordPick.picked(words(10), emptySet()))
        assertEquals(words(50), WordPick.picked(words(50), emptySet()))
    }

    @Test fun bai_rong_thi_khong_co_tu_de_hoc() { // AC-4
        assertEquals(emptyList<VocabEntry>(), WordPick.picked(emptyList(), emptySet()))
        assertEquals(emptyList<VocabEntry>(), WordPick.picked(emptyList(), setOf(1, 2)))
    }

    @Test fun bai_ngan_thi_luon_hoc_ca_bai_du_co_id_bi_bo() { // AC-4
        assertEquals(listOf(1), ids(WordPick.picked(words(1), setOf(1))))
        assertEquals(listOf(1, 2), ids(WordPick.picked(words(2), setOf(2))))
        assertEquals(listOf(1, 2, 3), ids(WordPick.picked(words(3), setOf(1))))
        assertEquals(listOf(1, 2, 3), ids(WordPick.picked(words(3), setOf(1, 2, 3))))
    }

    @Test fun tu_bi_bo_tick_khong_duoc_hoc_va_thu_tu_giu_nguyen() { // AC-2
        val lesson = listOf(word(9), word(2), word(7), word(4), word(5))
        assertEquals(listOf(9, 7, 5), ids(WordPick.picked(lesson, setOf(4, 2))))
    }

    @Test fun bai_10_tu_bo_3_thi_hoc_7() { // AC-2
        assertEquals(listOf(1, 3, 4, 6, 7, 8, 10), ids(WordPick.picked(words(10), setOf(2, 5, 9))))
    }

    @Test fun con_dung_3_tu_thi_chi_hoc_3_tu_do() { // AC-3
        assertEquals(listOf(2, 3, 4), ids(WordPick.picked(words(4), setOf(1))))
        assertEquals(listOf(48, 49, 50), ids(WordPick.picked(words(50), (1..47).toSet())))
    }

    @Test fun id_khong_thuoc_bai_thi_khong_anh_huong() { // AC-15
        assertEquals(listOf(1, 3, 4), ids(WordPick.picked(words(4), setOf(2, 99))))
        assertEquals(listOf(1, 2, 3, 4), ids(WordPick.picked(words(4), setOf(97, 98, 99))))
    }

    @Test fun tu_moi_them_vao_bai_thi_duoc_tick_san() { // AC-15
        val after = words(5) + word(6)
        assertEquals(listOf(1, 3, 4, 5, 6), ids(WordPick.picked(after, setOf(2))))
    }

    @Test fun sua_noi_dung_tu_da_bo_tick_thi_van_bo_tick() { // AC-15
        val after = words(5).map { if (it.id == 2) it.copy(word = "mới", meaning = "nghĩa mới") else it }
        assertEquals(listOf(1, 3, 4, 5), ids(WordPick.picked(after, setOf(2))))
    }

    @Test fun xoa_tu_dang_tick_thi_khong_con_tinh_vao_so_tu_hoc() { // AC-15
        val after = words(6).filter { it.id != 5 }
        assertEquals(listOf(1, 3, 4, 6), ids(WordPick.picked(after, setOf(2))))
    }

    @Test fun bai_bi_xoa_tu_con_duoi_3_tu_duoc_tick_thi_hoc_ca_bai() { // AC-16
        // Ban đầu 5 từ, bỏ 1 và 2 (còn 3, 4, 5). Xoá từ 5 thì chỉ còn 2 từ được tick.
        val after = words(4)
        assertEquals(listOf(1, 2, 3, 4), ids(WordPick.picked(after, setOf(1, 2))))
    }

    @Test fun khong_con_tu_nao_duoc_tick_thi_hoc_ca_bai() { // AC-16
        assertEquals(listOf(1, 2, 3, 4), ids(WordPick.picked(words(4), setOf(1, 2, 3, 4))))
    }

    @Test fun bai_bi_xoa_nhung_con_dung_3_tu_duoc_tick_thi_giu_lua_chon() { // AC-16
        val after = words(6).filter { it.id != 6 }
        assertEquals(listOf(3, 4, 5), ids(WordPick.picked(after, setOf(1, 2))))
    }

    // toggle

    @Test fun cham_tu_dang_tick_thi_bo_tick() { // AC-2
        assertEquals(setOf(2), WordPick.toggle(words(4), emptySet(), 2))
        assertEquals(setOf(2, 5), WordPick.toggle(words(10), setOf(2), 5))
    }

    @Test fun cham_tu_da_bo_tick_thi_tick_lai() { // AC-2
        assertEquals(setOf(5), WordPick.toggle(words(10), setOf(2, 5), 2))
        assertEquals(emptySet<Int>(), WordPick.toggle(words(10), setOf(2), 2))
    }

    @Test fun cham_hai_lan_thi_ve_nhu_cu() { // AC-2
        val once = WordPick.toggle(words(10), setOf(7), 3)!!
        assertEquals(setOf(7), WordPick.toggle(words(10), once, 3))
    }

    @Test fun bai_4_tu_bo_duoc_1_tu() { // AC-3
        assertEquals(setOf(4), WordPick.toggle(words(4), emptySet(), 4))
    }

    @Test fun con_4_tu_tick_thi_bo_them_1_duoc() { // AC-3
        assertEquals((1..7).toSet(), WordPick.toggle(words(10), (1..6).toSet(), 7))
    }

    @Test fun con_dung_3_tu_tick_thi_khong_bo_them_duoc() { // AC-3
        assertNull(WordPick.toggle(words(4), setOf(1), 2))
        assertNull(WordPick.toggle(words(10), (1..7).toSet(), 8))
        assertNull(WordPick.toggle(words(50), (1..47).toSet(), 50))
    }

    @Test fun o_muc_toi_thieu_van_tick_lai_duoc() { // AC-3
        assertEquals((2..7).toSet(), WordPick.toggle(words(10), (1..7).toSet(), 1))
        assertEquals(emptySet<Int>(), WordPick.toggle(words(4), setOf(1), 1))
    }

    @Test fun tick_lai_mot_tu_roi_thi_bo_tu_khac_duoc() { // AC-3
        val back = WordPick.toggle(words(4), setOf(1), 1)!!
        assertEquals(setOf(2), WordPick.toggle(words(4), back, 2))
    }

    @Test fun ket_qua_chi_gom_id_con_trong_bai() { // AC-15
        assertEquals(setOf(2, 3), WordPick.toggle(words(10), setOf(2, 99), 3))
        assertEquals(emptySet<Int>(), WordPick.toggle(words(10), setOf(2, 99), 2))
    }

    @Test fun id_khong_thuoc_bai_khong_tinh_vao_gioi_han_toi_thieu() { // AC-15
        // Bài 5 từ, chỉ từ 1 thật sự bị bỏ: còn 4 từ nên bỏ thêm được.
        assertEquals(setOf(1, 2), WordPick.toggle(words(5), setOf(1, 97, 98, 99), 2))
    }

    @Test fun bai_con_duoi_3_tu_tick_thi_bo_tick_tinh_tu_ca_bai() { // AC-16
        // skipped làm bài 5 từ chỉ còn 2 nên đang hiện tick cả 5; bỏ từ 4 thì chỉ từ 4 bị bỏ.
        assertEquals(setOf(4), WordPick.toggle(words(5), setOf(1, 2, 3), 4))
    }

    @Test fun cham_tu_tung_bi_bo_khi_ca_bai_da_duoc_tick_lai_thi_la_bo_tick() { // AC-16
        // Từ 1 đang hiện tick (do đã tick lại cả bài) nên chạm vào là bỏ tick.
        assertEquals(setOf(1), WordPick.toggle(words(5), setOf(1, 2, 3), 1))
    }

    @Test fun bai_4_tu_tick_lai_ca_bai_roi_van_giu_toi_thieu_3() { // AC-16
        val first = WordPick.toggle(words(4), setOf(1, 2), 3)!!
        assertEquals(setOf(3), first)
        assertNull(WordPick.toggle(words(4), first, 4))
    }
}

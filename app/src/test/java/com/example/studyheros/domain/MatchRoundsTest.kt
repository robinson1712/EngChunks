package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchRoundsTest {
    private fun word(id: Int, meaning: String = "nghĩa $id") = VocabEntry(id = id, word = "word$id", meaning = meaning)

    private fun words(n: Int) = (1..n).map { word(it) }

    /** Cỡ các vòng, xếp giảm dần: AC không quy định vòng nào đứng trước. */
    private fun sizes(n: Int) = Vocab.rounds(words(n)).map { it.size }.sortedDescending()

    /** Mỗi từ đúng một vòng, tối đa 5 cặp, không có vòng rỗng, không trùng nghĩa trong vòng. */
    private fun assertValid(input: List<VocabEntry>, rounds: List<List<VocabEntry>>) {
        assertEquals(input.map { it.id }.sorted(), rounds.flatten().map { it.id }.sorted())
        rounds.forEach { round ->
            assertTrue("vòng rỗng", round.isNotEmpty())
            assertTrue("vòng quá 5 cặp: ${round.size}", round.size <= 5)
            assertEquals("trùng nghĩa trong vòng", round.size, round.map { it.meaning }.distinct().size)
        }
    }

    @Test fun khong_co_tu_thi_khong_co_vong() { // AC-8
        assertEquals(emptyList<List<VocabEntry>>(), Vocab.rounds(emptyList()))
    }

    @Test fun tu_1_den_5_tu_thi_mot_vong() { // AC-9
        assertEquals(listOf(1), sizes(1))
        assertEquals(listOf(2), sizes(2))
        assertEquals(listOf(3), sizes(3))
        assertEquals(listOf(4), sizes(4))
        assertEquals(listOf(5), sizes(5))
    }

    @Test fun sau_tu_chia_3_3() { // AC-9
        assertEquals(listOf(3, 3), sizes(6))
    }

    @Test fun bay_tu_chia_4_3() { // AC-9
        assertEquals(listOf(4, 3), sizes(7))
    }

    @Test fun muoi_tu_chia_5_5() { // AC-9
        assertEquals(listOf(5, 5), sizes(10))
    }

    @Test fun muoi_mot_tu_chia_4_4_3() { // AC-9
        assertEquals(listOf(4, 4, 3), sizes(11))
    }

    @Test fun nam_muoi_tu_chia_10_vong_5_cap() { // AC-9
        assertEquals(List(10) { 5 }, sizes(50))
    }

    @Test fun moi_so_tu_1_den_50_deu_it_vong_nhat_va_chia_deu() { // AC-8, AC-9
        for (n in 1..50) {
            val input = words(n)
            val rounds = Vocab.rounds(input)
            assertValid(input, rounds)
            // Ít vòng nhất: k vòng chứa đủ n từ, k-1 vòng thì không.
            val k = rounds.size
            assertTrue("n=$n thiếu chỗ", k * 5 >= n)
            assertTrue("n=$n thừa vòng: $k", (k - 1) * 5 < n)
            val counts = rounds.map { it.size }
            assertTrue("n=$n lệch: $counts", counts.max() - counts.min() <= 1)
            if (n >= 2) assertTrue("n=$n có vòng 1 cặp: $counts", counts.min() >= 2)
        }
    }

    @Test fun hai_tu_trung_nghia_nam_o_hai_vong() { // AC-8
        val input = listOf(word(1, "to lớn"), word(2, "to lớn"))
        val rounds = Vocab.rounds(input)
        assertValid(input, rounds)
        assertEquals(2, rounds.size)
    }

    @Test fun moi_tu_cung_mot_nghia_thi_moi_tu_mot_vong() { // AC-8
        val input = (1..6).map { word(it, "giống nhau") }
        val rounds = Vocab.rounds(input)
        assertValid(input, rounds)
        assertEquals(6, rounds.size)
    }

    @Test fun bai_10_tu_co_cac_cap_trung_nghia() { // AC-8
        val input = (1..10).map { word(it, "nghĩa ${(it - 1) / 2}") }
        assertValid(input, Vocab.rounds(input))
    }

    @Test fun nhieu_tu_trung_mot_nghia_lan_voi_tu_khac() { // AC-8
        val input = (1..4).map { word(it, "trùng") } + (5..11).map { word(it) }
        val rounds = Vocab.rounds(input)
        assertValid(input, rounds)
        assertTrue("cần ít nhất 4 vòng cho 4 từ trùng nghĩa", rounds.size >= 4)
    }

    @Test fun tu_trung_nghia_nam_cuoi_danh_sach_van_khong_chung_vong() { // AC-8
        val input = words(9) + word(10, "nghĩa 9")
        assertValid(input, Vocab.rounds(input))
    }
}

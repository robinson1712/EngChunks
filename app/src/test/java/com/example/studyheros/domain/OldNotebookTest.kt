package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OldNotebookTest {
    private val today = LocalDate.of(2026, 12, 31)

    private val ownA = 1610612741 // 0x60000000 + 5, trong khoảng từ tự tạo
    private val ownFirst = 0x60000000

    private fun s(level: Int, next: Long, mastered: Boolean = false, lapses: Int = 0) = SpacedRepetition.Schedule(
        level, today.plusDays(next), mastered, lapses, if (lapses > 0) today.atTime(8, 0) else null,
    )

    private fun saved(schedule: SpacedRepetition.Schedule, at: Long) = SavedSchedule(schedule, at)

    private fun card(id: String, saved: SavedSchedule? = null, text: String = "text $id") =
        OldCard(id, text, "nghĩa $id", "câu $id", saved)

    private fun move(
        cards: List<OldCard>,
        progress: Map<Int, SavedSchedule> = emptyMap(),
        ownWords: Set<Int> = emptySet(),
    ) = OldNotebook.move(cards, progress, ownWords)

    private fun words(moved: OldNotebook.Moved) = moved.lessons.flatten().map { it.word }

    private fun manyCards(n: Int) = (1..n).map { card("vocab-$it") }

    private fun assertOwnRange(id: Int) = assertTrue("id $id ngoài khoảng từ tự tạo", id >= ownFirst)

    // best phải chọn [winner] dù đưa vào theo thứ tự nào
    private fun assertWins(winner: SavedSchedule, loser: SavedSchedule) {
        assertEquals(winner.schedule, OldNotebook.best(winner, loser).schedule)
        assertEquals(winner.schedule, OldNotebook.best(loser, winner).schedule)
    }

    // ---- title ----

    // AC-15
    @Test fun bai_dau_dung_ten_goc_cac_bai_sau_them_so_thu_tu() {
        assertEquals("Từ trong Sổ tay cũ", OldNotebook.title(0))
        assertEquals("Từ trong Sổ tay cũ (2)", OldNotebook.title(1))
        assertEquals("Từ trong Sổ tay cũ (3)", OldNotebook.title(2))
    }

    // ---- wordId ----

    // AC-16
    @Test fun so_the_tu_2_mu_30_tro_len_thi_giu_nguyen() {
        assertEquals(VocabIds.ofChunk("abc"), OldNotebook.wordId("chunk-abc"))
        assertEquals(1073741824, OldNotebook.wordId("vocab-1073741824")) // đúng 2^30
        assertEquals(ownA, OldNotebook.wordId("vocab-$ownA"))
    }

    // AC-16
    @Test fun so_the_nho_hon_2_mu_30_thi_dua_vao_khoang_tu_tu_tao() {
        // 2^30 - 1, số bộ từ cũ, 0, thẻ tự thêm, id bộ thẻ cũ
        for (id in listOf("vocab-1073741823", "vocab-5", "vocab-0", "own-abc", "c1")) {
            assertOwnRange(OldNotebook.wordId(id))
        }
    }

    // AC-16
    @Test fun cung_mot_the_luon_ra_cung_mot_id_va_khac_the_thi_khac_id() {
        assertEquals(OldNotebook.wordId("own-abc"), OldNotebook.wordId("own-abc"))
        assertEquals(OldNotebook.wordId("vocab-5"), OldNotebook.wordId("vocab-5"))
        assertNotEquals(OldNotebook.wordId("vocab-5"), OldNotebook.wordId("vocab-6"))
        assertNotEquals(OldNotebook.wordId("own-abc"), OldNotebook.wordId("own-abd"))
    }

    // ---- best ----

    // AC-10
    @Test fun ben_co_muc_lon_hon_0_thang_vach_xuat_phat_du_tra_loi_som_hon_va_ghi_truoc() {
        // trả lời gần nhất: kết quả = hôm nay - 5 - 3, xuất phát = hôm nay
        assertWins(saved(s(1, -5), 100), saved(s(0, 1), 900))
    }

    // AC-10
    @Test fun ben_da_thuoc_thang_vach_xuat_phat() {
        assertWins(saved(s(0, -30, mastered = true), 100), saved(s(0, 1), 900))
    }

    // AC-10
    @Test fun ben_con_lan_sai_thang_vach_xuat_phat() {
        // bên sai: trả lời hôm nay; xuất phát: nextReview + 3 nên trả lời hôm nay + 2
        assertWins(saved(s(0, 0, lapses = 1), 100), saved(s(0, 3), 900))
    }

    // AC-10
    @Test fun cung_co_ket_qua_thi_ben_tra_loi_muon_hon_thang_du_ghi_truoc() {
        // mức 3 hẹn +14: trả lời hôm nay; mức 1 hẹn +1: trả lời hôm nay - 2
        assertWins(saved(s(3, 14), 100), saved(s(1, 1), 900))
    }

    // AC-10
    @Test fun cung_o_vach_xuat_phat_thi_ben_tra_loi_muon_hon_thang() {
        // trả lời hôm nay + 0 so với hôm nay - 4
        assertWins(saved(s(0, 1), 100), saved(s(0, -3), 900))
    }

    // AC-10
    @Test fun ngay_tra_loi_tinh_ca_ngay_sai() {
        // mức 1 hẹn hôm nay, sai hôm nay: trả lời hôm nay; mức 1 hẹn +2: trả lời hôm nay - 1
        assertWins(saved(s(1, 0, lapses = 1), 100), saved(s(1, 2), 900))
    }

    // AC-10
    @Test fun cung_ngay_tra_loi_thi_ben_ghi_sau_thang() {
        // cả hai trả lời hôm nay
        assertWins(saved(s(2, 7), 200), saved(s(1, 3), 199))
    }

    // AC-10
    @Test fun ghi_cung_luc_thi_ben_den_han_som_hon_thang() {
        assertWins(saved(s(1, 3), 200), saved(s(2, 7), 200))
    }

    // AC-10
    @Test fun da_thuoc_den_han_sau_60_ngay_nen_thua_muc_3_khi_ghi_cung_luc() {
        // cả hai trả lời hôm nay; đã thuộc đến hạn +60, mức 3 đến hạn +14
        assertWins(saved(s(3, 14), 200), saved(s(3, 0, mastered = true), 200))
    }

    // ---- move: rỗng, thẻ chưa học ----

    // AC-15
    @Test fun khong_co_the_thi_khong_co_gi_de_chuyen() {
        assertEquals(OldNotebook.Moved(), move(emptyList()))
    }

    // AC-12
    @Test fun khong_co_the_thi_tien_do_san_co_khong_doi() {
        val moved = move(emptyList(), mapOf(5 to saved(s(1, 3), 100)), setOf(ownA))
        assertEquals(OldNotebook.Moved(), moved)
    }

    // AC-13, AC-15
    @Test fun the_chua_hoc_khong_tao_tien_do_nhung_van_thanh_tu_trong_bai() {
        val moved = move(listOf(card("own-abc")))
        val id = OldNotebook.wordId("own-abc")
        assertTrue(moved.progress.isEmpty())
        assertEquals(1, moved.lessons.size)
        val entry = moved.lessons[0].single()
        assertEquals(id, entry.id)
        assertEquals("text own-abc", entry.word)
        assertEquals("nghĩa own-abc", entry.meaning)
        assertEquals("câu own-abc", entry.example)
    }

    // AC-13, AC-14
    @Test fun the_cum_chu_de_chua_hoc_khong_tao_gi_ca() {
        assertEquals(OldNotebook.Moved(), move(listOf(card("chunk-abc"))))
    }

    // ---- move: lịch và lúc ghi ----

    // AC-9, AC-11
    @Test fun chua_co_tien_do_thi_giu_du_lich_va_luc_ghi_cua_the() {
        val schedule = SpacedRepetition.Schedule(
            2, today.minusDays(1), false, 3, today.minusDays(1).atTime(21, 15), today.minusDays(9),
        )
        val moved = move(listOf(card("chunk-abc", saved(schedule, 777))))
        assertEquals(mapOf(VocabIds.ofChunk("abc") to saved(schedule, 777)), moved.progress)
    }

    // AC-9
    @Test fun the_da_thuoc_chuyen_van_la_da_thuoc_va_giu_ngay_bat_dau_muc() {
        val schedule = SpacedRepetition.Schedule(3, today.minusDays(10), true, since = today.minusDays(10))
        val moved = move(listOf(card("own-abc", saved(schedule, 50))))
        assertEquals(mapOf(OldNotebook.wordId("own-abc") to saved(schedule, 50)), moved.progress)
    }

    // AC-10, AC-11
    @Test fun the_thang_nhung_ghi_som_hon_thi_luc_ghi_lon_hon_tien_do_cu_1() {
        val id = VocabIds.ofChunk("abc")
        val moved = move(listOf(card("chunk-abc", saved(s(2, 7), 100))), mapOf(id to saved(s(0, 1), 200)))
        assertEquals(mapOf(id to saved(s(2, 7), 201)), moved.progress)
    }

    // AC-11
    @Test fun the_thang_va_ghi_cung_luc_thi_luc_ghi_tang_1() {
        val id = VocabIds.ofChunk("abc")
        val moved = move(listOf(card("chunk-abc", saved(s(2, 7), 200))), mapOf(id to saved(s(0, 1), 200)))
        assertEquals(mapOf(id to saved(s(2, 7), 201)), moved.progress)
    }

    // AC-11
    @Test fun the_thang_va_ghi_muon_hon_thi_giu_luc_ghi_cua_the() {
        val id = VocabIds.ofChunk("abc")
        for (at in listOf(201L, 300L)) {
            val moved = move(listOf(card("chunk-abc", saved(s(2, 7), at))), mapOf(id to saved(s(0, 1), 200)))
            assertEquals(mapOf(id to saved(s(2, 7), at)), moved.progress)
        }
    }

    // AC-11
    @Test fun tien_do_thang_thi_dong_khong_doi_du_the_ghi_sau() {
        val id = VocabIds.ofChunk("abc")
        val moved = move(listOf(card("chunk-abc", saved(s(0, 1), 900))), mapOf(id to saved(s(2, 7), 100)))
        assertTrue(moved.progress.isEmpty())
    }

    // AC-11
    @Test fun hai_lich_giong_nhau_thi_dong_khong_doi_du_luc_ghi_khac() {
        val id = VocabIds.ofChunk("abc")
        for (cardAt in listOf(50L, 100L, 900L)) {
            val moved = move(listOf(card("chunk-abc", saved(s(1, 3), cardAt))), mapOf(id to saved(s(1, 3), 100)))
            assertTrue("thẻ ghi lúc $cardAt", moved.progress.isEmpty())
        }
    }

    // AC-11, AC-20
    @Test fun the_khong_co_luc_ghi_thang_thi_van_lon_hon_tien_do_cu() {
        val id = VocabIds.ofChunk("abc")
        val moved = move(listOf(card("chunk-abc", saved(s(2, 7), 0))), mapOf(id to saved(s(0, 1), 100)))
        assertEquals(mapOf(id to saved(s(2, 7), 101)), moved.progress)
    }

    // AC-20
    @Test fun the_khong_co_luc_ghi_va_chua_co_tien_do_thi_luc_ghi_la_0() {
        val moved = move(listOf(card("chunk-abc", saved(s(2, 7), 0))))
        assertEquals(mapOf(VocabIds.ofChunk("abc") to saved(s(2, 7), 0)), moved.progress)
    }

    // AC-11
    @Test fun tien_do_cua_tu_khac_khong_nam_trong_ket_qua() {
        val moved = move(listOf(card("chunk-abc", saved(s(1, 3), 100))), mapOf(5 to saved(s(2, 7), 100)))
        assertEquals(setOf(VocabIds.ofChunk("abc")), moved.progress.keys)
    }

    // ---- move: tiến độ ở số cũ của thẻ ----

    // AC-10, AC-16
    @Test fun tien_do_o_so_cu_thang_thi_lich_do_sang_id_moi() {
        val moved = move(listOf(card("vocab-5", saved(s(0, 1), 100))), mapOf(5 to saved(s(2, 7), 50)))
        val id = OldNotebook.wordId("vocab-5")
        assertEquals(setOf(id), moved.progress.keys)
        assertEquals(s(2, 7), moved.progress.getValue(id).schedule)
    }

    // AC-10, AC-11
    @Test fun the_thang_tien_do_o_so_cu_thi_ghi_lich_cua_the_o_id_moi() {
        val moved = move(listOf(card("vocab-5", saved(s(2, 7), 100))), mapOf(5 to saved(s(0, 1), 50)))
        assertEquals(mapOf(OldNotebook.wordId("vocab-5") to saved(s(2, 7), 100)), moved.progress)
    }

    // AC-10, AC-11
    @Test fun so_ca_ba_the_so_cu_va_id_moi_khi_dong_id_moi_thang_thi_khong_doi() {
        val id = OldNotebook.wordId("vocab-5")
        val progress = mapOf(5 to saved(s(1, 1), 800), id to saved(s(3, 14), 100))
        val moved = move(listOf(card("vocab-5", saved(s(1, 2), 900))), progress)
        assertTrue(moved.progress.isEmpty())
    }

    // ---- move: thêm từ hay chỉ chuyển lịch ----

    // AC-14
    @Test fun the_cum_chu_de_chi_chuyen_lich_khong_them_tu_du_da_sua_chu() {
        val moved = move(listOf(card("chunk-abc", saved(s(1, 3), 100), text = "chữ đã sửa")))
        assertTrue(moved.lessons.isEmpty())
        assertTrue(moved.renamed.isEmpty())
        assertEquals(setOf(VocabIds.ofChunk("abc")), moved.progress.keys)
    }

    // AC-14
    @Test fun tu_dang_co_trong_bai_tu_tao_chi_chuyen_lich() {
        val moved = move(listOf(card("vocab-$ownA", saved(s(1, 3), 100))), ownWords = setOf(ownA))
        assertTrue(moved.lessons.isEmpty())
        assertTrue(moved.renamed.isEmpty())
        assertEquals(mapOf(ownA to saved(s(1, 3), 100)), moved.progress)
    }

    // AC-15, AC-16
    @Test fun tu_da_go_khoi_bai_tu_tao_thi_thanh_tu_trong_bai_moi_va_giu_id() {
        val moved = move(listOf(card("vocab-$ownA", saved(s(1, 3), 100))), ownWords = setOf(ownA + 1))
        assertEquals(listOf(ownA), moved.lessons.flatten().map { it.id })
        assertTrue(moved.renamed.isEmpty())
        assertEquals(mapOf(ownA to saved(s(1, 3), 100)), moved.progress)
    }

    // AC-14, AC-16
    @Test fun tu_da_chuyen_tren_may_khac_thi_chi_chuyen_lich_sang_id_moi() {
        val id = OldNotebook.wordId("own-abc")
        val moved = move(listOf(card("own-abc", saved(s(1, 3), 100))), ownWords = setOf(id))
        assertTrue(moved.lessons.isEmpty())
        assertEquals(mapOf(id to saved(s(1, 3), 100)), moved.progress)
        assertEquals(mapOf(VocabIds.ofCard("own-abc") to id), moved.renamed)
    }

    // AC-16, AC-17
    @Test fun renamed_chi_gom_the_doi_so_ke_ca_the_chua_hoc() {
        val moved = move(
            listOf(
                card("chunk-abc", saved(s(1, 3), 100)),
                card("vocab-$ownA"),
                card("vocab-5", saved(s(1, 3), 100)),
                card("own-abc"),
            ),
        )
        assertEquals(
            mapOf(
                5 to OldNotebook.wordId("vocab-5"),
                VocabIds.ofCard("own-abc") to OldNotebook.wordId("own-abc"),
            ),
            moved.renamed,
        )
    }

    // ---- move: nội dung và chia bài ----

    // AC-15
    @Test fun giu_thu_tu_the_va_khong_tinh_the_cum_chu_de() {
        val moved = move(
            listOf(card("own-z", text = "z"), card("chunk-abc"), card("vocab-9", text = "a"), card("c1", text = "m")),
        )
        assertEquals(listOf("z", "a", "m"), words(moved))
        assertEquals(
            listOf("own-z", "vocab-9", "c1").map { OldNotebook.wordId(it) },
            moved.lessons.flatten().map { it.id },
        )
    }

    // AC-15
    @Test fun noi_dung_trung_rong_hay_qua_dai_van_giu_nguyen() {
        val long = "x".repeat(500)
        val moved = move(
            listOf(
                OldCard("own-1", " Trùng ", "", "", null),
                OldCard("own-2", " Trùng ", "", "", null),
                OldCard("own-3", long, long, long, null),
            ),
        )
        assertEquals(listOf(" Trùng ", " Trùng ", long), words(moved))
        assertEquals(listOf("", "", long), moved.lessons.flatten().map { it.meaning })
        assertEquals(listOf("", "", long), moved.lessons.flatten().map { it.example })
    }

    // AC-15
    @Test fun dung_50_tu_thi_mot_bai() {
        val moved = move(manyCards(50))
        assertEquals(listOf(50), moved.lessons.map { it.size })
    }

    // AC-15
    @Test fun qua_50_mot_tu_thi_chia_hai_bai_giu_thu_tu() {
        val moved = move(manyCards(51))
        assertEquals(listOf(50, 1), moved.lessons.map { it.size })
        assertEquals((1..51).map { "text vocab-$it" }, words(moved))
    }

    // AC-15
    @Test fun co_101_tu_thi_chia_ba_bai() {
        val moved = move(manyCards(101))
        assertEquals(listOf(50, 50, 1), moved.lessons.map { it.size })
        assertEquals((1..101).map { "text vocab-$it" }, words(moved))
    }

    // AC-14, AC-15
    @Test fun the_khong_them_tu_khong_chiem_cho_trong_bai_50_tu() {
        val moved = move(listOf(card("chunk-abc")) + manyCards(50))
        assertEquals(listOf(50), moved.lessons.map { it.size })
    }

    // ---- move: hai thẻ ra cùng một id từ ----

    // AC-10, AC-15, AC-16
    @Test fun hai_the_cung_id_tu_thi_gop_lich_va_chi_them_mot_tu() {
        val first = "vocab-$ownA"
        val second = "vocab-0$ownA" // cùng số, khác id thẻ
        assertEquals(VocabIds.ofCard(first), VocabIds.ofCard(second))
        val weak = card(first, saved(s(0, 1), 100))
        val strong = card(second, saved(s(2, 7), 200))
        for (cards in listOf(listOf(weak, strong), listOf(strong, weak))) {
            val moved = move(cards)
            assertEquals(listOf(ownA), moved.lessons.flatten().map { it.id })
            assertEquals(mapOf(ownA to saved(s(2, 7), 200)), moved.progress)
        }
    }

    // AC-10, AC-14
    @Test fun the_chunk_va_the_vocab_cung_so_thi_gop_lich() {
        val id = VocabIds.ofChunk("abc")
        val moved = move(
            listOf(card("chunk-abc", saved(s(0, 1), 100)), card("vocab-$id", saved(s(2, 7), 200))),
            ownWords = setOf(id),
        )
        assertEquals(mapOf(id to saved(s(2, 7), 200)), moved.progress)
        assertTrue(moved.lessons.isEmpty())
    }

    // ---- move: chuyển lại lần nữa ----

    // AC-11, AC-14, AC-16
    @Test fun chuyen_lan_hai_voi_ket_qua_lan_mot_thi_khong_co_gi_moi() {
        val cards = listOf(
            card("chunk-abc", saved(s(2, 7), 100)),
            card("own-abc", saved(s(1, 3), 100)),
            card("vocab-5", saved(s(3, 14), 100)),
            card("vocab-$ownA"),
        )
        val before = mapOf(5 to saved(s(0, 1), 50), VocabIds.ofChunk("abc") to saved(s(0, 1), 500))
        val first = move(cards, before)
        assertEquals(saved(s(2, 7), 501), first.progress[VocabIds.ofChunk("abc")])

        val second = move(cards, before + first.progress, first.lessons.flatten().map { it.id }.toSet())
        assertTrue(second.progress.isEmpty())
        assertTrue(second.lessons.isEmpty())
        assertEquals(first.renamed, second.renamed)
    }
}

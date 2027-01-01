package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class LockVocabRotateTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun words(n: Int) = (0 until n).map { VocabEntry(it, "w$it", "nghĩa $it") }

    private val notice = LockSpot.NOTICE
    private val widget = LockSpot.WIDGET
    private val page = LockSpot.PAGE

    /** Mọi tổ hợp 1, 2, 3 chỗ, có đảo thứ tự. */
    private val cacBoCho = listOf(
        listOf(notice), listOf(widget), listOf(page),
        listOf(notice, widget), listOf(page, notice), listOf(widget, page),
        listOf(notice, widget, page), listOf(page, widget, notice),
    )

    private class Chon(val ten: String, val pick: (Int?, Set<Int>) -> Int?)

    /** pick giả tất định: lấy từ đầu tiên theo thứ tự [pool] mà tránh được, đúng quy ước của next. */
    private fun gia(pool: List<Int>): (Int?, Set<Int>) -> Int? = { last, taken ->
        pool.firstOrNull { it != last && it !in taken }
            ?: last?.takeIf { it in pool && it !in taken }
            ?: pool.firstOrNull { it != last }
            ?: pool.firstOrNull()
    }

    /** Gọi [kiem] với nextPicked thật và next thật (200 hạt giống) và hai pick giả tất định. */
    private fun voiMoiCachChon(n: Int, kiem: (Chon) -> Unit) {
        val all = words(n)
        repeat(200) { seed ->
            val r1 = Random(seed)
            kiem(Chon("nextPicked hạt $seed") { last, taken ->
                LockScreenVocab.nextPicked(all, emptyMap(), today, last, taken, r1)?.id
            })
            val r2 = Random(seed)
            kiem(Chon("next hạt $seed") { last, taken ->
                LockScreenVocab.next(all, emptyMap(), today, last, taken, r2)?.id
            })
        }
        kiem(Chon("giả tăng dần", gia((0 until n).toList())))
        kiem(Chon("giả giảm dần", gia((0 until n).toList().reversed())))
    }

    /** Mọi cách gán [k] từ khác nhau trong [n] từ. */
    private fun ganKhacNhau(k: Int, n: Int): List<List<Int>> =
        if (k == 0) listOf(emptyList())
        else ganKhacNhau(k - 1, n).flatMap { dau -> (0 until n).filter { it !in dau }.map { dau + it } }

    /** Kiểm AC-9 khi đủ từ: đủ mọi chỗ, từ mới khác nhau, khác từ cũ của chính nó, ưu tiên từ chưa chỗ nào hiện. */
    private fun kiemDoiDuTu(spots: List<LockSpot>, shown: Map<LockSpot, Int>, n: Int, chon: Chon) {
        val kq = LockScreenVocab.rotate(spots, shown, chon.pick)
        val moTa = "${chon.ten}, n=$n, spots=$spots, shown=$shown, kết quả=$kq"
        assertEquals(moTa, spots.toSet(), kq.keys)
        assertEquals("trùng từ: $moTa", spots.size, kq.values.toSet().size)
        assertTrue("ngoài bộ từ: $moTa", kq.values.all { it in 0 until n })
        spots.forEach { assertNotEquals("$it đứng yên: $moTa", shown[it], kq.getValue(it)) }
        val dangHien = spots.mapNotNull { shown[it] }.toSet()
        val chuaHien = (0 until n).count { it !in dangHien }
        assertEquals(
            "chưa ưu tiên từ chưa hiện: $moTa",
            minOf(spots.size, chuaHien),
            kq.values.count { it !in dangHien },
        )
    }

    // AC-9
    @Test fun mot_cho_doi_sang_tu_khac() {
        listOf(2, 3, 20).forEach { n ->
            voiMoiCachChon(n) { chon ->
                listOf(0, n - 1).forEach { cu -> kiemDoiDuTu(listOf(notice), mapOf(notice to cu), n, chon) }
            }
        }
    }

    // AC-9: số từ hơn số chỗ đúng 1
    @Test fun so_tu_hon_so_cho_1_thi_dung_tu_chua_hien_va_khong_cho_nao_dung_yen() {
        cacBoCho.forEach { spots ->
            val n = spots.size + 1
            val gan = ganKhacNhau(spots.size, n)
            voiMoiCachChon(n) { chon ->
                gan.forEach { ids -> kiemDoiDuTu(spots, spots.zip(ids).toMap(), n, chon) }
            }
        }
    }

    // AC-9: số từ nhiều hơn hẳn
    @Test fun nhieu_tu_thi_moi_cho_nhan_tu_chua_cho_nao_hien() {
        cacBoCho.forEach { spots ->
            voiMoiCachChon(20) { chon ->
                kiemDoiDuTu(spots, spots.zip(listOf(0, 1, 2)).toMap(), 20, chon)
                kiemDoiDuTu(spots, spots.zip(listOf(19, 7, 3)).toMap(), 20, chon)
            }
        }
    }

    // AC-9: từ đang hiện đều đến hạn ôn vẫn ưu tiên từ chưa chỗ nào hiện
    @Test fun tu_dang_hien_den_han_thi_van_uu_tien_tu_chua_hien() {
        val progress = (0..1).associateWith { SpacedRepetition.Schedule(1, today) }
        repeat(200) { seed ->
            val r = Random(seed)
            val kq = LockScreenVocab.rotate(listOf(notice, widget), mapOf(notice to 0, widget to 1)) { last, taken ->
                LockScreenVocab.next(words(4), progress, today, last, taken, r)?.id
            }
            assertEquals("hạt $seed", setOf(2, 3), kq.values.toSet())
            assertEquals("hạt $seed", setOf(notice, widget), kq.keys)
        }
    }

    // AC-9
    @Test fun hai_cho_dang_trung_tu_va_du_tu_thi_tach_ra_hai_tu_khac() {
        listOf(3, 4, 10).forEach { n ->
            voiMoiCachChon(n) { chon ->
                kiemDoiDuTu(listOf(notice, widget), mapOf(notice to 0, widget to 0), n, chon)
            }
        }
    }

    // AC-9: không thể vừa khác từ cũ vừa khác nhau thì ưu tiên khác nhau giữa các chỗ
    @Test fun hai_tu_hai_cho_dang_trung_tu_thi_ket_qua_la_hai_tu_khac_nhau() {
        val spots = listOf(notice, widget)
        voiMoiCachChon(2) { chon ->
            listOf(0, 1).forEach { cu ->
                val kq = LockScreenVocab.rotate(spots, spots.associateWith { cu }, chon.pick)
                assertEquals("${chon.ten}, cũ=$cu", spots.toSet(), kq.keys)
                assertEquals("${chon.ten}, cũ=$cu, kq=$kq", setOf(0, 1), kq.values.toSet())
            }
        }
    }

    // AC-9
    @Test fun ba_cho_co_hai_cho_trung_tu_thi_ba_tu_moi_khac_nhau() {
        listOf(3, 4, 10).forEach { n ->
            voiMoiCachChon(n) { chon ->
                kiemDoiDuTu(listOf(notice, widget, page), mapOf(notice to 0, widget to 0, page to 1), n, chon)
                kiemDoiDuTu(listOf(notice, widget, page), mapOf(notice to 1, widget to 0, page to 0), n, chon)
            }
        }
    }

    // AC-9
    @Test fun ba_cho_cung_mot_tu_va_nhieu_tu_thi_ba_tu_moi() {
        voiMoiCachChon(10) { chon ->
            kiemDoiDuTu(listOf(notice, widget, page), mapOf(notice to 0, widget to 0, page to 0), 10, chon)
        }
    }

    // AC-9: thiếu khoá
    @Test fun cho_chua_co_tu_thi_ca_ba_cho_nhan_tu_khac_nhau() {
        listOf(3, 4, 20).forEach { n ->
            voiMoiCachChon(n) { chon ->
                kiemDoiDuTu(listOf(notice, widget, page), emptyMap(), n, chon)
            }
        }
    }

    // AC-9: thiếu khoá một phần
    @Test fun mot_cho_co_tu_hai_cho_chua_co_thi_van_khac_nhau() {
        listOf(3, 5, 20).forEach { n ->
            voiMoiCachChon(n) { chon ->
                kiemDoiDuTu(listOf(notice, widget, page), mapOf(widget to 0), n, chon)
            }
        }
    }

    // AC-9, AC-10: 2 từ 2 chỗ, một chỗ chưa có từ
    @Test fun hai_tu_hai_cho_thieu_mot_khoa_thi_cho_co_tu_van_doi() {
        voiMoiCachChon(2) { chon ->
            val kq = LockScreenVocab.rotate(listOf(notice, widget), mapOf(notice to 0), chon.pick)
            assertEquals(chon.ten, mapOf(notice to 1, widget to 0), kq)
        }
    }

    // AC-4, AC-9: từ cũ của chỗ đang tắt không bị giữ
    @Test fun tu_cua_cho_dang_tat_khong_bi_giu_va_cho_tat_khong_co_trong_ket_qua() {
        voiMoiCachChon(2) { chon ->
            val kq = LockScreenVocab.rotate(listOf(notice), mapOf(notice to 0, page to 1), chon.pick)
            assertEquals(chon.ten, mapOf(notice to 1), kq)
        }
    }

    // AC-10
    @Test fun hai_tu_hai_cho_thi_doi_cheo() {
        listOf(listOf(notice, widget), listOf(widget, notice), listOf(page, notice), listOf(widget, page)).forEach { spots ->
            val (a, b) = spots
            voiMoiCachChon(2) { chon ->
                listOf(0 to 1, 1 to 0).forEach { (x, y) ->
                    val kq = LockScreenVocab.rotate(spots, mapOf(a to x, b to y), chon.pick)
                    assertEquals("${chon.ten}, $spots $x/$y", mapOf(a to y, b to x), kq)
                }
            }
        }
    }

    // AC-10
    @Test fun ba_tu_ba_cho_thi_hoan_vi_khong_cho_nao_dung_yen() {
        listOf(
            listOf(notice, widget, page), listOf(notice, page, widget), listOf(widget, notice, page),
            listOf(widget, page, notice), listOf(page, notice, widget), listOf(page, widget, notice),
        ).forEach { spots ->
            val gan = ganKhacNhau(3, 3)
            voiMoiCachChon(3) { chon ->
                gan.forEach { ids -> kiemDoiDuTu(spots, spots.zip(ids).toMap(), 3, chon) }
            }
        }
    }

    // AC-10
    @Test fun mot_tu_mot_cho_thi_giu_nguyen() {
        LockSpot.values().forEach { spot ->
            voiMoiCachChon(1) { chon ->
                assertEquals(chon.ten, mapOf(spot to 0), LockScreenVocab.rotate(listOf(spot), mapOf(spot to 0), chon.pick))
            }
        }
    }

    // AC-11
    @Test fun mot_tu_nhieu_cho_thi_cho_nao_cung_hien_tu_do() {
        listOf(listOf(notice, widget), listOf(notice, widget, page)).forEach { spots ->
            voiMoiCachChon(1) { chon ->
                listOf(emptyMap(), spots.associateWith { 0 }, mapOf(spots[0] to 0)).forEach { shown ->
                    val kq = LockScreenVocab.rotate(spots, shown, chon.pick)
                    assertEquals("${chon.ten}, shown=$shown", spots.associateWith { 0 }, kq)
                }
            }
        }
    }

    // AC-11
    @Test fun hai_tu_ba_cho_thi_moi_tu_hien_it_nhat_mot_cho() {
        val spots = listOf(notice, widget, page)
        // mọi cách gán 2 từ cho 3 chỗ (kể cả cả ba trùng), thêm chưa có từ nào và thiếu khoá
        val cacShown = (0..7).map { bit -> spots.mapIndexed { i, s -> s to ((bit shr i) and 1) }.toMap() } +
            listOf(emptyMap(), mapOf(notice to 0), mapOf(page to 1))
        voiMoiCachChon(2) { chon ->
            cacShown.forEach { shown ->
                val kq = LockScreenVocab.rotate(spots, shown, chon.pick)
                assertEquals("${chon.ten}, shown=$shown", spots.toSet(), kq.keys)
                assertEquals("${chon.ten}, shown=$shown, kq=$kq", setOf(0, 1), kq.values.toSet())
            }
        }
    }

    // AC-3: pick trả null khi không có từ nào
    @Test fun pick_luon_tra_null_thi_ket_qua_rong() {
        cacBoCho.forEach { spots ->
            assertTrue(LockScreenVocab.rotate(spots, emptyMap()) { _, _ -> null }.isEmpty())
            assertTrue(LockScreenVocab.rotate(spots, spots.associateWith { 0 }) { _, _ -> null }.isEmpty())
        }
    }

    // AC-3
    @Test fun nguon_rong_thi_khong_loi_va_khong_co_tu() {
        cacBoCho.forEach { spots ->
            val kq = LockScreenVocab.rotate(spots, spots.associateWith { 5 }) { last, taken ->
                LockScreenVocab.nextPicked(emptyList(), emptyMap(), today, last, taken, Random(1))?.id
            }
            assertTrue("$spots -> $kq", kq.isEmpty())
        }
    }

    // AC-9: không chỗ nào bật
    @Test fun khong_co_cho_nao_thi_ket_qua_rong() {
        voiMoiCachChon(5) { chon ->
            assertTrue(chon.ten, LockScreenVocab.rotate(emptyList(), mapOf(notice to 0), chon.pick).isEmpty())
        }
    }
}

package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DeckImportTest {
    private fun parse(input: String, existing: List<Flashcard> = emptyList()) = DeckImport.parse(input, existing)
    private fun one(input: String) = parse(input).cards.single()
    private fun card(text: String) = Flashcard("id-$text", text, "nghĩa", "deck-1", SpacedRepetition.NEW)
    private fun existing(n: Int) = (1..n).map { card("old$it") }
    private fun lines(n: Int) = (1..n).joinToString("\n") { "w$it: m$it" }
    private fun skip(line: Int, reason: SkipReason) = SkippedLine(line, reason)

    // AC-11
    @Test fun tach_bang_tung_loai_dau() {
        val expected = CardDraft("apple", "táo")
        for (line in listOf("apple\ttáo", "apple - táo", "apple – táo", "apple — táo", "apple: táo", "apple:táo", "apple; táo")) {
            assertEquals(line, expected, one(line))
        }
    }

    // AC-11
    @Test fun tab_uu_tien_hon_gach_ngang() {
        assertEquals(CardDraft("a - b", "c"), one("a - b\tc"))
    }

    // AC-11
    @Test fun gach_ngang_uu_tien_hon_hai_cham_du_dung_sau() {
        assertEquals(CardDraft("time: noun", "thời gian"), one("time: noun - thời gian"))
    }

    // AC-11
    @Test fun hai_cham_uu_tien_hon_cham_phay_du_dung_sau() {
        assertEquals(CardDraft("apple; fruit", "táo"), one("apple; fruit: táo"))
    }

    // AC-11
    @Test fun cham_phay_trong_nghia_duoc_giu() {
        assertEquals(CardDraft("apple", "táo; trái táo"), one("apple: táo; trái táo"))
    }

    // AC-11
    @Test fun tach_o_lan_xuat_hien_dau_tien() {
        assertEquals(CardDraft("a", "b - c"), one("a - b - c"))
        assertEquals(CardDraft("d", "e:f"), one("d:e:f"))
    }

    // AC-11
    @Test fun gach_noi_lien_khong_phai_dau_tach() {
        assertEquals(CardDraft("well-known", "nổi tiếng"), one("well-known - nổi tiếng"))
        assertEquals(listOf(skip(1, SkipReason.NO_SEPARATOR)), parse("well-known").skipped)
    }

    // AC-11
    @Test fun dau_phay_khong_phai_dau_tach() {
        val p = parse("apple, táo")
        assertEquals(emptyList<CardDraft>(), p.cards)
        assertEquals(listOf(skip(1, SkipReason.NO_SEPARATOR)), p.skipped)
    }

    // AC-12
    @Test fun cot_thu_ba_cua_dong_tab_la_vi_du_cot_sau_bo_qua() {
        assertEquals(CardDraft("apple", "táo", "I eat an apple."), one("apple\ttáo\t I eat an apple. \ttag1\ttag2"))
    }

    // AC-13
    @Test fun dong_trong_va_chu_thich_khong_tinh_la_loi() {
        val p = parse("#separator:tab\n\n   \napple: táo\n# ghi chú - abc\n")
        assertEquals(listOf(CardDraft("apple", "táo")), p.cards)
        assertEquals(emptyList<SkippedLine>(), p.skipped)
        assertEquals(0, p.overflow)
    }

    // AC-13
    @Test fun crlf_xu_ly_nhu_lf() {
        val p = parse("apple\ttáo\tex\r\n\r\npear: lê\r\n")
        assertEquals(listOf(CardDraft("apple", "táo", "ex"), CardDraft("pear", "lê")), p.cards)
        assertEquals(emptyList<SkippedLine>(), p.skipped)
    }

    // AC-14
    @Test fun so_dong_tinh_ca_dong_trong_va_chu_thich() {
        val p = parse("# đầu file\r\n\r\napple: táo\r\n\r\nhỏng\r\npear: lê")
        assertEquals(listOf(skip(5, SkipReason.NO_SEPARATOR)), p.skipped)
        assertEquals(listOf("apple", "pear"), p.cards.map { it.text })
    }

    // AC-14
    @Test fun thieu_mot_mat() {
        val p = parse(" - táo\napple - \npear:\n:lê\nplum\t")
        assertEquals((1..5).map { skip(it, SkipReason.MISSING_SIDE) }, p.skipped)
        assertEquals(emptyList<CardDraft>(), p.cards)
    }

    // AC-14
    @Test fun mat_truoc_200_nhan_201_bo() {
        val ok = "a".repeat(200)
        val p = parse("$ok: x\n${"b".repeat(201)}: y")
        assertEquals(listOf(CardDraft(ok, "x")), p.cards)
        assertEquals(listOf(skip(2, SkipReason.TOO_LONG)), p.skipped)
    }

    // AC-14
    @Test fun mat_sau_500_nhan_501_bo_khong_cat_cut() {
        val ok = "m".repeat(500)
        val p = parse("a: $ok\nb: ${"m".repeat(501)}")
        assertEquals(listOf(CardDraft("a", ok)), p.cards)
        assertEquals(listOf(skip(2, SkipReason.TOO_LONG)), p.skipped)
    }

    // AC-14, AC-6
    @Test fun vi_du_500_nhan_501_bo() {
        val ok = "e".repeat(500)
        val p = parse("a\tb\t$ok\nc\td\t${"e".repeat(501)}")
        assertEquals(listOf(CardDraft("a", "b", ok)), p.cards)
        assertEquals(listOf(skip(2, SkipReason.TOO_LONG)), p.skipped)
    }

    // AC-6
    @Test fun do_dai_dem_sau_khi_bo_khoang_trang() {
        val front = "a".repeat(200)
        assertEquals(CardDraft(front, "x"), one("   $front   :   x   "))
    }

    // AC-15
    @Test fun trung_the_da_co_khac_hoa_thuong_va_khoang_trang() {
        val p = parse("  ICE    Cream : kem", listOf(card("ice cream")))
        assertEquals(emptyList<CardDraft>(), p.cards)
        assertEquals(listOf(skip(1, SkipReason.DUPLICATE)), p.skipped)
    }

    // AC-15
    @Test fun trung_dong_hop_le_phia_tren_du_mat_sau_khac() {
        val p = parse("apple: táo\n APPLE - quả táo")
        assertEquals(listOf(CardDraft("apple", "táo")), p.cards)
        assertEquals(listOf(skip(2, SkipReason.DUPLICATE)), p.skipped)
    }

    // AC-15
    @Test fun dong_loi_khong_tinh_la_dong_phia_tren() {
        val p = parse("apple: ${"m".repeat(501)}\napple: táo")
        assertEquals(listOf(CardDraft("apple", "táo")), p.cards)
        assertEquals(listOf(skip(1, SkipReason.TOO_LONG)), p.skipped)
    }

    // AC-14 (thứ tự lý do)
    @Test fun thieu_mat_bao_truoc_qua_dai() {
        assertEquals(listOf(skip(1, SkipReason.MISSING_SIDE)), parse(" - " + "m".repeat(501)).skipped)
    }

    // AC-14 (thứ tự lý do)
    @Test fun qua_dai_bao_truoc_trung() {
        val p = parse("apple: " + "m".repeat(501), listOf(card("apple")))
        assertEquals(listOf(skip(1, SkipReason.TOO_LONG)), p.skipped)
    }

    // AC-16
    @Test fun dung_500_the_vao_bo_rong_khong_du() {
        val p = parse(lines(500))
        assertEquals(500, p.cards.size)
        assertEquals(0, p.overflow)
    }

    // AC-16
    @Test fun the_thu_501_tinh_vao_phan_du_khong_vao_danh_sach_loi() {
        val p = parse(lines(501))
        assertEquals(500, p.cards.size)
        assertEquals("w500", p.cards.last().text)
        assertEquals(1, p.overflow)
        assertEquals(emptyList<SkippedLine>(), p.skipped)
    }

    // AC-16
    @Test fun chi_nhan_den_khi_bo_du_500() {
        val p = parse(lines(5), existing(498))
        assertEquals(listOf("w1", "w2"), p.cards.map { it.text })
        assertEquals(3, p.overflow)
    }

    // AC-16
    @Test fun bo_da_day_thi_tat_ca_la_phan_du() {
        val p = parse(lines(3), existing(500))
        assertEquals(emptyList<CardDraft>(), p.cards)
        assertEquals(3, p.overflow)
    }

    // AC-16
    @Test fun phan_du_khong_dem_dong_loi_va_dong_trung() {
        val p = parse("a: 1\nb: 2\nhỏng\nold1: x\nc: 3", existing(499))
        assertEquals(listOf("a"), p.cards.map { it.text })
        assertEquals(listOf(skip(3, SkipReason.NO_SEPARATOR), skip(4, SkipReason.DUPLICATE)), p.skipped)
        assertEquals(2, p.overflow)
    }

    // AC-17
    @Test fun van_ban_rong_khong_co_gi_de_nhap() {
        assertEquals(ImportPreview(emptyList(), emptyList(), 0), parse(""))
    }
}

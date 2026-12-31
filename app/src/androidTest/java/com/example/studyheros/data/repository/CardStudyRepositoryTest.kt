package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.SpacedRepetition
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/** Học thẻ trong Sổ tay trên database thật của app (việc 87). */
@RunWith(AndroidJUnit4::class)
class CardStudyRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store by lazy { CardStore(context) }
    private val study by lazy { CardStudyRepository(context) }
    private val review by lazy { ReviewRepository(context) }
    private val created = mutableListOf<String>()
    private val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))

    // chỉ chạy với khách: tài khoản đăng nhập sẽ đồng bộ dữ liệu test lên máy chủ
    @Before fun guestOnly() {
        assumeTrue(AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX)
    }

    @After fun cleanUp() = runBlocking<Unit> { created.forEach { store.delete(it) } }

    private fun ownId() = "own-" + UUID.randomUUID()

    private suspend fun add(schedule: SpacedRepetition.Schedule, id: String = ownId(), example: String = ""): Flashcard =
        Flashcard(id, "zzTest $id", "nghĩa thử", "", schedule, example).also { created += id; store.upsert(it) }

    private suspend fun load(id: String) = store.all().firstOrNull { it.id == id }
    private suspend fun schedule(card: Flashcard) = load(card.id)!!.schedule
    private suspend fun cardIds() = store.all().map { it.id }.toSet()
    private fun at(level: Int, date: LocalDate) = SpacedRepetition.Schedule(level, date)

    private fun assertWrong(s: SpacedRepetition.Schedule, lapses: Int) {
        assertEquals(0, s.level)
        assertEquals(today, s.nextReview)
        assertFalse(s.mastered)
        assertEquals(lapses, s.lapses)
        assertTrue(s.lapsedOn(today))
    }

    // AC-12: thẻ tự thêm chưa đến hạn
    @Test fun sai_the_chua_den_han_thi_den_han_ngay_va_cong_mot_lan_sai() = runBlocking<Unit> {
        val card = add(at(2, today.plusDays(5)))
        study.review(listOf(card.id), Recall.FORGOT, today)
        assertWrong(schedule(card), 1)
    }

    // AC-12
    @Test fun sai_the_da_thuoc_thi_het_da_thuoc() = runBlocking<Unit> {
        val card = add(SpacedRepetition.Schedule(3, today.minusDays(1), mastered = true))
        study.review(listOf(card.id), Recall.FORGOT, today)
        assertWrong(schedule(card), 1)
    }

    // AC-12: tối đa 5 lần sai
    @Test fun sai_khi_da_co_nam_lan_sai_thi_van_la_nam() = runBlocking<Unit> {
        val card = add(SpacedRepetition.Schedule(0, today, lapses = 5, lapsedAt = today.minusDays(1).atTime(8, 0)))
        study.review(listOf(card.id), Recall.FORGOT, today)
        assertWrong(schedule(card), 5)
    }

    // AC-13
    @Test fun nho_the_den_han_dung_hom_nay_thi_len_muc() = runBlocking<Unit> {
        val card = add(at(0, today))
        study.review(listOf(card.id), Recall.REMEMBERED, today)
        assertEquals(at(1, today.plusDays(3)), schedule(card))
    }

    // AC-13
    @Test fun nho_the_chua_den_han_thi_giu_lich() = runBlocking<Unit> {
        val card = add(at(1, today.plusDays(1)))
        study.review(listOf(card.id), Recall.REMEMBERED, today)
        assertEquals(at(1, today.plusDays(1)), schedule(card))
    }

    // AC-13, AC-23
    @Test fun chua_chac_the_den_han_thi_on_lai_ngay_mai_khong_cong_lan_sai() = runBlocking<Unit> {
        val card = add(at(2, today))
        study.review(listOf(card.id), Recall.SHAKY, today)
        assertEquals(at(0, today.plusDays(1)), schedule(card))
    }

    // AC-13
    @Test fun chua_chac_the_chua_den_han_thi_cung_on_lai_ngay_mai() = runBlocking<Unit> {
        val card = add(at(2, today.plusDays(5)))
        study.review(listOf(card.id), Recall.SHAKY, today)
        assertEquals(at(0, today.plusDays(1)), schedule(card))
    }

    // AC-13: đã sai hôm nay thì làm đúng lại không gỡ
    @Test fun da_sai_hom_nay_roi_dung_thi_van_o_lai_on_tap() = runBlocking<Unit> {
        val card = add(at(1, today.plusDays(2)))
        study.review(listOf(card.id), Recall.FORGOT, today)
        val wrong = schedule(card)
        study.review(listOf(card.id), Recall.REMEMBERED, today)
        assertEquals(wrong, schedule(card))
        study.review(listOf(card.id), Recall.SHAKY, today)
        assertEquals(wrong, schedule(card))
    }

    // AC-12, AC-13
    @Test fun sai_them_trong_ngay_thi_cong_tiep() = runBlocking<Unit> {
        val card = add(at(0, today))
        study.review(listOf(card.id), Recall.FORGOT, today)
        study.review(listOf(card.id), Recall.FORGOT, today)
        assertWrong(schedule(card), 2)
    }

    // AC-13
    @Test fun sai_tu_hom_qua_roi_nho_thi_go_mot_lan_sai() = runBlocking<Unit> {
        val yesterday: LocalDateTime = today.minusDays(1).atTime(8, 0)
        val card = add(SpacedRepetition.Schedule(0, today.minusDays(1), lapses = 2, lapsedAt = yesterday))
        study.review(listOf(card.id), Recall.REMEMBERED, today)
        assertEquals(SpacedRepetition.Schedule(0, today.plusDays(1), lapses = 1, lapsedAt = yesterday), schedule(card))
    }

    // AC-23
    @Test fun ghi_cho_moi_the_da_chon_va_khong_dung_toi_the_khac() = runBlocking<Unit> {
        val first = add(at(0, today))
        val second = add(at(1, today))
        val other = add(at(0, today))
        study.review(listOf(first.id, second.id), Recall.REMEMBERED, today)
        assertEquals(at(1, today.plusDays(3)), schedule(first))
        assertEquals(at(2, today.plusDays(7)), schedule(second))
        assertEquals(at(0, today), schedule(other))
    }

    // AC-17
    @Test fun the_da_xoa_khong_song_lai_va_cac_the_con_lai_van_duoc_ghi() = runBlocking<Unit> {
        val gone = add(at(0, today))
        val kept = add(at(0, today))
        store.delete(gone.id)
        study.review(listOf(gone.id, kept.id), Recall.FORGOT, today)
        assertNull(load(gone.id))
        assertWrong(schedule(kept), 1)
    }

    // AC-17
    @Test fun id_khong_co_trong_so_tay_thi_khong_tao_the() = runBlocking<Unit> {
        val before = cardIds()
        val unknown = ownId().also { created += it }
        study.review(listOf(unknown), Recall.FORGOT, today)
        assertEquals(before, cardIds())
    }

    // AC-27, AC-11
    @Test fun hoc_the_khong_ghi_tien_do_tu_vung_va_khong_doi_so_the() = runBlocking<Unit> {
        val dao = AppDatabase.get(context).user()
        val owner = AccountStorage.owner(context)
        val number = 0x60000000 + (System.nanoTime() % 0x0FFFFFFF).toInt()
        val cards = listOf(
            add(at(0, today), "vocab-$number"),
            add(at(0, today), "chunk-zzTest-" + UUID.randomUUID()),
            add(at(0, today)),
        )
        val progress = dao.vocabProgress(owner).toSet()
        val before = cardIds()
        for (recall in listOf(Recall.FORGOT, Recall.SHAKY, Recall.REMEMBERED)) study.review(cards.map { it.id }, recall, today)
        assertEquals(progress, dao.vocabProgress(owner).toSet())
        assertEquals(before, cardIds())
    }

    // AC-21
    @Test fun cau_viet_giup_duoc_luu_vao_the_trong_cau_va_khong_doi_lich() = runBlocking<Unit> {
        val card = add(SpacedRepetition.Schedule(0, today, lapses = 2, lapsedAt = today.atTime(0, 0)))
        val before = cardIds()
        store.addExample(card.id, card.text, "This is ${card.text} here.")
        assertEquals(card.copy(example = "This is ${card.text} here."), load(card.id))
        assertEquals(before, cardIds())
    }

    // AC-21
    @Test fun khong_de_cau_nguoi_hoc_da_viet() = runBlocking<Unit> {
        val card = add(at(0, today), example = "Câu tự viết.")
        store.addExample(card.id, card.text, "This is ${card.text} here.")
        assertEquals(card, load(card.id))
    }

    // AC-21
    @Test fun the_da_doi_cum_thi_khong_ghi_cau() = runBlocking<Unit> {
        val card = add(at(0, today))
        store.addExample(card.id, "cụm cũ trước khi sửa", "Một câu nào đó.")
        assertEquals(card, load(card.id))
    }

    // AC-21
    @Test fun ghi_cau_khong_lam_the_da_xoa_song_lai() = runBlocking<Unit> {
        val card = add(at(0, today))
        store.delete(card.id)
        store.addExample(card.id, card.text, "This is ${card.text} here.")
        assertNull(load(card.id))
    }

    // Tên hai tham số câu của Phrase (example, exampleVi) là giả định: chữ ký được giao bị cụt sau phần KDoc.
    private fun phrase(text: String, example: String) =
        Phrase(text = text, meaning = "nghĩa Gemini", example = example, exampleVi = "Nghĩa của câu.")

    // AC-21: khoá là id thẻ; chỉ thêm câu, nghĩa và lịch của thẻ giữ nguyên
    @Test fun them_nhieu_cau_thi_moi_the_nhan_dung_cau_cua_minh() = runBlocking<Unit> {
        val first = add(SpacedRepetition.Schedule(0, today, lapses = 2, lapsedAt = today.atTime(0, 0)))
        val second = add(at(2, today.plusDays(5)))
        val other = add(at(0, today))
        val before = cardIds()
        study.addExamples(
            mapOf(
                first.id to phrase(first.text, "One: ${first.text} here."),
                second.id to phrase(second.text, "Two: ${second.text} here."),
            ),
        )
        assertEquals(first.copy(example = "One: ${first.text} here."), load(first.id))
        assertEquals(second.copy(example = "Two: ${second.text} here."), load(second.id))
        assertEquals(other, load(other.id))
        assertEquals(before, cardIds())
    }

    // AC-21
    @Test fun them_cau_bo_qua_the_co_cau_da_xoa_hoac_doi_cum() = runBlocking<Unit> {
        val written = add(at(0, today), example = "Câu tự viết.")
        val gone = add(at(0, today))
        val renamed = add(at(0, today))
        val recased = add(at(0, today))
        val fine = add(at(0, today))
        store.delete(gone.id)
        study.addExamples(
            mapOf(
                written.id to phrase(written.text, "New: ${written.text} here."),
                gone.id to phrase(gone.text, "New: ${gone.text} here."),
                renamed.id to phrase("cụm cũ trước khi sửa", "Một câu nào đó."),
                recased.id to phrase(recased.text.uppercase(), "New: ${recased.text} here."), // so đúng từng ký tự
                fine.id to phrase(fine.text, "New: ${fine.text} here."),
            ),
        )
        assertEquals(written, load(written.id))
        assertNull(load(gone.id))
        assertEquals(renamed, load(renamed.id))
        assertEquals(recased, load(recased.id))
        assertEquals(fine.copy(example = "New: ${fine.text} here."), load(fine.id))
    }

    // AC-21: câu chỉ toàn khoảng trắng coi là trống
    @Test fun cau_chi_co_khoang_trang_thi_duoc_ghi_de() = runBlocking<Unit> {
        val card = add(at(0, today), example = "   ")
        study.addExamples(mapOf(card.id to phrase(card.text, "This is ${card.text} here.")))
        assertEquals(card.copy(example = "This is ${card.text} here."), load(card.id))
    }

    // AC-8, AC-18, AC-25
    @Test fun lay_cum_dung_thu_tu_chon_va_bo_the_khong_con()= runBlocking<Unit> {
        val first = add(at(0, today), example = "Câu một.")
        val gone = add(at(0, today))
        val last = add(at(0, today), example = "Câu ba.")
        store.delete(gone.id)
        val before = cardIds()
        val chunks = study.chunks(listOf(last.id, gone.id, ownId(), first.id))
        assertEquals(listOf(last.id, first.id), chunks.map { it.id })
        assertEquals(listOf(last.text, first.text), chunks.map { it.text })
        assertEquals(listOf("nghĩa thử", "nghĩa thử"), chunks.map { it.meaning })
        assertEquals(listOf("Câu ba.", "Câu một."), chunks.map { it.example })
        assertEquals(before, cardIds()) // AC-11
    }

    // AC-8
    @Test fun khong_chon_the_nao_thi_khong_co_cum() = runBlocking<Unit> {
        assertTrue(study.chunks(emptyList()).isEmpty())
    }

    // AC-14
    @Test fun tu_sai_o_so_tay_co_ngay_trong_on_tap() = runBlocking<Unit> {
        val dueBefore = review.dueCount(today)
        val card = add(at(1, today.plusDays(3)))
        assertEquals(dueBefore, review.dueCount(today))
        study.review(listOf(card.id), Recall.FORGOT, today)
        assertEquals(dueBefore + 1, review.dueCount(today))
        assertTrue(review.queue(ReviewMode.SMART, today).any { it.id == card.id })
    }
}

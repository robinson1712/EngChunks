package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.SkipReason
import com.example.studyheros.domain.SpacedRepetition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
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
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DeckRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val decks by lazy { DeckRepository(context) }
    private val review by lazy { ReviewRepository(context) }
    private val created = mutableListOf<String>()
    private val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))

    // chỉ chạy với khách: tài khoản đăng nhập sẽ đồng bộ dữ liệu test lên máy chủ
    @Before fun guestOnly() {
        assumeTrue(AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX)
    }

    @After fun cleanUp() = runBlocking<Unit> {
        created.forEach { runCatching { decks.delete(it) } }
    }

    private fun name() = "zzT73-" + UUID.randomUUID().toString().take(8)
    private suspend fun newDeck(): String = decks.create(name()).also { created += it }
    private suspend fun add(deckId: String, text: String = name()): Flashcard {
        decks.addCard(deckId, CardDraft(text, "nghĩa $text"))
        return decks.cards(deckId).single { it.text == text }
    }
    private fun item(card: Flashcard) = ReviewItem(card, null, card.schedule.takeUnless { it.isNew })
    private suspend fun reload(card: Flashcard) = decks.cards(card.topicId).single { it.id == card.id }

    /** Thẻ quá hạn từ 2 năm trước: mức nhớ gần 0 nên luôn nằm đầu "App gợi ý". */
    private suspend fun overdue(deckId: String): Flashcard {
        val card = add(deckId)
        review.answer(item(card), false, today.minusYears(2))
        return reload(card)
    }

    private suspend fun queuedIds(on: LocalDate = today) = review.queue(ReviewMode.SMART, on).map { it.id }
    private fun at(level: Int, date: LocalDate) = SpacedRepetition.Schedule(level, date)

    // AC-25
    @Test fun the_tao_va_nhap_o_trang_thai_moi_khong_bao_gio_den_han() = runBlocking<Unit> {
        val future = today.plusYears(100)
        val before = review.dueCount(future)
        val id = newDeck()
        add(id)
        decks.import(id, "${name()}: nghĩa")
        val cards = decks.cards(id)
        assertEquals(2, cards.size)
        assertTrue(cards.all { it.schedule.isNew })
        assertEquals(before, review.dueCount(future))
        assertTrue(review.queue(ReviewMode.SMART, future).none { it.card?.topicId == id })
    }

    // AC-26
    @Test fun cham_the_moi_nho_thi_muc_1_on_sau_3_ngay() = runBlocking<Unit> {
        val card = add(newDeck())
        review.answer(item(card), true, today)
        assertEquals(at(1, today.plusDays(3)), reload(card).schedule)
    }

    // AC-26
    @Test fun cham_the_moi_chua_nho_thi_on_ngay_mai() = runBlocking<Unit> {
        val card = add(newDeck())
        review.answer(item(card), false, today)
        assertEquals(at(0, today.plusDays(1)), reload(card).schedule)
    }

    // AC-27
    @Test fun cham_dung_han_di_qua_cac_muc_den_da_thuoc() = runBlocking<Unit> {
        var card = add(newDeck())
        for ((day, level, next) in listOf(Triple(0L, 1, 3L), Triple(3L, 2, 10L), Triple(10L, 3, 24L))) {
            review.answer(item(card), true, today.plusDays(day))
            card = reload(card)
            assertEquals(at(level, today.plusDays(next)), card.schedule)
        }
        review.answer(item(card), true, today.plusDays(24))
        assertEquals(SpacedRepetition.Schedule(3, today.plusDays(24), true), reload(card).schedule)
    }

    // AC-27
    @Test fun the_den_han_chua_nho_ve_muc_0() = runBlocking<Unit> {
        val card = add(newDeck())
        review.answer(item(card), true, today.minusDays(3))
        review.answer(item(reload(card)), false, today)
        assertEquals(at(0, today.plusDays(1)), reload(card).schedule)
    }

    // AC-28
    @Test fun the_con_nho_tra_loi_dung_giu_lich_sai_thi_on_ngay_mai() = runBlocking<Unit> {
        val card = add(newDeck())
        review.answer(item(card), true, today)
        val learned = reload(card)
        review.answer(item(learned), true, today)
        assertEquals(learned.schedule, reload(card).schedule)
        review.answer(item(learned), false, today)
        assertEquals(at(0, today.plusDays(1)), reload(card).schedule)
    }

    // AC-29
    @Test fun cham_lai_bang_ban_chup_cu_van_theo_lich_moi_nhat() = runBlocking<Unit> {
        val card = add(newDeck())
        val snapshot = item(card)
        review.answer(snapshot, false, today)
        review.answer(snapshot, true, today)
        assertEquals(at(0, today.plusDays(1)), reload(card).schedule)
    }

    // AC-30
    @Test fun the_den_han_cua_bo_co_trong_goi_y_va_so_can_on() = runBlocking<Unit> {
        val before = review.dueCount(today)
        val card = overdue(newDeck())
        assertEquals(before + 1, review.dueCount(today))
        assertTrue(card.id in queuedIds())
    }

    // AC-33
    @Test fun the_moi_va_the_con_nho_khong_co_xp() = runBlocking<Unit> {
        val card = add(newDeck())
        assertEquals(0, review.answer(item(card), true, today))
        assertEquals(0, review.answer(item(reload(card)), true, today))
    }

    // AC-33
    @Test fun the_den_han_nho_hay_chua_nho_duoc_xp_nhu_nhau() = runBlocking<Unit> {
        val id = newDeck()
        val a = overdue(id)
        val b = overdue(id)
        assertEquals(2, review.answer(item(a), true, today))
        assertEquals(2, review.answer(item(b), false, today))
    }

    // AC-3
    @Test fun doi_ten_bo_khong_doi_the_va_lich() = runBlocking<Unit> {
        val id = newDeck()
        overdue(id)
        add(id)
        val before = decks.cards(id)
        val newName = name()
        decks.rename(id, newName)
        assertEquals(newName, decks.observeDeck(id).first()?.name)
        assertEquals(before, decks.cards(id))
    }

    // AC-4
    @Test fun xoa_bo_bien_mat_bo_the_va_so_den_han_bo_khac_giu_nguyen() = runBlocking<Unit> {
        val other = newDeck()
        add(other)
        val otherCards = decks.cards(other)
        val before = review.dueCount(today)
        val id = newDeck()
        val card = overdue(id)
        decks.delete(id)
        assertNull(decks.observeDeck(id).first())
        assertTrue(decks.observeDecks().first().none { it.id == id })
        assertTrue(decks.cards(id).isEmpty())
        assertEquals(before, review.dueCount(today))
        assertFalse(card.id in queuedIds())
        assertEquals(otherCards, decks.cards(other))
    }

    // AC-8
    @Test fun sua_the_giu_nguyen_lich_on() = runBlocking<Unit> {
        val card = overdue(newDeck())
        val draft = CardDraft(name(), "nghĩa mới", "ví dụ mới")
        decks.editCard(card.id, draft)
        assertEquals(card.copy(text = draft.text, meaning = draft.meaning, example = draft.example), reload(card))
    }

    // AC-9
    @Test fun xoa_the_bien_khoi_bo_so_den_han_va_phien_sau() = runBlocking<Unit> {
        val id = newDeck()
        val keep = add(id)
        val before = review.dueCount(today)
        val card = overdue(id)
        decks.deleteCard(card.id)
        assertEquals(listOf(keep.id), decks.observeCards(id).first().map { it.id })
        assertEquals(before, review.dueCount(today))
        assertFalse(card.id in queuedIds())
    }

    private fun lines(prefix: String, n: Int) = (1..n).joinToString("\n") { "$prefix-$it: nghĩa $it" }

    // AC-10
    @Test fun the_thu_501_bi_tu_choi() = runBlocking<Unit> {
        val id = newDeck()
        decks.import(id, lines("w", 500))
        assertEquals(500, decks.cards(id).size)
        // thẻ thứ 501 bị bỏ qua, không ném lỗi
        decks.addCard(id, CardDraft("thu-501", "x"))
        val p = decks.import(id, "them-1: x")
        assertTrue(p.cards.isEmpty())
        assertEquals(1, p.overflow)
        assertEquals(500, decks.cards(id).size)
    }

    // AC-17
    @Test fun nhap_cung_van_ban_hai_lan_khong_tao_the_doi() = runBlocking<Unit> {
        val id = newDeck()
        val input = lines("w", 3)
        decks.import(id, input)
        val again = decks.import(id, input)
        assertTrue(again.cards.isEmpty())
        assertEquals(List(3) { SkipReason.DUPLICATE }, again.skipped.map { it.reason })
        assertEquals(3, decks.cards(id).size)
    }

    // AC-17
    @Test fun nhap_song_song_khong_tao_the_doi() = runBlocking<Unit> {
        val id = newDeck()
        val input = lines("w", 100)
        List(2) { async(Dispatchers.IO) { decks.import(id, input) } }.awaitAll()
        assertEquals(100, decks.cards(id).size)
    }

    // AC-19
    @Test fun giu_thu_tu_tao_va_nhap_sua_the_khong_doi_thu_tu() = runBlocking<Unit> {
        val id = newDeck()
        add(id, "dau-tien")
        decks.import(id, lines("w", 30))
        add(id, "cuoi-cung")
        val expected = listOf("dau-tien") + (1..30).map { "w-$it" } + "cuoi-cung"
        val cards = decks.cards(id)
        assertEquals(expected, cards.map { it.text })
        decks.editCard(cards[5].id, CardDraft("da-sua", "x"))
        assertEquals(cards.map { it.id }, decks.cards(id).map { it.id })
    }

    // AC-34
    @Test fun cham_the_da_xoa_khong_lam_the_song_lai() = runBlocking<Unit> {
        val id = newDeck()
        val before = review.dueCount(today)
        val card = overdue(id)
        val snapshot = item(card)
        decks.deleteCard(card.id)
        assertEquals(0, review.answer(snapshot, false, today.minusDays(5)))
        assertTrue(decks.cards(id).isEmpty())
        assertEquals(before, review.dueCount(today))
        assertFalse(card.id in queuedIds())
    }

    // AC-34
    @Test fun cham_the_cua_bo_da_xoa_khong_lam_the_song_lai() = runBlocking<Unit> {
        val id = newDeck()
        val before = review.dueCount(today)
        val card = overdue(id)
        val snapshot = item(card)
        decks.delete(id)
        assertEquals(0, review.answer(snapshot, false, today.minusDays(5)))
        assertTrue(decks.cards(id).isEmpty())
        assertEquals(before, review.dueCount(today))
        assertFalse(card.id in queuedIds())
    }

    // AC-34
    @Test fun sua_the_da_xoa_khong_lam_song_lai() = runBlocking<Unit> {
        val id = newDeck()
        val card = add(id)
        decks.deleteCard(card.id)
        runCatching { decks.editCard(card.id, CardDraft(name(), "x")) }
        assertTrue(decks.cards(id).isEmpty())
    }
}

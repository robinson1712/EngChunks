package com.example.studyheros.ui.vocab

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.Vocab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Mã AC trong file này là của việc 93. */
@OptIn(ExperimentalCoroutinesApi::class)
class PhraseHinterTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích")
    private val walkTheDog = Phrase("walk the dog", "dắt chó đi dạo")
    private val catNap = Phrase("cat nap", "giấc ngủ ngắn")
    private val dogs = listOf(hotDog, walkTheDog)

    /** Gemini giả: mỗi lần hỏi là một [CompletableDeferred] để test quyết định lúc trả lời. */
    private class Fake(scope: CoroutineScope) {
        val asked = mutableListOf<String>()
        val replies = mutableListOf<CompletableDeferred<PhraseRepository.Result>>()
        var cancelled = 0
        val cache = HashMap<String, List<Phrase>>()
        /** Cụm mà form đang có, theo dòng. */
        val taken = HashMap<Int, Set<String>>()
        /** Đã đồng ý gửi chữ cho Google: ngừng gõ là tự hỏi. */
        var consented = false

        val hinter = PhraseHinter(
            scope = scope,
            cached = { query -> cache[Vocab.normalize(query)] },
            suggest = { query ->
                asked += query
                val reply = CompletableDeferred<PhraseRepository.Result>()
                replies += reply
                try {
                    reply.await().also {
                        if (it is PhraseRepository.Result.Found) cache[Vocab.normalize(query)] = it.phrases
                    }
                } catch (e: CancellationException) {
                    cancelled++
                    throw e
                }
            },
            auto = { consented },
            choices = { rowId, found -> found.filter { it.text !in taken[rowId].orEmpty() } },
        )
    }

    private fun TestScope.fake() = Fake(backgroundScope)

    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    private fun TestScope.type(f: Fake, text: String, rowId: Int = 1) {
        f.hinter.typed(rowId, text)
        runCurrent()
    }

    private fun TestScope.tap(f: Fake) {
        f.hinter.ask()
        runCurrent()
    }

    private fun TestScope.reply(f: Fake, result: PhraseRepository.Result, call: Int = f.replies.lastIndex) {
        f.replies[call].complete(result)
        runCurrent()
    }

    private fun found(phrases: List<Phrase>) = PhraseRepository.Result.Found(phrases)

    private fun shown(rowId: Int, query: String, phrases: List<Phrase>) =
        RowHint(rowId, query, PhraseHint.Found(phrases))

    private fun button(rowId: Int, query: String) = RowHint(rowId, query, PhraseHint.Ask)

    /** Gõ, bấm nút rồi nhận kết quả. */
    private fun TestScope.askFor(f: Fake, text: String, result: PhraseRepository.Result, rowId: Int = 1) {
        type(f, text, rowId)
        tap(f)
        reply(f, result)
    }

    // ---------- Đã đồng ý: ngừng gõ 1 giây thì tự hỏi (AC-9b) ----------

    private fun TestScope.consentedFake() = fake().also { it.consented = true }

    // AC-9b
    @Test fun consentedTypingAsksAtExactlyOneSecond() = runTest {
        val f = consentedFake()
        type(f, "dog")
        pass(999)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
        pass(1)
        assertEquals(listOf("dog"), f.asked)
        assertEquals(RowHint(1, "dog", PhraseHint.Loading), f.hinter.hint.value)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // AC-9b
    @Test fun eachNewWordRestartsTheWait() = runTest {
        val f = consentedFake()
        type(f, "do")
        pass(999)
        type(f, "dog")
        pass(999)
        assertEquals(emptyList<String>(), f.asked)
        pass(1)
        assertEquals(listOf("dog"), f.asked)
    }

    // AC-9b, AC-12: chỉ thêm khoảng trắng hay đổi hoa/thường thì không tính lại từ đầu, không hỏi thêm
    @Test fun sameNormalizedTextDoesNotRestartTheWait() = runTest {
        val f = consentedFake()
        type(f, "dog")
        pass(600)
        type(f, "Dog ")
        pass(400)
        assertEquals(1, f.asked.size)
        reply(f, found(dogs))
        type(f, "DOG")
        pass(5_000)
        assertEquals(1, f.asked.size)
    }

    // AC-9b
    @Test fun emptyingOrRemovingTheRowDuringTheWaitAsksNothing() = runTest {
        val f = consentedFake()
        type(f, "dog")
        pass(999)
        type(f, "")
        pass(5_000)
        type(f, "cat", rowId = 2)
        pass(999)
        f.hinter.clear(2)
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-9b, AC-10
    @Test fun consentedTypingNeverAsksForTextNotWorthLookingUp() = runTest {
        val f = consentedFake()
        for (text in listOf("", "d", "2026", "?!", "a".repeat(81))) {
            type(f, text)
            pass(5_000)
            assertNull("hint for '$text'", f.hinter.hint.value)
        }
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-14
    @Test fun consentedCachedWordIsShownAtOnceWithoutAsking() = runTest {
        val f = consentedFake()
        f.cache["dog"] = dogs
        type(f, "dog")
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-12
    @Test fun typingAnotherWordCancelsTheAutomaticRequest() = runTest {
        val f = consentedFake()
        type(f, "dog")
        pass(1_000)
        type(f, "cat")
        assertEquals(1, f.cancelled)
        assertNull(f.hinter.hint.value)
        pass(1_000)
        reply(f, found(dogs), call = 0)
        reply(f, found(listOf(catNap)), call = 1)
        assertEquals(shown(1, "cat", listOf(catNap)), f.hinter.hint.value)
    }

    // AC-22: "Thử lại" sau lượt tự hỏi thì hỏi ngay, không chờ thêm
    @Test fun retryAfterAnAutomaticFailureDoesNotWait() = runTest {
        val f = consentedFake()
        type(f, "dog")
        pass(1_000)
        reply(f, PhraseRepository.Result.Offline)
        tap(f)
        assertEquals(listOf("dog", "dog"), f.asked)
    }

    // AC-6, AC-9b: vừa đồng ý ở từ này thì từ sau tự hỏi
    @Test fun wordsAfterAgreeingAreAskedAutomatically() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.NoConsent)
        f.consented = true
        tap(f)
        reply(f, found(dogs))
        type(f, "cat")
        pass(1_000)
        assertEquals(listOf("dog", "dog", "cat"), f.asked)
    }

    // ---------- Chưa đồng ý: gõ không gửi gì, chỉ hiện nút ----------

    // AC-9, AC-10
    @Test fun typingShowsTheButtonAndNeverAsksByItself() = runTest {
        val f = fake()
        type(f, "dog")
        assertEquals(button(1, "dog"), f.hinter.hint.value)
        pass(60_000)
        assertEquals(emptyList<String>(), f.asked)
        assertEquals(button(1, "dog"), f.hinter.hint.value)
    }

    // AC-10
    @Test fun noButtonForTextNotWorthLookingUp() = runTest {
        val f = fake()
        for (text in listOf("", "   ", "d", " d ", "2026", "?!", "a".repeat(81))) {
            type(f, text)
            assertNull("hint for '$text'", f.hinter.hint.value)
        }
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-10
    @Test fun twoCharactersShowTheButton() = runTest {
        val f = fake()
        type(f, "go")
        assertEquals(button(1, "go"), f.hinter.hint.value)
    }

    // AC-10
    @Test fun exactlyEightyCharactersShowTheButton() = runTest {
        val f = fake()
        val word = "a".repeat(80)
        type(f, word)
        assertEquals(button(1, word), f.hinter.hint.value)
    }

    // AC-10, AC-12
    @Test fun eightyOneCharactersHidesShownPhrases() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        type(f, "a".repeat(81))
        assertNull(f.hinter.hint.value)
    }

    // AC-10
    @Test fun erasingToOneCharacterHidesTheButton() = runTest {
        val f = fake()
        type(f, "do")
        type(f, "d")
        assertNull(f.hinter.hint.value)
        tap(f)
        assertEquals(emptyList<String>(), f.asked)
    }

    // ---------- Bấm nút ----------

    // AC-11
    @Test fun tappingShowsLoadingAtOnceThenThePhrases() = runTest {
        val f = fake()
        type(f, "dog")
        f.hinter.ask()
        assertEquals(RowHint(1, "dog", PhraseHint.Loading), f.hinter.hint.value)
        runCurrent()
        assertEquals(listOf("dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // AC-11
    @Test fun tappingManyTimesAsksOnlyOnce() = runTest {
        val f = fake()
        type(f, "dog")
        f.hinter.ask()
        f.hinter.ask()
        runCurrent()
        tap(f)
        assertEquals(listOf("dog"), f.asked)
        assertEquals(0, f.cancelled)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // AC-9, AC-11
    @Test fun tappingWithNothingTypedDoesNothing() = runTest {
        val f = fake()
        tap(f)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-15: choices đọc nội dung form lúc có kết quả, không phải lúc bắt đầu hỏi
    @Test fun choicesAreReadWhenTheResultArrives() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        f.taken[1] = setOf("hot dog")
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", listOf(walkTheDog)), f.hinter.hint.value)
    }

    // AC-11
    @Test fun showsNoneWhenGeminiReturnsNothing() = runTest {
        val f = fake()
        askFor(f, "dog", found(emptyList()))
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
    }

    // AC-11, AC-15
    @Test fun showsNoneWhenEveryPhraseIsFilteredOut() = runTest {
        val f = fake()
        f.taken[1] = setOf("hot dog", "walk the dog")
        askFor(f, "dog", found(dogs))
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
    }

    // ---------- Gợi ý đã lưu ----------

    // AC-14
    @Test fun cachedWordIsShownWithoutTapping() = runTest {
        val f = fake()
        f.cache["dog"] = dogs
        type(f, "dog")
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-14
    @Test fun goingBackToAFetchedWordShowsItAtOnce() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        askFor(f, "cat", found(listOf(catNap)))
        type(f, "dog")
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
        assertEquals(listOf("dog", "cat"), f.asked)
    }

    // AC-15
    @Test fun cachedPhrasesAreFilteredByTheCurrentForm() = runTest {
        val f = fake()
        f.cache["dog"] = dogs
        f.taken[1] = setOf("hot dog")
        type(f, "dog")
        assertEquals(shown(1, "dog", listOf(walkTheDog)), f.hinter.hint.value)
    }

    // AC-15
    @Test fun cachedPhrasesAllFilteredOutShowNoneInsteadOfTheButton() = runTest {
        val f = fake()
        f.cache["dog"] = dogs
        f.taken[1] = setOf("hot dog", "walk the dog")
        type(f, "dog")
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-15
    @Test fun cachedEmptyResultShowsNoneInsteadOfTheButton() = runTest {
        val f = fake()
        f.cache["zzz"] = emptyList()
        type(f, "zzz")
        assertEquals(RowHint(1, "zzz", PhraseHint.None), f.hinter.hint.value)
        assertEquals(emptyList<String>(), f.asked)
    }

    // ---------- Đổi từ ----------

    // AC-12
    @Test fun typingAnotherWordReplacesOldPhrasesWithTheButtonAtOnce() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        type(f, "cat")
        assertEquals(button(1, "cat"), f.hinter.hint.value)
    }

    // AC-12
    @Test fun typingAnotherWordCancelsTheRunningRequestAndDropsItsResult() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        type(f, "cat")
        assertEquals(1, f.cancelled)
        assertEquals(button(1, "cat"), f.hinter.hint.value)
        reply(f, found(dogs), call = 0)
        assertEquals(button(1, "cat"), f.hinter.hint.value)
        assertEquals(listOf("dog"), f.asked)
    }

    // AC-12
    @Test fun lateOldResultDoesNotOverwriteTheNewOne() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        askFor(f, "cat", found(listOf(catNap)))
        reply(f, found(dogs), call = 0)
        assertEquals(shown(1, "cat", listOf(catNap)), f.hinter.hint.value)
    }

    // AC-12
    @Test fun emptyingTheFieldCancelsTheRunningRequest() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        type(f, "")
        assertNull(f.hinter.hint.value)
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // AC-12
    @Test fun typingAnotherWordOnAnotherRowMovesTheButtonAndCancels() = runTest {
        val f = fake()
        type(f, "dog", rowId = 1)
        tap(f)
        type(f, "cat", rowId = 2)
        assertEquals(1, f.cancelled)
        assertEquals(button(2, "cat"), f.hinter.hint.value)
        reply(f, found(dogs), call = 0)
        assertEquals(button(2, "cat"), f.hinter.hint.value)
    }

    // ---------- Chỉ đổi hoa/thường, dấu câu, khoảng trắng ----------

    // AC-12
    @Test fun sameNormalizedTextKeepsTheButton() = runTest {
        val f = fake()
        type(f, "dog")
        for (text in listOf("Dog", "DOG!", "  dog  ", "dog.")) {
            type(f, text)
            assertEquals("after '$text'", PhraseHint.Ask, f.hinter.hint.value?.hint)
            assertEquals("after '$text'", 1, f.hinter.hint.value?.rowId)
        }
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-12
    @Test fun sameNormalizedTextKeepsShownPhrases() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        for (text in listOf("Dog", "DOG!", "  dog  ", "dog.")) {
            type(f, text)
            assertEquals("after '$text'", PhraseHint.Found(dogs), f.hinter.hint.value?.hint)
        }
        assertEquals(1, f.asked.size)
    }

    // AC-12
    @Test fun sameNormalizedTextWhileAskingKeepsTheRequest() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        type(f, "Dog ")
        assertEquals(PhraseHint.Loading, f.hinter.hint.value?.hint)
        assertEquals(1, f.asked.size)
        assertEquals(0, f.cancelled)
        reply(f, found(dogs))
        assertEquals(PhraseHint.Found(dogs), f.hinter.hint.value?.hint)
    }

    // AC-12
    @Test fun sameNormalizedTextKeepsTheError() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.Offline)
        type(f, "Dog.")
        assertEquals(PhraseHint.Offline, f.hinter.hint.value?.hint)
        assertEquals(1, f.asked.size)
    }

    // ---------- Đồng ý ----------

    // AC-5, AC-6
    @Test fun missingConsentShowsNoConsent() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.NoConsent)
        assertEquals(RowHint(1, "dog", PhraseHint.NoConsent), f.hinter.hint.value)
    }

    // AC-6: "Đồng ý" thì việc vừa bấm chạy tiếp
    @Test fun askingAfterConsentRunsTheSameWord() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.NoConsent, rowId = 3)
        f.hinter.ask()
        assertEquals(RowHint(3, "dog", PhraseHint.Loading), f.hinter.hint.value)
        runCurrent()
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(3, "dog", dogs), f.hinter.hint.value)
    }

    // AC-6: "Để sau" thì nút hỏi hiện lại, lần bấm sau hỏi lại
    @Test fun decliningBringsBackTheButtonAndTheNextTapAsksAgain() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.NoConsent, rowId = 3)
        f.hinter.decline()
        runCurrent()
        assertEquals(button(3, "dog"), f.hinter.hint.value)
        assertEquals(1, f.asked.size)
        askAgainAndExpectNoConsent(f)
    }

    private fun TestScope.askAgainAndExpectNoConsent(f: Fake) {
        tap(f)
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, PhraseRepository.Result.NoConsent)
        assertEquals(PhraseHint.NoConsent, f.hinter.hint.value?.hint)
    }

    // AC-6
    @Test fun decliningWithNothingShownDoesNothing() = runTest {
        val f = fake()
        f.hinter.decline()
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-6
    @Test fun decliningDoesNotChangeShownPhrasesOrErrors() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        f.hinter.decline()
        runCurrent()
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)

        askFor(f, "cat", PhraseRepository.Result.Offline)
        f.hinter.decline()
        runCurrent()
        assertEquals(RowHint(1, "cat", PhraseHint.Offline), f.hinter.hint.value)
    }

    // AC-6
    @Test fun decliningWhileAskingDoesNotCancel() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        f.hinter.decline()
        runCurrent()
        assertEquals(0, f.cancelled)
        assertEquals(PhraseHint.Loading, f.hinter.hint.value?.hint)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // ---------- Kết quả lỗi ----------

    private fun errorBecomes(result: PhraseRepository.Result, expected: PhraseHint) = runTest {
        val f = fake()
        askFor(f, "dog", result)
        assertEquals(RowHint(1, "dog", expected), f.hinter.hint.value)
    }

    // AC-18
    @Test fun dailyLimitResultShowsDailyLimit() { errorBecomes(PhraseRepository.Result.DailyLimit, PhraseHint.DailyLimit) }

    // AC-21
    @Test fun notVerifiedResultShowsNotVerified() { errorBecomes(PhraseRepository.Result.NotVerified, PhraseHint.NotVerified) }

    // AC-22
    @Test fun noQuotaResultShowsNoQuota() { errorBecomes(PhraseRepository.Result.NoQuota, PhraseHint.NoQuota) }

    // AC-22
    @Test fun offlineResultShowsOffline() { errorBecomes(PhraseRepository.Result.Offline, PhraseHint.Offline) }

    // AC-22
    @Test fun failedResultShowsFailed() { errorBecomes(PhraseRepository.Result.Failed, PhraseHint.Failed) }

    // AC-21, AC-22: "Thử lại" tính như bấm lại nút
    @Test fun retryAsksTheSameWordAtOnce() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.Offline, rowId = 3)
        f.hinter.ask()
        assertEquals(RowHint(3, "dog", PhraseHint.Loading), f.hinter.hint.value)
        runCurrent()
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(3, "dog", dogs), f.hinter.hint.value)
    }

    // AC-22
    @Test fun retryCanFailAndBeRetriedAgain() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.Offline)
        tap(f)
        reply(f, PhraseRepository.Result.NoQuota)
        assertEquals(RowHint(1, "dog", PhraseHint.NoQuota), f.hinter.hint.value)
        tap(f)
        assertEquals(listOf("dog", "dog", "dog"), f.asked)
    }

    // AC-12: đã gõ sang từ khác thì bấm chỉ hỏi từ mới
    @Test fun tappingAfterTypingAnotherWordAsksTheNewOne() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.Offline)
        type(f, "cat")
        tap(f)
        assertEquals(listOf("dog", "cat"), f.asked)
    }

    // ---------- clear ----------

    // AC-12
    @Test fun clearHidesTheButton() = runTest {
        val f = fake()
        type(f, "dog")
        f.hinter.clear()
        tap(f)
        assertNull(f.hinter.hint.value)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-12
    @Test fun clearCancelsTheRunningRequestAndDropsItsResult() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        f.hinter.clear()
        runCurrent()
        assertNull(f.hinter.hint.value)
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // AC-12
    @Test fun clearHidesShownPhrases() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs))
        f.hinter.clear()
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-12: gõ lại đúng từ cũ sau clear thì như mới
    @Test fun sameWordAfterClearShowsTheButtonAgain() = runTest {
        val f = fake()
        askFor(f, "dog", PhraseRepository.Result.Offline)
        f.hinter.clear()
        type(f, "dog")
        assertEquals(button(1, "dog"), f.hinter.hint.value)
        assertEquals(1, f.asked.size)
    }

    // AC-12
    @Test fun sameWordAfterClearingARunningRequestCanBeAskedAgain() = runTest {
        val f = fake()
        type(f, "dog")
        tap(f)
        f.hinter.clear()
        type(f, "dog")
        assertEquals(button(1, "dog"), f.hinter.hint.value)
        tap(f)
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // ---------- Xoá dòng ----------

    // AC-12
    @Test fun removingTheRowWithPhrasesHidesThem() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs), rowId = 2)
        f.hinter.clear(2)
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-12
    @Test fun removingAnotherRowKeepsThePhrases() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs), rowId = 2)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
    }

    // AC-12
    @Test fun removingTheRowWithTheButtonHidesIt() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        f.hinter.clear(2)
        tap(f)
        assertNull(f.hinter.hint.value)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-12
    @Test fun removingTheRowBeingAskedCancelsIt() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        tap(f)
        f.hinter.clear(2)
        runCurrent()
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // AC-12
    @Test fun removingAnotherRowDoesNotStopTheRunningRequest() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        tap(f)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(0, f.cancelled)
        reply(f, found(dogs))
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
    }

    // AC-12, AC-14
    @Test fun sameWordOnASecondRowMovesThePhrasesThere() = runTest {
        val f = fake()
        askFor(f, "dog", found(dogs), rowId = 1)
        type(f, "dog", rowId = 2)
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
        f.hinter.clear(2)
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-12: mỗi lúc chỉ một dòng có nút
    @Test fun sameWordOnASecondRowMovesTheButtonThere() = runTest {
        val f = fake()
        type(f, "dog", rowId = 1)
        type(f, "dog", rowId = 2)
        assertEquals(button(2, "dog"), f.hinter.hint.value)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(button(2, "dog"), f.hinter.hint.value)
    }
}

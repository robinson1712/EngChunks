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

    private fun TestScope.reply(f: Fake, result: PhraseRepository.Result, call: Int = f.replies.lastIndex) {
        f.replies[call].complete(result)
        runCurrent()
    }

    private fun found(phrases: List<Phrase>) = PhraseRepository.Result.Found(phrases)

    private fun shown(rowId: Int, query: String, phrases: List<Phrase>) =
        RowHint(rowId, query, PhraseHint.Found(phrases))

    /** Gõ, chờ đủ 1 giây rồi nhận kết quả. */
    private fun TestScope.ask(f: Fake, text: String, result: PhraseRepository.Result, rowId: Int = 1) {
        type(f, text, rowId)
        pass(1_000)
        reply(f, result)
    }

    // ---------- AC-1 ----------

    // AC-1
    @Test fun doesNotAskBeforeOneSecondOfSilence() = runTest {
        val f = fake()
        type(f, "dog")
        pass(999)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-1
    @Test fun asksAtExactlyOneSecondAndShowsLoadingThenPhrases() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        assertEquals(listOf("dog"), f.asked)
        assertEquals(RowHint(1, "dog", PhraseHint.Loading), f.hinter.hint.value)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // AC-1
    @Test fun eachNewWordRestartsTheOneSecondWait() = runTest {
        val f = fake()
        type(f, "do")
        pass(999)
        type(f, "dog")
        pass(999)
        assertEquals(emptyList<String>(), f.asked)
        pass(1)
        assertEquals(listOf("dog"), f.asked)
    }

    // AC-1: choices đọc nội dung form lúc có kết quả, không phải lúc bắt đầu hỏi
    @Test fun choicesAreReadWhenTheResultArrives() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        f.taken[1] = setOf("hot dog")
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", listOf(walkTheDog)), f.hinter.hint.value)
    }

    // AC-8
    @Test fun showsNoneWhenGeminiReturnsNothing() = runTest {
        val f = fake()
        ask(f, "dog", found(emptyList()))
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
    }

    // AC-8
    @Test fun showsNoneWhenEveryPhraseIsFilteredOut() = runTest {
        val f = fake()
        f.taken[1] = setOf("hot dog", "walk the dog")
        ask(f, "dog", found(dogs))
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
    }

    // ---------- AC-2 ----------

    // AC-2
    @Test fun neverAsksForTextNotWorthLookingUp() = runTest {
        val f = fake()
        for (text in listOf("", "   ", "d", " d ", "2026", "?!", "a".repeat(81))) {
            type(f, text)
            pass(5_000)
            assertNull("hint for '$text'", f.hinter.hint.value)
        }
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-2
    @Test fun asksForTwoCharacters() = runTest {
        val f = fake()
        type(f, "go")
        pass(1_000)
        assertEquals(listOf("go"), f.asked)
    }

    // AC-2
    @Test fun asksForExactlyEightyCharacters() = runTest {
        val f = fake()
        val word = "a".repeat(80)
        type(f, word)
        pass(1_000)
        assertEquals(listOf(word), f.asked)
    }

    // AC-2
    @Test fun eightyOneCharactersHidesShownPhrases() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs))
        type(f, "a".repeat(81))
        assertNull(f.hinter.hint.value)
        pass(5_000)
        assertEquals(1, f.asked.size)
    }

    // AC-2
    @Test fun erasingToOneCharacterCancelsThePendingWait() = runTest {
        val f = fake()
        type(f, "do")
        pass(999)
        type(f, "d")
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-2
    @Test fun emptyingTheFieldCancelsTheRunningRequest() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        type(f, "")
        assertNull(f.hinter.hint.value)
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // ---------- AC-3 ----------

    // AC-3
    @Test fun typingAnotherWordHidesOldPhrasesAtOnce() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs))
        type(f, "cat")
        assertNull(f.hinter.hint.value)
    }

    // AC-3
    @Test fun typingAnotherWordCancelsTheRunningRequestAndDropsItsResult() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        type(f, "cat")
        assertNull(f.hinter.hint.value)
        assertEquals(1, f.cancelled)
        reply(f, found(dogs), call = 0)
        assertNull(f.hinter.hint.value)
        pass(1_000)
        assertEquals(listOf("dog", "cat"), f.asked)
        reply(f, found(listOf(catNap)))
        assertEquals(shown(1, "cat", listOf(catNap)), f.hinter.hint.value)
    }

    // AC-3
    @Test fun lateOldResultDoesNotOverwriteTheNewOne() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        ask(f, "cat", found(listOf(catNap)))
        reply(f, found(dogs), call = 0)
        assertEquals(shown(1, "cat", listOf(catNap)), f.hinter.hint.value)
    }

    // AC-3
    @Test fun typingAnotherWordCancelsThePendingWait() = runTest {
        val f = fake()
        type(f, "dog")
        pass(500)
        type(f, "cat")
        pass(5_000)
        assertEquals(listOf("cat"), f.asked)
    }

    // ---------- AC-4 ----------

    // AC-4
    @Test fun sameNormalizedTextKeepsShownPhrasesAndDoesNotAskAgain() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs))
        for (text in listOf("Dog", "DOG!", "  dog  ", "dog.")) {
            type(f, text)
            assertEquals("after '$text'", PhraseHint.Found(dogs), f.hinter.hint.value?.hint)
            pass(5_000)
            assertEquals("after '$text'", PhraseHint.Found(dogs), f.hinter.hint.value?.hint)
        }
        assertEquals(1, f.asked.size)
    }

    // AC-4
    @Test fun sameNormalizedTextWhileAskingKeepsTheRequest() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        type(f, "Dog ")
        pass(5_000)
        assertEquals(1, f.asked.size)
        assertEquals(0, f.cancelled)
        reply(f, found(dogs))
        assertEquals(PhraseHint.Found(dogs), f.hinter.hint.value?.hint)
    }

    // AC-4
    @Test fun sameNormalizedTextKeepsTheErrorAndDoesNotAskAgain() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline)
        type(f, "Dog.")
        pass(5_000)
        assertEquals(PhraseHint.Offline, f.hinter.hint.value?.hint)
        assertEquals(1, f.asked.size)
    }

    // AC-4
    @Test fun cachedWordIsShownWithoutWaiting() = runTest {
        val f = fake()
        f.cache["dog"] = dogs
        type(f, "dog")
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
    }

    // AC-4
    @Test fun goingBackToAFetchedWordShowsItAtOnce() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs))
        ask(f, "cat", found(listOf(catNap)))
        type(f, "dog")
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
        pass(5_000)
        assertEquals(listOf("dog", "cat"), f.asked)
    }

    // AC-4, AC-8: từ đã lấy được vẫn đi qua choices theo form hiện tại
    @Test fun cachedPhrasesAreFilteredByTheCurrentForm() = runTest {
        val f = fake()
        f.cache["dog"] = dogs
        f.taken[1] = setOf("hot dog", "walk the dog")
        type(f, "dog")
        assertEquals(RowHint(1, "dog", PhraseHint.None), f.hinter.hint.value)
    }

    // ---------- AC-11 (clear) ----------

    // AC-11
    @Test fun clearCancelsThePendingWait() = runTest {
        val f = fake()
        type(f, "dog")
        pass(999)
        f.hinter.clear()
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-11
    @Test fun clearCancelsTheRunningRequestAndDropsItsResult() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        f.hinter.clear()
        runCurrent()
        assertNull(f.hinter.hint.value)
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // AC-11
    @Test fun clearHidesShownPhrases() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs))
        f.hinter.clear()
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-11: gõ lại đúng từ cũ sau clear thì hỏi như mới
    @Test fun sameWordAfterClearIsAskedAsNew() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline)
        f.hinter.clear()
        type(f, "dog")
        assertNull(f.hinter.hint.value)
        pass(999)
        assertEquals(1, f.asked.size)
        pass(1)
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // AC-11
    @Test fun sameWordAfterClearingARunningRequestIsAskedAgain() = runTest {
        val f = fake()
        type(f, "dog")
        pass(1_000)
        f.hinter.clear()
        type(f, "dog")
        pass(1_000)
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(1, "dog", dogs), f.hinter.hint.value)
    }

    // ---------- AC-14 ----------

    private fun errorBecomes(result: PhraseRepository.Result, expected: PhraseHint) = runTest {
        val f = fake()
        ask(f, "dog", result)
        assertEquals(RowHint(1, "dog", expected), f.hinter.hint.value)
    }

    // AC-14
    @Test fun noKeyResultShowsNoKey() { errorBecomes(PhraseRepository.Result.NoKey, PhraseHint.NoKey) }

    // AC-14
    @Test fun badKeysResultShowsBadKeys() { errorBecomes(PhraseRepository.Result.BadKeys, PhraseHint.BadKeys) }

    // AC-14
    @Test fun noQuotaResultShowsNoQuota() { errorBecomes(PhraseRepository.Result.NoQuota, PhraseHint.NoQuota) }

    // AC-14
    @Test fun offlineResultShowsOffline() { errorBecomes(PhraseRepository.Result.Offline, PhraseHint.Offline) }

    // AC-14
    @Test fun failedResultShowsFailed() { errorBecomes(PhraseRepository.Result.Failed, PhraseHint.Failed) }

    // AC-14
    @Test fun retryAsksTheSameWordAtOnce() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline, rowId = 3)
        f.hinter.retry()
        runCurrent()
        assertEquals(listOf("dog", "dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(3, "dog", dogs), f.hinter.hint.value)
    }

    // AC-14
    @Test fun retryCanFailAndBeRetriedAgain() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline)
        f.hinter.retry()
        runCurrent()
        reply(f, PhraseRepository.Result.NoQuota)
        assertEquals(RowHint(1, "dog", PhraseHint.NoQuota), f.hinter.hint.value)
        f.hinter.retry()
        runCurrent()
        assertEquals(listOf("dog", "dog", "dog"), f.asked)
    }

    // AC-14
    @Test fun retryWithNothingTypedDoesNothing() = runTest {
        val f = fake()
        f.hinter.retry()
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-14: đang trong 1 giây chờ thì chưa có gợi ý nào, retry không làm gì
    @Test fun retryDuringTheWaitDoesNotAskEarlyOrTwice() = runTest {
        val f = fake()
        type(f, "dog")
        pass(500)
        f.hinter.retry()
        runCurrent()
        assertEquals(emptyList<String>(), f.asked)
        pass(500)
        assertEquals(listOf("dog"), f.asked)
    }

    // AC-14, AC-11
    @Test fun retryAfterClearDoesNothing() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline)
        f.hinter.clear()
        f.hinter.retry()
        pass(5_000)
        assertEquals(1, f.asked.size)
        assertNull(f.hinter.hint.value)
    }

    // AC-14, AC-3: đã gõ sang từ khác thì retry không hỏi lại từ cũ
    @Test fun retryAfterTypingAnotherWordDoesNotAskTheOldOne() = runTest {
        val f = fake()
        ask(f, "dog", PhraseRepository.Result.Offline)
        type(f, "cat")
        f.hinter.retry()
        pass(1_000)
        assertEquals(listOf("dog", "cat"), f.asked)
    }

    // ---------- AC-16 ----------

    // AC-16
    @Test fun removingTheRowWithPhrasesHidesThem() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs), rowId = 2)
        f.hinter.clear(2)
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-16
    @Test fun removingAnotherRowKeepsThePhrases() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs), rowId = 2)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
    }

    // AC-16
    @Test fun removingTheRowStillWaitingCancelsIt() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        pass(999)
        f.hinter.clear(2)
        pass(5_000)
        assertEquals(emptyList<String>(), f.asked)
        assertNull(f.hinter.hint.value)
    }

    // AC-16
    @Test fun removingTheRowBeingAskedCancelsIt() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        pass(1_000)
        f.hinter.clear(2)
        runCurrent()
        assertEquals(1, f.cancelled)
        reply(f, found(dogs))
        assertNull(f.hinter.hint.value)
    }

    // AC-16
    @Test fun removingAnotherRowDoesNotStopThePendingWait() = runTest {
        val f = fake()
        type(f, "dog", rowId = 2)
        pass(500)
        f.hinter.clear(1)
        pass(500)
        assertEquals(listOf("dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
    }

    // AC-16
    @Test fun sameWordOnASecondRowMovesThePhrasesThere() = runTest {
        val f = fake()
        ask(f, "dog", found(dogs), rowId = 1)
        type(f, "dog", rowId = 2)
        pass(1_000)
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
        f.hinter.clear(1)
        runCurrent()
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
        f.hinter.clear(2)
        runCurrent()
        assertNull(f.hinter.hint.value)
    }

    // AC-16: hai dòng cùng từ khi lượt đầu còn đang chờ
    @Test fun sameWordOnASecondRowWhileWaitingBelongsToTheSecondRow() = runTest {
        val f = fake()
        type(f, "dog", rowId = 1)
        pass(500)
        type(f, "dog", rowId = 2)
        f.hinter.clear(1)
        pass(1_000)
        assertEquals(listOf("dog"), f.asked)
        reply(f, found(dogs))
        assertEquals(shown(2, "dog", dogs), f.hinter.hint.value)
    }
}

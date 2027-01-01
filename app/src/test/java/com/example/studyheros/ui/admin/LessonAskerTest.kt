package com.example.studyheros.ui.admin

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.LessonIdea
import com.example.studyheros.domain.LessonQuery
import com.example.studyheros.domain.Phrase
import com.example.studyheros.ui.vocab.PhraseHint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonAskerTest {
    private val query = LessonQuery("Work", "", emptyList(), emptyList())
    private val tea = Phrase("green tea", "trà xanh")
    private val milk = Phrase("fresh milk", "sữa tươi")

    /** Gemini và form giả: mỗi lượt hỏi treo tới khi test trả lời. */
    private class Fake {
        val asked = mutableListOf<LessonQuery>()
        val answers = mutableListOf<CompletableDeferred<PhraseRepository.Result>>()
        val filled = mutableListOf<LessonIdea>()
        var count = 0

        suspend fun suggest(q: LessonQuery): PhraseRepository.Result {
            asked += q
            return CompletableDeferred<PhraseRepository.Result>().also { answers += it }.await()
        }

        fun fill(idea: LessonIdea): Int {
            filled += idea
            return count
        }
    }

    private fun TestScope.asker(fake: Fake) = LessonAsker(backgroundScope, fake::suggest, fake::fill)

    private fun TestScope.ask(asker: LessonAsker, q: LessonQuery = query) {
        asker.ask(q)
        runCurrent()
    }

    private fun TestScope.answer(fake: Fake, call: Int, result: PhraseRepository.Result) {
        fake.answers[call].complete(result)
        runCurrent()
    }

    private fun found(vararg p: Phrase, title: String = "") = PhraseRepository.Result.Found(p.toList(), title)

    // AC-2
    @Test fun asksNothingUntilTheAdminTaps() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        runCurrent()
        assertEquals(emptyList<LessonQuery>(), fake.asked)
        assertNull(asker.state.value)
    }

    // AC-8
    @Test fun showsLoadingAsSoonAsAskIsCalled() = runTest {
        val asker = asker(Fake())
        asker.ask(query)
        assertEquals(LessonHint.Loading, asker.state.value)
    }

    // AC-2
    @Test fun sendsTheQuestionAsGiven() = runTest {
        val fake = Fake()
        ask(asker(fake))
        assertEquals(listOf(query), fake.asked)
    }

    // AC-2
    @Test fun tappingTwiceSpendsOneTurn() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(query)
        asker.ask(query)
        runCurrent()
        ask(asker, query.copy(title = "Other."))
        assertEquals(listOf(query), fake.asked)
        assertEquals(LessonHint.Loading, asker.state.value)
    }

    // AC-10
    @Test fun reportsHowManyPhrasesWereFilled() = runTest {
        val fake = Fake().apply { count = 2 }
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, found(tea, milk))
        assertEquals(LessonHint.Filled(2), asker.state.value)
    }

    // AC-7
    @Test fun reportsZeroWhenNothingNewCouldBeFilled() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, found(tea))
        assertEquals(LessonHint.Filled(0), asker.state.value)
    }

    // AC-3, AC-6
    @Test fun handsTheTitleAndPhrasesToTheForm() = runTest {
        val fake = Fake()
        ask(asker(fake))
        answer(fake, 0, found(tea, milk, title = "I love drinks."))
        assertEquals(listOf(LessonIdea("I love drinks.", listOf(tea, milk))), fake.filled)
    }

    private fun assertStops(result: PhraseRepository.Result, reason: PhraseHint) = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, result)
        assertEquals(LessonHint.Stopped(reason), asker.state.value)
        assertEquals(emptyList<LessonIdea>(), fake.filled)
    }

    // AC-16
    @Test fun reportsMissingConsent() {
        assertStops(PhraseRepository.Result.NoConsent, PhraseHint.NoConsent)
    }

    // AC-2
    @Test fun reportsTheDailyLimit() {
        assertStops(PhraseRepository.Result.DailyLimit, PhraseHint.DailyLimit)
    }

    // AC-2
    @Test fun reportsAnUnverifiedDevice() {
        assertStops(PhraseRepository.Result.NotVerified, PhraseHint.NotVerified)
    }

    // AC-2
    @Test fun reportsAnExhaustedQuota() {
        assertStops(PhraseRepository.Result.NoQuota, PhraseHint.NoQuota)
    }

    // AC-2
    @Test fun reportsNoNetwork() {
        assertStops(PhraseRepository.Result.Offline, PhraseHint.Offline)
    }

    // AC-7
    @Test fun reportsAnUnreadableAnswer() {
        assertStops(PhraseRepository.Result.Failed, PhraseHint.Failed)
    }

    // AC-9
    @Test fun clearWhileAskingPutsTheMessageAway() = runTest {
        val asker = asker(Fake())
        ask(asker)
        asker.clear()
        assertNull(asker.state.value)
    }

    // AC-9
    @Test fun anAnswerArrivingAfterClearIsNotFilled() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        asker.clear()
        runCurrent()
        answer(fake, 0, found(tea))
        assertEquals(emptyList<LessonIdea>(), fake.filled)
        assertNull(asker.state.value)
    }

    // AC-9
    @Test fun clearPutsAFinishedMessageAway() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, found(tea))
        asker.clear()
        assertNull(asker.state.value)
    }

    // AC-9
    @Test fun canAskAgainAfterClear() = runTest {
        val fake = Fake().apply { count = 1 }
        val asker = asker(fake)
        ask(asker)
        asker.clear()
        ask(asker)
        assertEquals(2, fake.asked.size)
        assertEquals(LessonHint.Loading, asker.state.value)
        answer(fake, 1, found(milk))
        assertEquals(listOf(LessonIdea("", listOf(milk))), fake.filled)
        assertEquals(LessonHint.Filled(1), asker.state.value)
    }

    // AC-9
    @Test fun theCancelledAnswerDoesNotReplaceTheNewTurn() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        asker.clear()
        ask(asker)
        answer(fake, 0, found(tea))
        assertEquals(emptyList<LessonIdea>(), fake.filled)
        assertEquals(LessonHint.Loading, asker.state.value)
    }

    // AC-7: nút "Thử lại"
    @Test fun canAskAgainAfterAnError() = runTest {
        val fake = Fake().apply { count = 1 }
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, PhraseRepository.Result.Failed)
        ask(asker)
        assertEquals(LessonHint.Loading, asker.state.value)
        answer(fake, 1, found(tea))
        assertEquals(LessonHint.Filled(1), asker.state.value)
    }

    // AC-2
    @Test fun canAskAgainAfterASuccess() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        ask(asker)
        answer(fake, 0, found(tea))
        ask(asker)
        assertEquals(2, fake.asked.size)
        assertEquals(LessonHint.Loading, asker.state.value)
    }
}

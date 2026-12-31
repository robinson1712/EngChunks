package com.example.studyheros.ui.vocab

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleAskerTest {
    private val tea = Phrase("tea", "trà")
    private val milk = Phrase("milk", "sữa")
    private val teaDone = tea.copy(example = "I like tea.", exampleVi = "Tôi thích trà.")
    private val milkDone = milk.copy(example = "I like milk.", exampleVi = "Tôi thích sữa.")

    /** Gemini giả: mỗi lượt hỏi treo tới khi test trả lời. */
    private class Fake {
        val asked = mutableListOf<List<Phrase>>()
        val answers = mutableListOf<CompletableDeferred<PhraseRepository.Result>>()
        val filled = mutableListOf<Pair<Int, Phrase>>()

        suspend fun suggest(words: List<Phrase>): PhraseRepository.Result {
            asked += words
            return CompletableDeferred<PhraseRepository.Result>().also { answers += it }.await()
        }
    }

    private fun TestScope.asker(fake: Fake) =
        ExampleAsker(backgroundScope, fake::suggest) { rowId, found -> fake.filled += rowId to found }

    private fun TestScope.answer(fake: Fake, call: Int, result: PhraseRepository.Result) {
        fake.answers[call].complete(result)
        runCurrent()
    }

    private fun found(vararg p: Phrase) = PhraseRepository.Result.Found(p.toList())

    // AC-3
    @Test fun asksNothingUntilTheLearnerTaps() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        runCurrent()
        assertEquals(emptyList<List<Phrase>>(), fake.asked)
        assertEquals(emptyMap<Int, PhraseHint>(), asker.state.value)
    }

    // AC-3
    @Test fun fillsTheRowWithTheSentenceOfItsWord() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        assertEquals(listOf(listOf(tea)), fake.asked)
        assertEquals(PhraseHint.Loading, asker.state.value[1])

        answer(fake, 0, found(teaDone))
        assertEquals(listOf(1 to teaDone), fake.filled)
        assertNull(asker.state.value[1])
    }

    private fun assertReports(result: PhraseRepository.Result, hint: PhraseHint) = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        answer(fake, 0, result)
        assertEquals(hint, asker.state.value[1])
        assertEquals(emptyList<Pair<Int, Phrase>>(), fake.filled)
    }

    // AC-5 (việc 93)
    @Test fun reportsMissingConsent() {
        assertReports(PhraseRepository.Result.NoConsent, PhraseHint.NoConsent)
    }

    // AC-18 (việc 93)
    @Test fun reportsTheDailyLimit() {
        assertReports(PhraseRepository.Result.DailyLimit, PhraseHint.DailyLimit)
    }

    // AC-21 (việc 93)
    @Test fun reportsAnUnverifiedDevice() {
        assertReports(PhraseRepository.Result.NotVerified, PhraseHint.NotVerified)
    }

    // AC-7
    @Test fun reportsAnExhaustedQuota() {
        assertReports(PhraseRepository.Result.NoQuota, PhraseHint.NoQuota)
    }

    // AC-7
    @Test fun reportsNoNetwork() {
        assertReports(PhraseRepository.Result.Offline, PhraseHint.Offline)
    }

    // AC-7
    @Test fun reportsAnyOtherFailure() {
        assertReports(PhraseRepository.Result.Failed, PhraseHint.Failed)
    }

    // AC-7
    @Test fun anAnswerWithoutAUsableSentenceIsAFailure() {
        assertReports(found(), PhraseHint.Failed)
        assertReports(found(tea), PhraseHint.Failed)
    }

    // AC-7: nút "Thử lại"
    @Test fun askingAgainAfterAFailureCanSucceed() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        answer(fake, 0, PhraseRepository.Result.Offline)

        asker.ask(1, tea)
        runCurrent()
        assertEquals(PhraseHint.Loading, asker.state.value[1])
        answer(fake, 1, found(teaDone))
        assertEquals(listOf(1 to teaDone), fake.filled)
        assertNull(asker.state.value[1])
    }

    // AC-4
    @Test fun dropsTheAnswerForARowThatChangedWhileWaiting() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        asker.clear(1)
        runCurrent()
        assertNull(asker.state.value[1])

        answer(fake, 0, found(teaDone))
        assertEquals(emptyList<Pair<Int, Phrase>>(), fake.filled)
        assertNull(asker.state.value[1])
    }

    // AC-4
    @Test fun clearingARowPutsItsMessageAway() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        answer(fake, 0, PhraseRepository.Result.Failed)
        asker.clear(1)
        runCurrent()
        assertNull(asker.state.value[1])
    }

    // AC-4
    @Test fun aSecondQuestionForARowReplacesTheFirst() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        asker.ask(1, milk)
        runCurrent()

        answer(fake, 0, found(teaDone))
        assertEquals(emptyList<Pair<Int, Phrase>>(), fake.filled)
        assertEquals(PhraseHint.Loading, asker.state.value[1])

        answer(fake, 1, found(milkDone))
        assertEquals(listOf(1 to milkDone), fake.filled)
    }

    // AC-4
    @Test fun twoRowsEachReceiveTheirOwnSentence() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        asker.ask(2, milk)
        runCurrent()
        assertEquals(mapOf(1 to PhraseHint.Loading, 2 to PhraseHint.Loading), asker.state.value)

        answer(fake, 1, found(milkDone))
        assertEquals(listOf(2 to milkDone), fake.filled)
        assertEquals(mapOf<Int, PhraseHint>(1 to PhraseHint.Loading), asker.state.value)

        answer(fake, 0, found(teaDone))
        assertEquals(listOf(2 to milkDone, 1 to teaDone), fake.filled)
        assertEquals(emptyMap<Int, PhraseHint>(), asker.state.value)
    }

    // AC-4
    @Test fun clearingOneRowLeavesTheOtherWaiting() = runTest {
        val fake = Fake()
        val asker = asker(fake)
        asker.ask(1, tea)
        runCurrent()
        asker.ask(2, milk)
        runCurrent()
        asker.clear(1)
        runCurrent()
        assertEquals(mapOf<Int, PhraseHint>(2 to PhraseHint.Loading), asker.state.value)

        answer(fake, 1, found(milkDone))
        assertEquals(listOf(2 to milkDone), fake.filled)
    }

    // ---- writeExamples ----

    private fun entries(count: Int) = List(count) { VocabEntry(it + 1, "word$it", "nghĩa $it") }

    private fun done(p: Phrase) = p.copy(example = "I like ${p.text}.", exampleVi = "Câu dịch.")

    private fun allWritten(words: List<Phrase>) = PhraseRepository.Result.Found(words.map(::done))

    private class Run {
        val asked = mutableListOf<List<Phrase>>()
        val saved = mutableListOf<Map<Int, Phrase>>()
        val progress = mutableListOf<Int>()
        var result: PhraseHint? = null
    }

    private suspend fun write(missing: List<VocabEntry>, reply: (call: Int, words: List<Phrase>) -> PhraseRepository.Result): Run {
        val run = Run()
        run.result = writeExamples(
            missing,
            suggest = { words ->
                run.asked += words
                reply(run.asked.size - 1, words)
            },
            save = { run.saved += it },
            onProgress = { run.progress += it },
        )
        return run
    }

    // AC-11
    @Test fun asksInGroupsOfTenAndSavesEachGroup() = runTest {
        val run = write(entries(23)) { _, words -> allWritten(words) }
        assertNull(run.result)
        assertEquals(listOf(10, 10, 3), run.asked.map { it.size })
        assertEquals(listOf((1..10).toList(), (11..20).toList(), (21..23).toList()), run.saved.map { it.keys.toList().sorted() })
        assertEquals(listOf(10, 20, 23), run.progress)
        assertEquals("word0", run.asked[0][0].text)
        assertEquals("nghĩa 0", run.asked[0][0].meaning)
        assertEquals("I like word10.", run.saved[1].getValue(11).example)
        assertEquals("Câu dịch.", run.saved[1].getValue(11).exampleVi)
    }

    // AC-11: đúng một nhóm
    @Test fun tenWordsNeedOneQuestion() = runTest {
        val run = write(entries(10)) { _, words -> allWritten(words) }
        assertEquals(listOf(10), run.asked.map { it.size })
        assertEquals(listOf(10), run.progress)
    }

    // AC-11: quá một nhóm 1 từ
    @Test fun elevenWordsNeedTwoQuestions() = runTest {
        val run = write(entries(11)) { _, words -> allWritten(words) }
        assertEquals(listOf(10, 1), run.asked.map { it.size })
        assertEquals(listOf(10, 11), run.progress)
    }

    // AC-11
    @Test fun stopsAtAnErrorAndKeepsTheGroupsAlreadySaved() = runTest {
        val run = write(entries(23)) { call, words -> if (call == 0) allWritten(words) else PhraseRepository.Result.NoQuota }
        assertEquals(PhraseHint.NoQuota, run.result)
        assertEquals(2, run.asked.size)
        assertEquals(listOf((1..10).toList()), run.saved.map { it.keys.toList().sorted() })
        assertEquals(listOf(10), run.progress)
    }

    // AC-20 (việc 93)
    @Test fun runningOutOfTurnsMidwayKeepsTheSentencesAlreadyWritten() = runTest {
        val run = write(entries(23)) { call, words -> if (call == 0) allWritten(words) else PhraseRepository.Result.DailyLimit }
        assertEquals(PhraseHint.DailyLimit, run.result)
        assertEquals(2, run.asked.size)
        assertEquals(listOf((1..10).toList()), run.saved.map { it.keys.toList().sorted() })
    }

    // AC-7, AC-11
    @Test fun anErrorOnTheFirstGroupSavesNothing() = runTest {
        val run = write(entries(3)) { _, _ -> PhraseRepository.Result.NoConsent }
        assertEquals(PhraseHint.NoConsent, run.result)
        assertEquals(emptyList<Map<Int, Phrase>>(), run.saved)
    }

    // AC-11
    @Test fun savesOnlyTheWordsThatGotASentence() = runTest {
        val run = write(entries(3)) { _, words -> PhraseRepository.Result.Found(listOf(done(words[1]))) }
        assertNull(run.result)
        assertEquals(listOf(setOf(2)), run.saved.map { it.keys })
    }

    // AC-11
    @Test fun aGroupWithoutSentencesIsNotSavedAndTheRestContinues() = runTest {
        val run = write(entries(11)) { call, words ->
            if (call == 0) PhraseRepository.Result.Found(emptyList()) else allWritten(words)
        }
        assertNull(run.result)
        assertEquals(2, run.asked.size)
        assertEquals(listOf(setOf(11)), run.saved.map { it.keys })
        assertEquals(listOf(10, 11), run.progress)
    }

    // AC-7, AC-11
    @Test fun writingNoSentenceAtAllIsAFailure() = runTest {
        val run = write(entries(11)) { _, _ -> PhraseRepository.Result.Found(emptyList()) }
        assertEquals(PhraseHint.Failed, run.result)
        assertEquals(emptyList<Map<Int, Phrase>>(), run.saved)
    }

    // AC-11, AC-12: giá trị trả về cho danh sách trống chưa rõ nên không kiểm
    @Test fun anEmptyListAsksAndSavesNothing() = runTest {
        val run = write(emptyList()) { _, words -> allWritten(words) }
        assertEquals(emptyList<List<Phrase>>(), run.asked)
        assertEquals(emptyList<Map<Int, Phrase>>(), run.saved)
    }
}

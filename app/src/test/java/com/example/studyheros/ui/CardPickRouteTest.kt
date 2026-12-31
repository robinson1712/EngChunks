package com.example.studyheros.ui

import com.example.studyheros.domain.CardStudy
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardPickRouteTest {
    private val known: (String) -> Boolean = { it == CardStudy.QUESTION_ID }
    private val ids = listOf("chunk-w1", "vocab-1610612737", "own-3f2b9c1e-7a44-4d0b-9e51-0c6f2a8d1b77", "chunk-te12")
    private fun assertSurvivesRoute(s: Screen) = assertEquals(s, screenFromRoute(s.route(), known))

    // AC-16: xoay màn hình hoặc bị tắt ở màn chọn
    @Test fun anEmptyPickScreenSurvivesRoute() {
        assertSurvivesRoute(Screen.CardPick())
    }

    // AC-6, AC-16
    @Test fun aPickScreenKeepsItsCardsInOrder() {
        assertSurvivesRoute(Screen.CardPick(ids))
        assertSurvivesRoute(Screen.CardPick(ids.reversed()))
        assertSurvivesRoute(Screen.CardPick(listOf("chunk-w1")))
    }

    // AC-24: màn chọn không phải bài đang học dở
    @Test fun thePickScreenIsNotALessonInProgress() {
        assertNull(Screen.CardPick().encode())
        assertNull(Screen.CardPick(ids).encode())
    }

    // AC-26
    @Test fun matchingAndTypingKeepTheChosenCards() {
        assertSurvivesRoute(Screen.VocabMatch(FlashDeck.Cards(ids)))
        assertSurvivesRoute(Screen.VocabTyping(FlashDeck.Cards(ids)))
    }

    // AC-24: Gõ chữ và Nối từ không tạo lượt dở
    @Test fun matchingAndTypingAreNotALessonInProgress() {
        assertNull(Screen.VocabMatch(FlashDeck.Cards(ids)).encode())
        assertNull(Screen.VocabTyping(FlashDeck.Cards(ids)).encode())
    }

    // AC-24
    @Test fun everyNotebookGameSurvivesEncodeAndRoute() {
        val games = listOf(
            Screen.Match(CardStudy.QUESTION_ID, ids), Screen.FillBlank(CardStudy.QUESTION_ID, ids),
            Screen.Build(CardStudy.QUESTION_ID, ids), Screen.Speak(CardStudy.QUESTION_ID, ids),
        )
        for (s in games) {
            assertEquals(s, decodeScreen(s.encode(), known))
            assertSurvivesRoute(s)
        }
    }

    // AC-25: lượt không còn mở được thì không khôi phục
    @Test fun aNotebookGameIsNotRestoredWhenItsQuestionIsGone() {
        assertNull(decodeScreen(Screen.Match(CardStudy.QUESTION_ID, ids).encode()) { false })
    }

    // AC-24: "Tiếp tục bài đang học" mở đúng trò, đúng các từ
    @Test fun aNotebookSessionResumesAtTheGameOfItsStep() {
        val expected = mapOf(
            LessonStep.MATCH to Screen.Match(CardStudy.QUESTION_ID, ids),
            LessonStep.FILL_BLANK to Screen.FillBlank(CardStudy.QUESTION_ID, ids),
            LessonStep.BUILD to Screen.Build(CardStudy.QUESTION_ID, ids),
            LessonStep.SPEAK to Screen.Speak(CardStudy.QUESTION_ID, ids),
        )
        for ((step, screen) in expected) {
            assertEquals(screen, LessonSession(CardStudy.QUESTION_ID, ids, step).toScreen(known))
        }
    }

    // AC-24, AC-25
    @Test fun aNotebookSessionHasNoScreenWhenItsQuestionIsGone() {
        for (step in listOf(LessonStep.MATCH, LessonStep.FILL_BLANK, LessonStep.BUILD, LessonStep.SPEAK)) {
            assertNull(LessonSession(CardStudy.QUESTION_ID, ids, step).toScreen { false })
        }
    }

    // AC-22
    @Test fun theResultScreenSurvivesRoute() {
        assertSurvivesRoute(Screen.Result(CardStudy.QUESTION_ID, listOf(100, null, 0, 50)))
        assertSurvivesRoute(Screen.Result(CardStudy.QUESTION_ID, listOf(null, null, null, null)))
    }
}

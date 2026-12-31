package com.example.studyheros.ui

import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.ReviewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCodecTest {
    private val known: (String) -> Boolean = { it in setOf("w-1", "h-1") }

    @Test fun roundTrip() {
        for (s in listOf(Screen.Chunks("w-1"), Screen.Match("w-1", listOf("w1", "w2")), Screen.Speak("h-1", listOf("h1")))) {
            assertEquals(s, decodeScreen(s.encode(), known))
        }
    }

    @Test fun nonLearningScreensAreNotSaved() {
        assertNull(Screen.Home.encode())
        assertNull(Screen.Profile.encode())
    }

    // AC-10
    @Test fun everyScreenSurvivesRoute() {
        val lesson = FlashDeck.OfLesson("w-1")
        val mine = FlashDeck.Mine("a-1")
        val all = listOf(
            Screen.Home, Screen.Profile, Screen.Review, Screen.ReviewSession(ReviewMode.SMART), Screen.ReviewSession(ReviewMode.PICKED), Screen.VocabPick, Screen.Vocab,
            Screen.FlashTopics, Screen.FlashLessons("work"), Screen.MyLessons, Screen.MyLessonEdit(), Screen.MyLessonEdit("a-1"), Screen.Deck(lesson), Screen.Deck(mine),
            Screen.VocabFlash(lesson), Screen.VocabFlash(mine), Screen.VocabMatch(lesson), Screen.VocabMatch(mine), Screen.VocabTyping(lesson), Screen.VocabTyping(mine),
            Screen.Questions(), Screen.Questions("home"),
            Screen.Chunks("w-1"), Screen.Build("w-1", listOf("w1")), Screen.Result("w-1", listOf(100, null, 87, 50)),
        )
        all.forEach { assertEquals(it, screenFromRoute(it.route(), known)) }
        assertEquals(Screen.Home, screenFromRoute("junk", known))
        assertEquals(Screen.Vocab, screenFromRoute("VocabMatch|3", known)) // dạng cũ: số bài của bộ từ vựng đã bỏ
    }

    // AC-10: dạng lưu của bản cũ (topic:<id>) về màn Flash card, không crash
    @Test fun savedRoutesOfTheOldTopicDeckFallBackToTheFlashCardScreen() {
        val lesson = FlashDeck.OfLesson("w-1")
        val screens = listOf(Screen.Deck(lesson), Screen.VocabFlash(lesson), Screen.VocabMatch(lesson), Screen.VocabTyping(lesson))
        for (s in screens) {
            // dựng route cũ từ route mới để không phụ thuộc cách ghép tên màn
            val old = s.route().replace(lesson.encode(), "topic:work")
            assertEquals(old, Screen.Vocab, screenFromRoute(old, known))
        }
    }

    // việc 90, AC-4: màn của Sổ tay đã bỏ
    @Test fun savedRoutesOfTheOldNotebookFallBackWithoutCrashing() {
        for (old in listOf("Notebook", "CardPick|", "CardPick|chunk-w1,own-a", "Chunks|notebook|") + listOf("Match", "FillBlank", "Build", "Speak").map { "$it|notebook|chunk-w1,own-a" }) {
            assertEquals(old, Screen.Home, screenFromRoute(old, known))
            assertNull(old, decodeScreen(old, known))
        }
        for (name in listOf("Deck", "VocabFlash", "VocabMatch", "VocabTyping")) {
            assertEquals(name, Screen.Vocab, screenFromRoute("$name|cards:chunk-w1,own-a", known))
        }
    }

    // việc 91, AC-2: route của màn admin đã bỏ về Trang chủ, kể cả khi bài q-1 còn tồn tại
    @Test fun savedRoutesOfTheRemovedAdminScreensOpenHome() {
        for (old in listOf("Admin", "AdminEdit|", "AdminEdit|q-1")) {
            assertEquals(old, Screen.Home, screenFromRoute(old) { true })
        }
    }

    @Test fun badInputFallsBackToNull() {
        assertNull(decodeScreen(null, known))
        assertNull(decodeScreen("Match|nope|w1", known))
        assertNull(decodeScreen("Match|w-1|", known))
        assertNull(decodeScreen("junk", known))
    }
}

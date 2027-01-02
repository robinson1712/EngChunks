package com.example.studyheros.ui.games

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.TypingProgress
import com.example.studyheros.domain.TypingResult
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TypingGameTest {
    @get:Rule val compose = createComposeRule()

    private val apple = VocabEntry(1, "apple", "quả táo")
    private val banana = VocabEntry(2, "banana", "quả chuối")

    private val answers = mutableListOf<Pair<Int, Recall>>()
    private val progresses = mutableListOf<TypingProgress>()
    private var finished = 0
    private var skipped = 0

    private fun game(
        words: List<VocabEntry> = listOf(apple, banana),
        sameMeaning: Map<Int, List<VocabEntry>> = emptyMap(),
        progress: TypingProgress = TypingProgress(),
        step: String? = null,
        skippable: Boolean = false,
    ) {
        val skip: (() -> Unit)? = if (skippable) ({ skipped++ }) else null
        compose.setContent {
            StudyHerosTheme {
                TypingGame(
                    words = words,
                    sameMeaning = sameMeaning,
                    onBack = {},
                    onAnswer = { word, recall -> answers += word.id to recall },
                    onFinish = { finished++ },
                    progress = progress,
                    onProgress = { progresses += it },
                    step = step,
                    onSkip = skip,
                )
            }
        }
    }

    private fun node(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        val n = compose.onNodeWithText(text, substring = substring)
        runCatching { n.performScrollTo() }
        return n
    }

    private fun click(text: String) {
        node(text).performClick()
        compose.waitForIdle()
    }

    private fun type(text: String) {
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.waitForIdle()
    }

    // AC-16
    @Test fun rightAnswerIsRememberedAndMovesOnWhenAsked() {
        game()
        node("Từ 1/2 · gõ từ tiếng Anh theo nghĩa", substring = true).assertIsDisplayed()
        type("apple")
        click("Kiểm tra")
        node("Chính xác: apple").assertIsDisplayed()
        assertEquals(listOf(1 to Recall.REMEMBERED), answers)
        click("Từ tiếp theo")
        node("Từ 2/2", substring = true).assertIsDisplayed()
        assertEquals(1, progresses.last().index)
        assertEquals(1, progresses.last().remembered)
        assertEquals("", progresses.last().input)
        assertEquals(listOf(1 to Recall.REMEMBERED), answers)
    }

    // AC-16 (AC-14 việc 85)
    @Test fun anotherWordWithTheSameMeaningIsRight() {
        game(words = listOf(apple), sameMeaning = mapOf(1 to listOf(VocabEntry(3, "pome", "quả táo"))))
        type("pome")
        click("Kiểm tra")
        assertEquals(listOf(1 to Recall.REMEMBERED), answers)
    }

    // AC-16 (AC-14 việc 85), AC-17
    @Test fun rightAnswerAfterAHintIsShaky() {
        game()
        click("Gợi ý (0/3)")
        type("apple")
        click("Kiểm tra")
        assertEquals(listOf(1 to Recall.SHAKY), answers)
    }

    // AC-19, AC-16 (AC-10, AC-11 việc 85)
    @Test fun wrongAnswerIsForgottenOnceAndMovesOnByItself() {
        game()
        type("zzz")
        compose.mainClock.autoAdvance = false
        node("Kiểm tra").performClick()
        compose.mainClock.advanceTimeBy(100)
        node("Chưa đúng. Đáp án: apple").assertIsDisplayed()
        assertEquals(listOf(1 to Recall.FORGOT), answers)
        compose.mainClock.advanceTimeBy(2_500)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        node("Từ 2/2", substring = true).assertIsDisplayed()
        assertEquals(listOf(1 to Recall.FORGOT), answers)
    }

    // AC-19, AC-16 (AC-15 việc 85)
    @Test fun revealIsForgottenAndWaitsForTheLearner() {
        game(words = listOf(apple))
        compose.mainClock.advanceTimeBy(700)
        Thread.sleep(700)
        click("Hiện đáp án")
        node("Đáp án: apple").assertIsDisplayed()
        assertEquals(listOf(1 to Recall.FORGOT), answers)
        assertEquals(0, finished)
        click("Hoàn thành")
        assertEquals(1, finished)
        assertEquals(1, answers.size)
    }

    // AC-16 (AC-16 việc 85)
    @Test fun emptyBoxIsNotAnAnswer() {
        game()
        node("Kiểm tra").performClick()
        compose.waitForIdle()
        assertTrue(answers.isEmpty())
    }

    // AC-26
    @Test fun restoredProgressOpensAtTheSameWordWithTheTypedText() {
        game(progress = TypingProgress(index = 1, input = "banana"))
        node("Từ 2/2", substring = true).assertIsDisplayed()
        node("quả chuối", substring = true).assertIsDisplayed()
        click("Kiểm tra")
        assertEquals(listOf(2 to Recall.REMEMBERED), answers)
    }

    // AC-26
    @Test fun restoredAnsweredWordIsNotGradedAgain() {
        game(progress = TypingProgress(input = "apple", result = TypingResult.RIGHT))
        node("Chính xác: apple").assertIsDisplayed()
        click("Từ tiếp theo")
        assertTrue(answers.isEmpty())
    }

    // AC-14
    @Test fun stepIsShownBeforeTheSubtitle() {
        game(step = "Bước 3/5")
        node("Bước 3/5", substring = true).assertIsDisplayed()
        node("Từ 1/2", substring = true).assertIsDisplayed()
    }

    // AC-31, AC-16
    @Test fun noSkipButtonUnlessAsked() {
        game()
        compose.onNodeWithText("Bỏ qua").assertDoesNotExist()
        compose.onNodeWithText("Bước", substring = true).assertDoesNotExist()
    }

    // AC-21, AC-16
    @Test fun skipDoesNotGradeAnything() {
        game(skippable = true)
        // AC-27: trong 600 ms đầu của mỗi từ, cú bấm "Bỏ qua" bị bỏ qua nên phải chờ rồi mới bấm.
        compose.mainClock.advanceTimeBy(700)
        Thread.sleep(700)
        click("Bỏ qua")
        assertEquals(1, skipped)
        assertEquals(0, finished)
        assertTrue(answers.isEmpty())
    }

    // AC-27
    @Test fun skipRightAfterAWordAppearsIsIgnored() {
        compose.mainClock.autoAdvance = false
        game(skippable = true)
        node("Bỏ qua").performClick()
        compose.mainClock.advanceTimeBy(100)
        assertEquals(0, skipped)
        // Bấm lại sau khi hết khoá để chắc cú bấm đầu có trúng một nút dùng được.
        compose.mainClock.advanceTimeBy(700)
        Thread.sleep(700)
        compose.mainClock.autoAdvance = true
        click("Bỏ qua")
        assertEquals(1, skipped)
    }

    private val example = "I will never give up on my dream."
    private val giveUp = Chunk("1", "t", "give up", "bỏ cuộc", example)
    private val others = listOf(
        Chunk("2", "t", "take off", "cất cánh", "The plane will take off soon."),
        Chunk("3", "t", "look after", "chăm sóc", "I look after my sister."),
        Chunk("4", "t", "run into", "tình cờ gặp", "I run into him often."),
    )

    // AC-11, AC-14, AC-13
    @Test fun fillBlankUsesGivenOptionsAndShowsTheStep() {
        val graded = mutableListOf<Pair<String, Recall>>()
        compose.setContent {
            StudyHerosTheme {
                LessonFillBlankScreen(
                    chunks = listOf(giveUp),
                    onBack = {},
                    onFinish = { _, _ -> },
                    onSkip = {},
                    onAnswer = { id, recall -> graded += id to recall },
                    options = { listOf(it) + others },
                    step = "Bước 2/5",
                )
            }
        }
        node("Bước 2/5", substring = true).assertIsDisplayed()
        node("Câu 1/1", substring = true).assertIsDisplayed()
        for (text in listOf("give up", "take off", "look after", "run into")) node(text).assertIsDisplayed()
        click("take off")
        assertEquals(listOf("1" to Recall.FORGOT), graded)
    }

    // AC-31
    @Test fun fillBlankWithoutNewArgumentsUsesItsOwnChunks() {
        compose.setContent {
            StudyHerosTheme {
                LessonFillBlankScreen(chunks = listOf(giveUp), onBack = {}, onFinish = { _, _ -> }, onSkip = {})
            }
        }
        node("Câu 1/1 · chọn cụm hợp với câu", substring = true).assertIsDisplayed()
        node("give up").assertIsDisplayed()
        compose.onNodeWithText("take off").assertDoesNotExist()
        compose.onNodeWithText("Bước", substring = true).assertDoesNotExist()
    }
}

package com.example.studyheros.ui.speaking

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Đi hết màn Luyện nói bằng cách gõ câu (không cần micro). */
@RunWith(AndroidJUnit4::class)
class LessonSpeakingScreenTest {
    @get:Rule val rule = createComposeRule()

    private val chunks = listOf(
        Chunk("a", "t", "take a break", "nghỉ", "I take a break every hour."),
        Chunk("b", "t", "stay focused", "tập trung", "I use a timer to stay focused."),
    )
    private var done: List<String>? = null

    private fun open(progress: GameProgress = GameProgress()) = rule.setContent {
        LessonSpeakingScreen(chunks, onBack = {}, onDone = { done = it }, onSkip = {}, progress = progress)
    }

    @Test fun finishesAfterReadingEverySentence() {
        open()
        rule.onNodeWithText("Câu 1/2 · đọc to câu bên dưới").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("one")
        rule.onNodeWithText("Câu tiếp theo").performClick()
        rule.onNodeWithText("Câu 2/2 · đọc to câu bên dưới").assertIsDisplayed()
        assertNull(done)
        rule.onNode(hasSetTextAction()).performTextInput("two")
        rule.onNodeWithText("Xem kết quả").performClick()
        rule.runOnIdle { assertEquals(listOf("one", "two"), done) }
    }

    /** Lượt dở của bản cũ dừng ở phần tự trả lời: mở lại ở câu cuối, giữ lời đã đọc. */
    @Test fun oldProgressPastLastSentenceReopensLastSentence() {
        open(GameProgress(index = 2, spoken = listOf("one", "two"), draft = "my old answer"))
        rule.onNodeWithText("Câu 2/2 · đọc to câu bên dưới").assertIsDisplayed()
        rule.onNodeWithText("Xem kết quả").performClick()
        rule.runOnIdle { assertEquals(listOf("one", "two"), done) }
    }
}

package com.example.studyheros.ui.admin

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Gợi ý của Gemini trong form soạn bài của admin (việc 100); kết quả được nạp sẵn nên test không cần mạng. Cần build có google-services.json. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AdminLessonEditScreenTest {
    @get:Rule val rule = createComposeRule()

    @Before fun open() {
        runBlocking { ContentRepository.load(InstrumentationRegistry.getInstrumentation().targetContext) }
        PhraseRepository.remember("dog", listOf(Phrase("hot dog", "bánh mì kẹp xúc xích", "I eat a hot dog.", "Tôi ăn bánh mì xúc xích."), Phrase("walk the dog", "dắt chó đi dạo")))
        PhraseRepository.remember("focus", listOf(Phrase("stay focused", "giữ sự tập trung"), Phrase("lose focus", "mất tập trung")))
        rule.setContent { AdminLessonEditScreen(null, onDone = {}) }
        rule.waitUntilAtLeastOneExists(hasText("Cụm 1"))
    }

    private fun field(label: String, chunk: Int = 1): SemanticsNodeInteraction = rule.onAllNodes(hasSetTextAction() and hasText(label))[chunk - 1].performScrollTo()
    private fun typePhrase(text: String, chunk: Int = 1) = field("Cụm từ *", chunk).performTextInput(text)
    private fun pick(phrase: String, chunk: Int = 1) {
        rule.waitUntilAtLeastOneExists(hasText(phrase))
        field("Nghĩa *", chunk) // ô ngay dưới hàng gợi ý: cuộn tới thẻ thì chỉ cuộn ngang
        rule.onNodeWithText(phrase).performClick()
    }

    // AC-1
    @Test fun lessonButtonSaysWhatItWillFill() {
        rule.onNodeWithText("Gợi ý tên bài và cụm từ").assertExists()
        field(TITLE).performTextInput("I love dogs.")
        rule.onNodeWithText("Gợi ý cụm từ cho bài này").assertExists()
        rule.onNodeWithText("Gợi ý tên bài và cụm từ").assertDoesNotExist()
    }

    // AC-12
    @Test fun pickingSuggestionFillsTheChunkAndDropsOldVariants() {
        field(VARIANTS).performTextInput("dogs")
        typePhrase("dog")
        pick("hot dog")
        field("Cụm từ *").assertTextContains("hot dog")
        field("Nghĩa *").assertTextContains("bánh mì kẹp xúc xích").assertIsFocused()
        field(EXAMPLE).assertTextContains("I eat a hot dog.")
        field("Nghĩa câu ví dụ").assertTextContains("Tôi ăn bánh mì xúc xích.")
        rule.onAllNodesWithText("dogs").fetchSemanticsNodes().let { assert(it.isEmpty()) }
        rule.onNodeWithText("Gợi ý câu").assertDoesNotExist()
    }

    // AC-15
    @Test fun suggestionsFollowTheChunkWhenItMoves() {
        typePhrase("dog")
        rule.waitUntilAtLeastOneExists(hasText("hot dog"))
        rule.onAllNodesWithContentDescription("Chuyển xuống")[0].performScrollTo().performClick()
        rule.onAllNodes(isFocused()).assertCountEquals(0) // ô đang gõ đi theo cụm thì bàn phím đẩy lệch cả màn
        pick("hot dog", chunk = 2)
        field("Cụm từ *", chunk = 2).assertTextContains("hot dog")
    }

    // AC-15
    @Test fun deletingTheChunkDropsItsSuggestions() {
        typePhrase("dog")
        rule.waitUntilAtLeastOneExists(hasText("hot dog"))
        rule.onAllNodesWithText("Xoá")[0].performScrollTo().performClick()
        rule.onNodeWithText("hot dog").assertDoesNotExist()
    }

    // AC-13: câu chứa một biến thể cũng là câu dùng được
    @Test fun sentenceButtonShowsUntilTheSentenceFits() {
        typePhrase("dog")
        pick("walk the dog")
        rule.onNodeWithText("Gợi ý câu").assertExists()
        field(EXAMPLE).performTextReplacement("I took the dog out.")
        rule.onNodeWithText("Gợi ý câu").assertExists()
        field(VARIANTS).performTextInput("took the dog out")
        rule.onNodeWithText("Gợi ý câu").assertDoesNotExist()
    }

    // AC-11
    @Test fun phraseOfAnotherLessonIsNotSuggested() {
        typePhrase("focus")
        rule.waitUntilAtLeastOneExists(hasText("lose focus"))
        rule.onNodeWithText("stay focused").assertDoesNotExist()
    }

    private companion object {
        const val TITLE = "Tên bài (câu khẳng định tiếng Anh) *"
        const val EXAMPLE = "Câu ví dụ (chứa cụm) *"
        const val VARIANTS = "Biến thể (cách nhau bởi dấu phẩy)"
    }
}

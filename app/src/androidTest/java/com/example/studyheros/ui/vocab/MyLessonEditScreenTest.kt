package com.example.studyheros.ui.vocab

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Gợi ý cụm từ khi thêm từ; kết quả của Gemini được nạp sẵn nên test không cần mạng. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MyLessonEditScreenTest {
    @get:Rule val rule = createComposeRule()
    private var saved = false

    @Before fun open() {
        PhraseRepository.remember("dog", listOf(Phrase("hot dog", "bánh mì kẹp xúc xích", "I eat a hot dog.", "Tôi ăn bánh mì xúc xích."), Phrase("walk the dog", "dắt chó đi dạo")))
        PhraseRepository.remember("focus", listOf(Phrase("stay focused", "giữ sự tập trung"), Phrase("lose focus", "mất tập trung")))
        PhraseRepository.remember("zzz", emptyList())
        rule.setContent { MyLessonEditScreen(null, onSaved = { saved = true }, onBack = {}) }
        rule.waitUntilAtLeastOneExists(hasText("Từ 1"))
    }

    private fun words() = rule.onAllNodes(hasSetTextAction() and hasText("Tiếng Anh"))
    private fun meanings() = rule.onAllNodes(hasSetTextAction() and hasText("Nghĩa tiếng Việt"))
    private fun examples() = rule.onAllNodes(hasSetTextAction() and hasText("Câu ví dụ"))
    private fun exampleMeanings() = rule.onAllNodes(hasSetTextAction() and hasText("Nghĩa của câu"))

    // việc 93, AC-14
    @Test fun pickingSuggestionFillsWordAndMeaning() {
        words()[0].performTextInput("dog")
        rule.waitUntilAtLeastOneExists(hasText("walk the dog"))
        rule.onNodeWithText("hot dog").assertIsDisplayed().performClick()
        words()[0].assertTextContains("hot dog")
        meanings()[0].assertTextContains("bánh mì kẹp xúc xích").assertIsFocused()
        rule.onNodeWithText("walk the dog").assertDoesNotExist()
    }

    // việc 84, AC-1, AC-2; việc 93, AC-23
    @Test fun pickingSuggestionFillsTheSentenceToo() {
        examples().assertCountEquals(0) // dòng trống chỉ có hai ô
        words()[0].performTextInput("dog")
        rule.waitUntilAtLeastOneExists(hasText("hot dog"))
        rule.onNodeWithText("hot dog").performClick()
        examples()[0].assertTextContains("I eat a hot dog.")
        exampleMeanings()[0].assertTextContains("Tôi ăn bánh mì xúc xích.")
        rule.onNodeWithText("✨ Gợi ý câu").assertDoesNotExist()
    }

    // việc 84, AC-2, AC-3
    @Test fun suggestionWithoutSentenceLeavesItBlankAndOffersToWriteOne() {
        words()[0].performTextInput("dog")
        rule.waitUntilAtLeastOneExists(hasText("walk the dog"))
        rule.onNodeWithText("walk the dog").performClick()
        words()[0].assertTextContains("walk the dog")
        rule.onNodeWithText("✨ Gợi ý câu").assertExists()
    }

    // việc 84, AC-5
    @Test fun sentenceWithoutTheWordIsNotSaved() {
        rule.onAllNodes(hasSetTextAction() and hasText("Tên bài học *"))[0].performTextInput("Bài thử")
        words()[0].performTextInput("zzz")
        meanings()[0].performTextInput("nghĩa")
        examples()[0].performTextInput("I like tea.")
        rule.onNodeWithText("Lưu bài học").performClick()
        rule.waitUntilAtLeastOneExists(hasText("Câu phải chứa đúng “zzz”", substring = true))
        assert(!saved)
    }

    // việc 93, AC-15
    @Test fun phraseTaughtInTopicsIsNotSuggested() {
        words()[0].performTextInput("focus")
        rule.waitUntilAtLeastOneExists(hasText("lose focus"))
        rule.onAllNodesWithText("stay focused").fetchSemanticsNodes().let { assert(it.isEmpty()) }
    }

    // việc 93, AC-15
    @Test fun saysWhenThereIsNothingToSuggest() {
        words()[0].performTextInput("zzz")
        rule.waitUntilAtLeastOneExists(hasText("Không có cụm nào để gợi ý cho từ này."))
        rule.onNodeWithText("✨ Gợi ý cụm").assertDoesNotExist()
    }

    // việc 93, AC-10. Cần build có google-services.json và máy chưa đồng ý gửi chữ. Không bấm nút vì sẽ gọi mạng.
    @Test fun wordWithoutStoredSuggestionsOffersTheAskButton() {
        rule.onNodeWithText("✨ Gợi ý cụm").assertDoesNotExist()
        words()[0].performTextInput("qzvx lantern")
        rule.waitUntilAtLeastOneExists(hasText("✨ Gợi ý cụm"))
        rule.onNodeWithText("✨ Gợi ý cụm").assertExists()
    }
}

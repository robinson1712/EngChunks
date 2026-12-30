package com.example.studyheros.ui.vocab

import androidx.compose.ui.test.ExperimentalTestApi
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

    @Before fun open() {
        PhraseRepository.remember("dog", listOf(Phrase("hot dog", "bánh mì kẹp xúc xích"), Phrase("walk the dog", "dắt chó đi dạo")))
        PhraseRepository.remember("focus", listOf(Phrase("stay focused", "giữ sự tập trung"), Phrase("lose focus", "mất tập trung")))
        PhraseRepository.remember("zzz", emptyList())
        rule.setContent { MyLessonEditScreen(null, onSaved = {}, onBack = {}) }
        rule.waitUntilAtLeastOneExists(hasText("Từ 1"))
    }

    private fun words() = rule.onAllNodes(hasSetTextAction() and hasText("Tiếng Anh"))
    private fun meanings() = rule.onAllNodes(hasSetTextAction() and hasText("Nghĩa tiếng Việt"))

    @Test fun pickingSuggestionFillsWordAndMeaning() {
        words()[0].performTextInput("dog")
        rule.waitUntilAtLeastOneExists(hasText("walk the dog"))
        rule.onNodeWithText("hot dog").assertIsDisplayed().performClick()
        words()[0].assertTextContains("hot dog")
        meanings()[0].assertTextContains("bánh mì kẹp xúc xích").assertIsFocused()
        rule.onNodeWithText("walk the dog").assertDoesNotExist()
    }

    @Test fun phraseTaughtInTopicsIsNotSuggested() {
        words()[0].performTextInput("focus")
        rule.waitUntilAtLeastOneExists(hasText("lose focus"))
        rule.onAllNodesWithText("stay focused").fetchSemanticsNodes().let { assert(it.isEmpty()) }
    }

    @Test fun saysWhenThereIsNothingToSuggest() {
        words()[0].performTextInput("zzz")
        rule.waitUntilAtLeastOneExists(hasText("Không có cụm nào để gợi ý cho từ này."))
    }
}

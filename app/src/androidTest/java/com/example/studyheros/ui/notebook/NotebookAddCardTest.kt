package com.example.studyheros.ui.notebook

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gợi ý cụm từ khi thêm thẻ Sổ tay; kết quả của Gemini được nạp sẵn nên test không cần mạng.
 * Máy ảo có dữ liệu thật: KHÔNG bấm "Lưu" khi form hợp lệ, không sửa hay xoá thẻ nào.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class NotebookAddCardTest {
    @get:Rule val rule = createComposeRule()

    private val addButton = hasText("＋  Thêm thẻ")
    private val nothingToSuggest = "Không có cụm nào để gợi ý cho từ này."

    @Before fun open() {
        PhraseRepository.remember(
            "zqxdog",
            listOf(Phrase("zqx hot dog", "nghĩa thử một"), Phrase("zqx walk the dog", "nghĩa thử hai")),
        )
        // Nếu chọn xong mà còn hỏi tiếp với cụm vừa điền thì cụm này sẽ hiện ra.
        PhraseRepository.remember("zqx hot dog", listOf(Phrase("zqx asked again", "không được hiện")))
        PhraseRepository.remember("zqxmany", List(8) { Phrase("zqx many ${it + 1}", "nghĩa số ${it + 1}") })
        PhraseRepository.remember(
            "zqxfocus",
            listOf(Phrase("stay focused", "giữ sự tập trung"), Phrase("zqx lose focus", "nghĩa thử ba")),
        )
        PhraseRepository.remember("zqxtaught", listOf(Phrase("Stay focused!", "giữ sự tập trung")))
        PhraseRepository.remember("zqxempty", emptyList())
        rule.setContent { NotebookScreen(onBack = {}, onStudy = {}) }
        openDialog()
    }

    private fun openDialog() {
        rule.waitUntilAtLeastOneExists(addButton, 10_000)
        // Nút không nằm trong vùng cuộn thì performScrollTo báo lỗi, khi đó bấm thẳng.
        runCatching { rule.onNode(addButton).performScrollTo() }
        rule.onNode(addButton).performClick()
        rule.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Cụm từ *"))
    }

    private fun field(label: String) = rule.onNode(hasSetTextAction() and hasText(label))
    private fun phraseField() = field("Cụm từ *")
    private fun meaningField() = field("Nghĩa *")
    private fun exampleField() = field("Câu ví dụ (tuỳ chọn)")

    /** Chỉ tìm trong hộp thoại: thẻ thật ở màn phía sau có thể trùng chữ. */
    private fun inDialog(text: String) = hasText(text) and hasAnyAncestor(isDialog())

    private fun assertAbsentInDialog(text: String) =
        assertTrue("'$text' không được hiện", rule.onAllNodes(inDialog(text)).fetchSemanticsNodes().isEmpty())

    private fun waitInDialog(text: String) = rule.waitUntilAtLeastOneExists(inDialog(text), 5_000)

    private fun pick(text: String) {
        val node = rule.onNode(inDialog(text))
        runCatching { node.performScrollTo() }
        node.performClick()
        rule.waitForIdle()
    }

    private fun topicTexts() = rule.onAllNodes(inDialog("Chủ đề")).fetchSemanticsNodes().map { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } to
            node.config.getOrNull(SemanticsProperties.EditableText)?.text
    }

    // AC-1
    @Test fun showsPhrasesWithMeaningsUnderThePhraseField() {
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx hot dog")
        rule.onNode(inDialog("nghĩa thử một")).assertExists()
        rule.onNode(inDialog("zqx walk the dog")).assertExists()
        rule.onNode(inDialog("nghĩa thử hai")).assertExists()
    }

    // AC-1
    @Test fun showsAtMostSixPhrases() {
        phraseField().performTextInput("zqxmany")
        waitInDialog("zqx many 1")
        rule.onNode(inDialog("zqx many 6")).assertExists()
        assertAbsentInDialog("zqx many 7")
        assertAbsentInDialog("zqx many 8")
    }

    // AC-7
    @Test fun phraseTaughtInTopicsIsNotSuggested() {
        phraseField().performTextInput("zqxfocus")
        waitInDialog("zqx lose focus")
        assertAbsentInDialog("stay focused")
    }

    // AC-8
    @Test fun saysWhenThereIsNothingToSuggest() {
        phraseField().performTextInput("zqxempty")
        waitInDialog(nothingToSuggest)
    }

    // AC-7, AC-8
    @Test fun saysNothingToSuggestWhenOnlyTaughtPhrasesCameBack() {
        phraseField().performTextInput("zqxtaught")
        waitInDialog(nothingToSuggest)
        assertAbsentInDialog("Stay focused!")
    }

    // AC-9
    @Test fun pickingFillsPhraseAndMeaningAndMovesFocus() {
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx hot dog")
        pick("zqx hot dog")
        phraseField().assertTextContains("zqx hot dog")
        meaningField().assertTextContains("nghĩa thử một").assertIsFocused()
        assertAbsentInDialog("zqx walk the dog")
    }

    // AC-9
    @Test fun pickingReplacesAHandTypedMeaning() {
        meaningField().performTextInput("nghĩa tự gõ")
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx walk the dog")
        pick("zqx walk the dog")
        phraseField().assertTextContains("zqx walk the dog")
        meaningField().assertTextContains("nghĩa thử hai")
        assertAbsentInDialog("nghĩa tự gõ")
    }

    // AC-9
    @Test fun pickingDoesNotAskForThePickedPhrase() {
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx hot dog")
        pick("zqx hot dog")
        rule.mainClock.advanceTimeBy(2_000)
        Thread.sleep(1_500)
        rule.waitForIdle()
        assertAbsentInDialog("zqx asked again")
        assertAbsentInDialog("Đang tìm cụm từ…")
        assertAbsentInDialog(nothingToSuggest)
    }

    // AC-10: không bấm "Lưu" vì form lúc này hợp lệ
    @Test fun pickingKeepsExampleAndTopicAndDoesNotSave() {
        exampleField().performTextInput("zqx example sentence")
        val topicBefore = topicTexts()
        assertTrue("không tìm thấy 'Chủ đề'", topicBefore.isNotEmpty())
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx hot dog")
        pick("zqx hot dog")
        exampleField().assertTextContains("zqx example sentence")
        assertEquals(topicBefore, topicTexts())
        rule.onNode(inDialog("Lưu")).assertExists()
    }

    // AC-11
    @Test fun reopeningAfterCancelShowsNoOldPhrases() {
        phraseField().performTextInput("zqxdog")
        waitInDialog("zqx hot dog")
        val cancel = rule.onNode(inDialog("Hủy"))
        runCatching { cancel.performScrollTo() }
        cancel.performClick()
        rule.waitUntilDoesNotExist(isDialog())
        openDialog()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        assertAbsentInDialog("zqx hot dog")
        assertAbsentInDialog("zqx walk the dog")
        assertAbsentInDialog("Đang tìm cụm từ…")
        assertAbsentInDialog(nothingToSuggest)
    }
}

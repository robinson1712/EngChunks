package com.example.studyheros.ui.home

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Việc 107: lưới chủ đề ở Trang chủ. */
@RunWith(AndroidJUnit4::class)
class TopicGridTest {
    @get:Rule val rule = createComposeRule()

    private val topics = listOf(
        Topic("food", "Ăn uống", "🍜", 1),
        Topic("weather", "Thời tiết, khí hậu và bảo vệ môi trường sống quanh ta", "🌦️", 2),
        Topic("travel", "Du lịch", "✈️", 3),
    )
    private val opened = mutableListOf<String>()

    private fun show(list: List<Topic> = topics) {
        rule.setContent {
            StudyHerosTheme {
                TopicGrid(list, mapOf("food" to 2, "weather" to 10), 2, { opened += it }, Modifier.width(360.dp))
            }
        }
    }

    private fun cell(name: String) = rule.onNode(hasClickAction() and hasText(name))
    private fun bounds(index: Int): Rect = cell(topics[index].name).fetchSemanticsNode().boundsInRoot

    // AC-14
    @Test fun cellsInTheSameRowHaveTheSameHeight() {
        show()
        val first = bounds(0)
        val second = bounds(1)
        assertEquals(first.top, second.top, 1f)
        assertEquals(first.height, second.height, 1f)
        assertTrue(first.right <= second.left)
    }

    // AC-14
    @Test fun lastOddCellIsOneColumnWide() {
        show()
        val first = bounds(0)
        val last = bounds(2)
        assertEquals(first.width, last.width, 1f)
        assertEquals(first.left, last.left, 1f)
        assertTrue(last.top >= first.bottom)
    }

    // AC-14, AC-23
    @Test fun tappingACellOpensItsTopic() {
        show()
        cell("Du lịch").performClick()
        cell("Ăn uống").performClick()
        rule.runOnIdle { assertEquals(listOf("travel", "food"), opened) }
    }

    // AC-2: emoji lạ do admin nhập vẫn hiện nguyên chữ trong ô
    @Test fun unknownEmojiIsShownAsTyped() {
        show(listOf(Topic("space", "Vũ trụ", "🚀", 1)))
        rule.onNodeWithText("🚀", substring = true, useUnmergedTree = true).assertExists()
    }
}

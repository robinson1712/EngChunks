package com.example.studyheros.ui.review

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewGame
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewRound
import com.example.studyheros.domain.ReviewStage
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ReviewGameUiTest {
    @get:Rule val compose = createComposeRule()

    private val today: LocalDate = LocalDate.of(2027, 1, 2)

    private fun node(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        val n = compose.onNodeWithText(text, substring = substring)
        runCatching { n.performScrollTo() } // nút có thể nằm ngoài vùng cuộn
        return n
    }

    private fun shown(text: String) = node(text, substring = true).assertIsDisplayed()
    private fun exact(text: String) = node(text).assertIsDisplayed()
    private fun absent(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()
    private fun absentExact(text: String) = compose.onNodeWithText(text).assertDoesNotExist()

    // AC-1
    @Test fun styleButtonsShowAllFourWaysAndReportTheChosenOne() {
        val chosen = mutableListOf<ReviewStyle>()
        compose.setContent { StudyHerosTheme { ReviewStyleButtons(onStyle = { chosen += it }) } }
        for (label in listOf("Ôn tập toàn diện", "Nối từ", "Gõ chữ", "Lật thẻ")) node(label).performClick()
        compose.waitForIdle()
        assertEquals(listOf(ReviewStyle.FULL, ReviewStyle.MATCH, ReviewStyle.TYPING, ReviewStyle.FLIP), chosen)
    }

    // AC-3
    @Test fun styleDialogShowsTitleAndReportsEachWay() {
        val chosen = mutableListOf<ReviewStyle>()
        compose.setContent { StudyHerosTheme { ReviewStyleDialog(onStyle = { chosen += it }, onDismiss = {}) } }
        compose.onNodeWithText("Chọn cách ôn").assertIsDisplayed()
        for (label in listOf("Ôn tập toàn diện", "Nối từ", "Gõ chữ", "Lật thẻ")) node(label).performClick()
        compose.waitForIdle()
        assertEquals(listOf(ReviewStyle.FULL, ReviewStyle.MATCH, ReviewStyle.TYPING, ReviewStyle.FLIP), chosen)
    }

    private fun entry(id: Int, word: String) = VocabEntry(id, word, "nghĩa $id")

    private fun state(
        mode: ReviewMode,
        items: List<ReviewItem>,
        results: Map<Int, Recall>,
        schedules: Map<Int, SpacedRepetition.Schedule> = emptyMap(),
        rest: Int = 0,
        xp: Int = 0,
        changed: Boolean = false,
        writing: Int = 0,
    ): ReviewGameUiState {
        val stages = listOf(ReviewStage(ReviewGame.TYPING, items.map { it.word }))
        val round = ReviewRound(ReviewStyle.TYPING, stages, at = 1, results = results, written = schedules.keys)
        return ReviewGameUiState(mode, items, round, rest, schedules = schedules, xp = xp, changed = changed, writing = writing)
    }

    private var again = 0
    private var back = 0

    private fun summary(ui: ReviewGameUiState) {
        compose.setContent {
            StudyHerosTheme { ReviewGameSummary(ui, ReviewStyle.TYPING, today, onAgain = { again++ }, onBack = { back++ }) }
        }
    }

    private val remembered = SpacedRepetition.Schedule(2, today.plusDays(7))
    private val forgotten = SpacedRepetition.Schedule(0, today, lapses = 1, lapsedAt = today.atTime(9, 0))
    private val dueToday = SpacedRepetition.Schedule(1, today)
    private val dueLater = SpacedRepetition.Schedule(1, today.plusDays(3))

    // AC-28
    @Test fun summaryShowsCountsXpAndEachWordWithNewSchedule() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday), ReviewItem(entry(2, "banana"), null))
        summary(
            state(
                ReviewMode.PICKED, items, mapOf(1 to Recall.REMEMBERED, 2 to Recall.FORGOT),
                mapOf(1 to remembered, 2 to forgotten), xp = 4, changed = true,
            ),
        )
        exact("Xong 2 từ")
        shown("nhớ 1/2 từ")
        shown("+4 XP")
        shown("lịch ôn đã được cập nhật")
        exact("apple")
        exact("Nhớ")
        shown("còn nhớ 100% · Ôn sau 7 ngày")
        exact("banana")
        exact("Sai")
        shown("còn nhớ 60% · Đến hạn hôm nay")
    }

    // AC-28
    @Test fun unansweredWordShowsOldScheduleAndIsNotCounted() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday), ReviewItem(entry(2, "banana"), dueToday))
        summary(state(ReviewMode.PICKED, items, mapOf(1 to Recall.SHAKY), mapOf(1 to dueLater), changed = true))
        exact("Xong 1 từ")
        shown("nhớ 0/1 từ")
        exact("Chưa chắc")
        exact("Chưa ôn")
        shown("còn nhớ 80% · Đến hạn hôm nay")
        absent("XP")
    }

    // AC-28
    @Test fun unansweredNewWordHasNoPercentOrDate() {
        val items = listOf(ReviewItem(entry(1, "apple"), null))
        summary(state(ReviewMode.PICKED, items, emptyMap()))
        exact("Chưa ôn từ nào")
        exact("Chưa ôn")
        shown("Từ mới")
        absent("còn nhớ")
        absent("XP")
        absent("lịch ôn giữ nguyên")
        absent("đã được cập nhật")
    }

    // AC-28
    @Test fun answersThatChangeNothingSayTheScheduleIsKept() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueLater))
        summary(state(ReviewMode.PICKED, items, mapOf(1 to Recall.REMEMBERED), mapOf(1 to dueLater), changed = false))
        shown("hôm nay đã ôn rồi, lịch ôn giữ nguyên")
        absent("đã được cập nhật")
    }

    // AC-29
    @Test fun smartWithWordsLeftOffersAnotherTurn() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.SMART, items, mapOf(1 to Recall.FORGOT), mapOf(1 to forgotten), rest = 2, changed = true))
        shown("còn 3 thẻ đến hạn")
        node("Ôn tiếp").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(1, again)
        absentExact("Ôn lại lượt nữa")
    }

    // AC-29, AC-30
    @Test fun smartWithNothingLeftOnlyGoesBack() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.SMART, items, mapOf(1 to Recall.REMEMBERED), mapOf(1 to remembered), changed = true))
        absent("thẻ đến hạn")
        absentExact("Ôn tiếp")
        absentExact("Ôn lại lượt nữa")
        node("Về Ôn tập").performClick()
        compose.waitForIdle()
        assertEquals(1, back)
    }

    // AC-29
    @Test fun smartWithNoAnswersStillSaysHowManyAreDue() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.SMART, items, emptyMap(), rest = 2))
        exact("Chưa ôn từ nào")
        shown("còn 3 thẻ đến hạn")
        node("Ôn tiếp").assertIsEnabled()
    }

    // AC-30
    @Test fun pickedWithUnseenWordsOffersAnotherTurn() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.PICKED, items, mapOf(1 to Recall.REMEMBERED), mapOf(1 to remembered), rest = 1, changed = true))
        shown("còn 1 từ chưa ôn")
        node("Ôn tiếp").performClick()
        compose.waitForIdle()
        assertEquals(1, again)
        absentExact("Ôn lại lượt nữa")
        node("Về Ôn tập").assertIsDisplayed()
    }

    // AC-30
    @Test fun pickedWithAllSeenOffersARepeat() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.PICKED, items, mapOf(1 to Recall.REMEMBERED), mapOf(1 to remembered), changed = true))
        absentExact("Ôn tiếp")
        node("Ôn lại lượt nữa").performClick()
        node("Về Ôn tập").performClick()
        compose.waitForIdle()
        assertEquals(1, again)
        assertEquals(1, back)
    }

    // AC-27
    @Test fun againIsLockedWhileStillSaving() {
        val items = listOf(ReviewItem(entry(1, "apple"), dueToday))
        summary(state(ReviewMode.PICKED, items, mapOf(1 to Recall.REMEMBERED), rest = 2, writing = 1))
        shown("đang lưu lịch ôn…")
        node("Ôn tiếp").assertIsNotEnabled()
    }
}

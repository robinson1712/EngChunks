package com.example.studyheros.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ReviewDueUiTest {
    @get:Rule val compose = createComposeRule()

    private val today: LocalDate = LocalDate.of(2027, 1, 2)
    private val dueToday = SpacedRepetition.Schedule(1, today)

    private val styleLabels = listOf("Ôn tập toàn diện", "Nối từ", "Gõ chữ", "Lật thẻ")
    private val styles = listOf(ReviewStyle.FULL, ReviewStyle.MATCH, ReviewStyle.TYPING, ReviewStyle.FLIP)

    private fun item(id: Int, word: String, schedule: SpacedRepetition.Schedule = dueToday) =
        ReviewItem(VocabEntry(id, word, "nghĩa $id"), schedule)

    private val apple = item(1, "apple")
    private val banana = item(2, "banana")
    private val cherry = item(3, "cherry")
    private val three = listOf(apple, banana, cherry)

    private var due by mutableStateOf<List<ReviewItem>?>(null)
    private var skipped by mutableStateOf(emptySet<Int>())
    private val started = mutableListOf<ReviewStyle>()
    private var back = 0
    private var listOpened = 0

    private fun list(words: List<ReviewItem>?, initial: Set<Int> = emptySet()) {
        due = words
        skipped = initial
        compose.setContent {
            StudyHerosTheme {
                ReviewDueList(
                    due = due, today = today, skipped = skipped,
                    onSkip = { skipped = it }, onStart = { started += it }, onBack = { back++ },
                )
            }
        }
    }

    private fun card(words: List<ReviewItem>, skip: Set<Int> = emptySet(), weakest: List<ReviewItem> = emptyList()) {
        compose.setContent {
            StudyHerosTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SmartBranch(
                        due = words, weakest = weakest, skipped = skip, today = today,
                        onStart = { started += it }, onList = { listOpened++ },
                    )
                }
            }
        }
    }

    private fun node(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        val n = compose.onNodeWithText(text, substring = substring)
        runCatching { n.performScrollTo() } // nút có thể nằm ngoài vùng cuộn
        return n
    }

    /** Cuộn danh sách tới chữ [text]; chữ nằm ngoài danh sách thì bỏ qua. */
    private fun listNode(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        runCatching { compose.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = substring)) }
        return compose.onNodeWithText(text, substring = substring)
    }

    private fun shown(text: String) = listNode(text).assertIsDisplayed()
    private fun absent(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()
    private fun absentExact(text: String) = compose.onNodeWithText(text).assertDoesNotExist()

    private fun tap(text: String) {
        listNode(text).performClick()
        compose.waitForIdle()
    }

    /** Trạng thái các ô tick từ trên xuống; chỉ dùng khi ít từ để mọi dòng cùng nằm trên màn. */
    private fun ticks(vararg on: Boolean) {
        val boxes = compose.onAllNodes(isToggleable())
        boxes.assertCountEquals(on.size)
        on.forEachIndexed { i, isOn -> if (isOn) boxes[i].assertIsOn() else boxes[i].assertIsOff() }
    }

    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun assertTopToBottom(vararg words: String) {
        val tops = words.map { top(it) }
        for (i in 1 until tops.size) assertTrue("${words[i - 1]} phải nằm trên ${words[i]}", tops[i - 1] < tops[i])
    }

    // ---- Màn "Từ cần ôn" ----

    // AC-2
    @Test fun eachRowShowsWordMeaningReasonAndRememberedPercent() {
        list(listOf(apple))
        shown("apple")
        shown("nghĩa 1")
        shown("Đến hạn hôm nay · còn nhớ khoảng 80%")
        ticks(true)
    }

    // AC-2
    @Test fun lateAndLapsedWordsShowTheirOwnReason() {
        val late = SpacedRepetition.Schedule(1, today.minusDays(3))
        val lapsed = SpacedRepetition.Schedule(0, today, lapses = 2, lapsedAt = today.minusDays(1).atTime(9, 0))
        list(listOf(item(1, "apple", late), item(2, "banana", lapsed)))
        for (s in listOf(late, lapsed)) {
            shown("${ReviewPlan.reason(s, today)} · còn nhớ khoảng ${ForgettingCurve.percent(s, today)}%")
        }
    }

    // AC-2
    @Test fun rowsKeepTheGivenReviewOrder() {
        list(listOf(item(3, "mango"), item(1, "apple"), item(2, "cherry")))
        assertTopToBottom("mango", "apple", "cherry")
    }

    // AC-2
    @Test fun everyDueWordCanBeReachedNotOnlyFive() {
        val many = (1..30).map { item(it, "word-$it") }
        list(many)
        for (i in 1..30) shown("word-$i")
        shown("Ôn 30 từ đã chọn")
    }

    // AC-3
    @Test fun allWordsAreTickedOnFirstOpen() {
        list(three)
        ticks(true, true, true)
        shown("Ôn 3 từ đã chọn")
    }

    // AC-3
    @Test fun tappingARowUnticksOnlyThatWordAndTappingAgainTicksIt() {
        list(three)
        tap("banana")
        assertEquals(setOf(2), skipped)
        ticks(true, false, true)
        shown("Đang chọn 2/3 từ")
        assertTopToBottom("apple", "banana", "cherry")

        tap("banana")
        assertEquals(emptySet<Int>(), skipped)
        ticks(true, true, true)
        shown("Đang chọn 3/3 từ")
    }

    // AC-3
    @Test fun tappingTheCheckBoxTogglesThatWord() {
        list(three)
        compose.onAllNodes(isToggleable())[2].performClick()
        compose.waitForIdle()
        assertEquals(setOf(3), skipped)
        ticks(true, true, false)
        shown("Đang chọn 2/3 từ")

        compose.onAllNodes(isToggleable())[2].performClick()
        compose.waitForIdle()
        assertEquals(emptySet<Int>(), skipped)
        ticks(true, true, true)
    }

    // AC-4
    @Test fun unselectAllIsOfferedWhenEveryWordIsTickedAndSelectAllAfterIt() {
        list(three)
        shown("Bỏ chọn tất cả")
        absentExact("Chọn tất cả")

        tap("Bỏ chọn tất cả")
        assertEquals(setOf(1, 2, 3), skipped)
        ticks(false, false, false)
        shown("Đang chọn 0/3 từ")
        shown("Chọn tất cả")
        absentExact("Bỏ chọn tất cả")

        tap("Chọn tất cả")
        assertEquals(emptySet<Int>(), skipped)
        ticks(true, true, true)
        shown("Bỏ chọn tất cả")
    }

    // AC-4
    @Test fun oneUntickedWordTurnsTheButtonIntoSelectAll() {
        list(three, setOf(2))
        shown("Chọn tất cả")
        absentExact("Bỏ chọn tất cả")
        tap("Chọn tất cả")
        assertEquals(emptySet<Int>(), skipped)
        ticks(true, true, true)
    }

    // AC-4, AC-14
    @Test fun skippedWordThatIsNotDueIsNotCountedAndSurvivesUnselectAll() {
        list(three, setOf(99))
        shown("Bỏ chọn tất cả")
        absentExact("Chọn tất cả")
        shown("Ôn 3 từ đã chọn")
        tap("Bỏ chọn tất cả")
        assertEquals(setOf(99, 1, 2, 3), skipped)
        tap("Chọn tất cả")
        assertEquals(setOf(99), skipped)
    }

    // AC-5
    @Test fun bottomButtonCountsTickedWordsAndOpensTheStyleDialog() {
        list(three, setOf(1))
        compose.onNodeWithText("Ôn 2 từ đã chọn").assertIsEnabled().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Chọn cách ôn").assertIsDisplayed()
        for (label in styleLabels) node(label).assertIsDisplayed()
        assertTrue(started.isEmpty())
    }

    // AC-5
    @Test fun closingTheDialogStaysOnTheScreenWithoutStarting() {
        list(three, setOf(1))
        tap("Ôn 2 từ đã chọn")
        node("Đóng").performClick()
        compose.waitForIdle()
        absentExact("Chọn cách ôn")
        compose.onNodeWithText("Ôn 2 từ đã chọn").assertIsDisplayed()
        assertEquals(setOf(1), skipped)
        assertTrue(started.isEmpty())
        assertEquals(0, back)
    }

    // AC-5
    @Test fun eachWayInTheDialogStartsThatWay() {
        list(three)
        for (label in styleLabels) {
            tap("Ôn 3 từ đã chọn")
            node(label).performClick()
            compose.waitForIdle()
            // AC không nói hộp thoại tự đóng sau khi chọn: còn mở thì đóng tay.
            runCatching { compose.onNodeWithText("Đóng").performClick() }
            compose.waitForIdle()
        }
        assertEquals(styles, started)
    }

    // AC-5
    @Test fun oneTickedWordIsEnoughToReview() {
        list(three, setOf(1, 2))
        compose.onNodeWithText("Ôn 1 từ đã chọn").assertIsEnabled()
    }

    // AC-5
    @Test fun bottomButtonIsLockedWhenNothingIsTicked() {
        list(three, setOf(1, 2, 3))
        compose.onNodeWithText("từ đã chọn", substring = true).assertIsNotEnabled()
    }

    // AC-7
    @Test fun noDueWordShowsEmptyStateWithAWayBack() {
        list(emptyList())
        shown("Hôm nay không có thẻ nào đến hạn")
        node("Về Ôn tập").performClick()
        compose.waitForIdle()
        assertEquals(1, back)
    }

    // AC-7
    @Test fun loadingDoesNotClaimThatNothingIsDue() {
        list(null)
        absent("Hôm nay không có thẻ nào đến hạn")
    }

    // AC-7, AC-14
    @Test fun newDueWordAppearsTickedAndUntickedWordStaysUnticked() {
        list(listOf(apple, banana), setOf(2))
        due = listOf(apple, banana, cherry)
        compose.waitForIdle()
        shown("cherry")
        ticks(true, false, true)
        shown("Đang chọn 2/3 từ")
        shown("Ôn 2 từ đã chọn")
    }

    // AC-7, AC-14
    @Test fun untickedWordLeavesTheCountAndComesBackStillUnticked() {
        list(three, setOf(2))
        due = listOf(apple, cherry)
        compose.waitForIdle()
        absent("banana")
        ticks(true, true)
        shown("Ôn 2 từ đã chọn")
        shown("Bỏ chọn tất cả")

        due = three
        compose.waitForIdle()
        shown("banana")
        ticks(true, false, true)
        shown("Đang chọn 2/3 từ")
    }

    // AC-7
    @Test fun screenTurnsEmptyWhenTheLastDueWordGoesAway() {
        list(listOf(apple))
        due = emptyList()
        compose.waitForIdle()
        absent("apple")
        shown("Hôm nay không có thẻ nào đến hạn")
        node("Về Ôn tập").assertIsDisplayed()
    }

    // ---- Thẻ App gợi ý ----

    // AC-1
    @Test fun cardWithDueWordsOffersTheFullList() {
        card(three)
        node("Xem và chọn từ (3)").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(1, listOpened)
        assertTrue(started.isEmpty())
    }

    // AC-1
    @Test fun listButtonCountsAllDueWordsNotOnlyTheFiveShown() {
        card((1..37).map { item(it, "word-$it") })
        node("Xem và chọn từ (37)").assertIsDisplayed()
    }

    // AC-1
    @Test fun cardWithoutDueWordsHasNoListButton() {
        card(emptyList(), weakest = listOf(apple))
        absent("Xem và chọn từ")
        absentExact("Chưa chọn từ nào để ôn")
        node("Chưa đến lúc ôn").assertIsNotEnabled()
    }

    // AC-1, AC-14
    @Test fun skippedWordThatIsNotDueKeepsThePlainCount() {
        card(three, setOf(99))
        node("Xem và chọn từ (3)").assertIsDisplayed()
        absent("3/3")
    }

    // AC-11
    @Test fun untickedWordShowsPickedOverDueAndIsNotListedFirst() {
        card(three, setOf(1))
        node("Xem và chọn từ (2/3)").assertIsEnabled()
        node("banana", substring = true).assertIsDisplayed()
        node("cherry", substring = true).assertIsDisplayed()
        absent("apple")
    }

    // AC-11
    @Test fun firstFiveWordsAreTakenFromTickedWordsOnly() {
        val words = listOf("apple", "banana", "cherry", "mango", "grape", "lemon", "peach")
        card(words.mapIndexed { i, w -> item(i + 1, w) }, setOf(1, 2))
        node("Xem và chọn từ (5/7)").assertIsDisplayed()
        for (w in listOf("cherry", "mango", "grape", "lemon", "peach")) node(w, substring = true).assertIsDisplayed()
        absent("apple")
        absent("banana")
    }

    // AC-11, AC-12
    @Test fun oneTickedWordStillOffersEveryWayToReview() {
        card(three, setOf(1, 2))
        node("Xem và chọn từ (1/3)").assertIsDisplayed()
        absentExact("Chưa chọn từ nào để ôn")
        for (label in styleLabels) {
            node(label).assertIsEnabled().performClick()
            compose.waitForIdle()
        }
        assertEquals(styles, started)
    }

    // AC-12
    @Test fun allUntickedReplacesTheWaysWithALockedButton() {
        card(three, setOf(1, 2, 3))
        node("Chưa chọn từ nào để ôn").assertIsDisplayed().assertIsNotEnabled()
        for (label in styleLabels) absentExact(label)
    }

    // AC-12
    @Test fun allUntickedStillAllowsOpeningTheList() {
        card(three, setOf(1, 2, 3))
        node("Xem và chọn từ (0/3)").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(1, listOpened)
    }
}

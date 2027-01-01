package com.example.studyheros.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyheros.R
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.ui.games.LessonMatchScreen
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Việc 107: các thành phần dùng chung. Không cần mạng hay dữ liệu. */
@RunWith(AndroidJUnit4::class)
class SharedUiTest {
    @get:Rule val rule = createComposeRule()

    private fun assertTouchAtLeast48dp(node: SemanticsNodeInteraction, checkWidth: Boolean = true) {
        val min = with(rule.density) { 48.dp.toPx() } - 0.5f
        // không dùng touchBoundsInRoot: Compose tự nới vùng đó lên 48dp nên nút nhỏ vẫn đạt
        val bounds = node.fetchSemanticsNode().size
        assertTrue("cao ${bounds.height}px < $min", bounds.height >= min)
        if (checkWidth) assertTrue("rộng ${bounds.width}px < $min", bounds.width >= min)
    }

    // ---- AppSegmented ----

    // AC-11
    @Test fun segmentedMarksOnlyTheChosenOption() {
        rule.setContent { StudyHerosTheme { AppSegmented(listOf("Tuần này", "Tuần trước"), 1, {}) } }
        rule.onNodeWithText("Tuần trước").assertIsSelected()
        rule.onNodeWithText("Tuần này").assertIsNotSelected()
    }

    // AC-11
    @Test fun tappingASegmentReportsItsIndexAndMovesSelection() {
        val calls = mutableListOf<Int>()
        var selected by mutableIntStateOf(0)
        rule.setContent {
            StudyHerosTheme { AppSegmented(listOf("Nháp", "Đã xuất bản", "Ẩn"), selected, { calls += it; selected = it }) }
        }
        rule.onNodeWithText("Ẩn").performClick()
        rule.onNodeWithText("Ẩn").assertIsSelected()
        rule.onNodeWithText("Nháp").assertIsNotSelected()
        rule.onNodeWithText("Đã xuất bản").performClick()
        rule.onNodeWithText("Đã xuất bản").assertIsSelected()
        rule.onNodeWithText("Ẩn").assertIsNotSelected()
        rule.runOnIdle { assertEquals(listOf(2, 1), calls) }
    }

    // AC-11, AC-23: bấm mục đang chọn vẫn gọi như nút hai lựa chọn cũ
    @Test fun tappingTheSelectedSegmentStillReportsIt() {
        val calls = mutableListOf<Int>()
        rule.setContent { StudyHerosTheme { AppSegmented(listOf("Đăng nhập", "Đăng ký"), 0, { calls += it }) } }
        rule.onNodeWithText("Đăng nhập").performClick()
        rule.runOnIdle { assertEquals(listOf(0), calls) }
    }

    // AC-11, AC-24
    @Test fun everySegmentHasAtLeast48dpTouchHeight() {
        val options = listOf("Nháp", "Đã xuất bản", "Ẩn")
        rule.setContent { StudyHerosTheme { AppSegmented(options, 0, {}) } }
        for (option in options) assertTouchAtLeast48dp(rule.onNodeWithText(option), checkWidth = false)
    }

    // ---- FunNavBar ----

    // AC-8
    @Test fun navBarShowsLabelsAndMarksTheSelectedTab() {
        rule.setContent {
            StudyHerosTheme {
                FunNavBar(
                    listOf(
                        NavItem("Trang chủ", R.drawable.sym_cottage, false) {},
                        NavItem("Flash card", R.drawable.sym_menu_book, true) {},
                        NavItem("Hồ sơ", R.drawable.sym_work, false) {},
                    ),
                )
            }
        }
        rule.onNodeWithText("Flash card").assertIsSelected()
        rule.onNodeWithText("Trang chủ").assertIsNotSelected()
        rule.onNodeWithText("Hồ sơ").assertIsNotSelected()
    }

    // AC-8
    @Test fun tappingATabCallsOnlyItsOwnAction() {
        val calls = mutableListOf<String>()
        rule.setContent {
            StudyHerosTheme {
                FunNavBar(
                    listOf(
                        NavItem("Trang chủ", R.drawable.sym_cottage, true) { calls += "home" },
                        NavItem("Flash card", R.drawable.sym_menu_book, false) { calls += "cards" },
                        NavItem("Hồ sơ", R.drawable.sym_work, false) { calls += "profile" },
                    ),
                )
            }
        }
        rule.onNodeWithText("Hồ sơ").performClick()
        rule.onNodeWithText("Flash card").performClick()
        rule.runOnIdle { assertEquals(listOf("profile", "cards"), calls) }
    }

    // ---- GradientHeader ----

    // AC-7, AC-24
    @Test fun headerWithBackHasALabelledButtonOfAtLeast48dp() {
        var backs = 0
        rule.setContent { StudyHerosTheme { GradientHeader("Tiêu đề", "Phụ đề", onBack = { backs++ }) } }
        val back = rule.onNodeWithContentDescription("Quay lại")
        back.assertHasClickAction()
        assertTouchAtLeast48dp(back)
        back.performClick()
        rule.runOnIdle { assertEquals(1, backs) }
    }

    // AC-7
    @Test fun headerWithoutBackHasNoBackButton() {
        rule.setContent { StudyHerosTheme { GradientHeader("Tiêu đề", "Phụ đề") } }
        rule.onNodeWithText("Tiêu đề").assertExists()
        rule.onNodeWithContentDescription("Quay lại").assertDoesNotExist()
    }

    // AC-5
    @Test fun headerTurnsStatusBarOnColorWhileShown() {
        var shown by mutableStateOf(true)
        rule.setContent { StudyHerosTheme { if (shown) GradientHeader("Tiêu đề", "Phụ đề") } }
        rule.runOnIdle { assertTrue(StatusBarTone.onColor) }
        rule.runOnIdle { shown = false }
        rule.runOnIdle { assertTrue(!StatusBarTone.onColor) }
    }

    // ---- PrimaryButton, SecondaryButton ----

    private var enabled by mutableStateOf(true)
    private var loading by mutableStateOf(false)
    private var clicks = 0

    private fun setButton(primary: Boolean) {
        rule.setContent {
            StudyHerosTheme {
                Column {
                    if (primary) {
                        PrimaryButton("Đăng nhập", { clicks++ }, Modifier.testTag("button"), enabled = enabled, loading = loading)
                    } else {
                        SecondaryButton("Đăng nhập", { clicks++ }, Modifier.testTag("button"), enabled = enabled, loading = loading)
                    }
                    androidx.compose.foundation.layout.Box(Modifier.size(10.dp).testTag("below"))
                }
            }
        }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    private fun textBounds(): Rect = rule.onNodeWithText("Đăng nhập", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun assertSameRect(expected: Rect, actual: Rect) {
        assertEquals(expected.left, actual.left, 0.5f)
        assertEquals(expected.top, actual.top, 0.5f)
        assertEquals(expected.right, actual.right, 0.5f)
        assertEquals(expected.bottom, actual.bottom, 0.5f)
    }

    private fun checkDisabledKeepsPlace(primary: Boolean) {
        setButton(primary)
        rule.onNodeWithText("Đăng nhập").assertIsEnabled()
        val button = bounds("button")
        val text = textBounds()
        val below = bounds("below")
        rule.runOnIdle { enabled = false }
        rule.onNodeWithText("Đăng nhập").assertIsNotEnabled()
        assertSameRect(button, bounds("button"))
        assertSameRect(text, textBounds())
        assertSameRect(below, bounds("below"))
    }

    private fun checkLoadingKeepsPlaceAndBlocksClicks(primary: Boolean) {
        setButton(primary)
        val button = bounds("button")
        val below = bounds("below")
        rule.runOnIdle { loading = true }
        assertSameRect(button, bounds("button"))
        assertSameRect(below, bounds("below"))
        rule.onNodeWithTag("button").performClick()
        rule.runOnIdle { assertEquals(0, clicks) }
        rule.runOnIdle { loading = false }
        assertSameRect(button, bounds("button"))
        rule.onNodeWithTag("button").performClick()
        rule.runOnIdle { assertEquals(1, clicks) }
    }

    private fun checkSpinner(primary: Boolean) {
        setButton(primary)
        val spinner = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        rule.onNode(spinner, useUnmergedTree = true).assertDoesNotExist()
        rule.runOnIdle { loading = true }
        rule.onNode(spinner, useUnmergedTree = true).assertExists()
    }

    // AC-13
    @Test fun disabledPrimaryButtonKeepsSizeAndPosition() = checkDisabledKeepsPlace(primary = true)

    // AC-13
    @Test fun disabledSecondaryButtonKeepsSizeAndPosition() = checkDisabledKeepsPlace(primary = false)

    // AC-12, AC-13
    @Test fun loadingPrimaryButtonKeepsSizeAndCannotBeTapped() = checkLoadingKeepsPlaceAndBlocksClicks(primary = true)

    // AC-12, AC-13
    @Test fun loadingSecondaryButtonKeepsSizeAndCannotBeTapped() = checkLoadingKeepsPlaceAndBlocksClicks(primary = false)

    // AC-12
    @Test fun loadingPrimaryButtonShowsASpinner() = checkSpinner(primary = true)

    // AC-13
    @Test fun disabledButtonCannotBeTapped() {
        enabled = false
        setButton(primary = true)
        rule.onNodeWithTag("button").performClick()
        rule.runOnIdle { assertEquals(0, clicks) }
    }

    // ---- OnColorStatusBar ----

    // AC-5
    @Test fun statusBarIsOnColorOnlyWhileTheBlockIsShown() {
        var shown by mutableStateOf(false)
        rule.setContent { StudyHerosTheme { if (shown) OnColorStatusBar() } }
        rule.runOnIdle { assertTrue(!StatusBarTone.onColor) }
        rule.runOnIdle { shown = true }
        rule.runOnIdle { assertTrue(StatusBarTone.onColor) }
        rule.runOnIdle { shown = false }
        rule.runOnIdle { assertTrue(!StatusBarTone.onColor) }
    }

    // AC-5
    @Test fun removingOneOfTwoBlocksKeepsStatusBarOnColor() {
        var first by mutableStateOf(true)
        var second by mutableStateOf(false)
        rule.setContent {
            StudyHerosTheme {
                if (first) OnColorStatusBar()
                if (second) OnColorStatusBar()
            }
        }
        rule.runOnIdle { second = true }
        rule.runOnIdle { first = false }
        rule.runOnIdle { assertTrue(StatusBarTone.onColor) }
        rule.runOnIdle { second = false }
        rule.runOnIdle { assertTrue(!StatusBarTone.onColor) }
    }

    // ---- LessonMatchScreen ----

    // AC-16
    @Test fun matchCellsInTheSameRowShareTopAndHeight() {
        val chunks = listOf(
            Chunk("c1", "work", "take a break", "nghỉ", "I take a break."),
            Chunk("c2", "work", "meet a deadline", "hoàn thành công việc đúng hạn đã được giao dù thời gian rất gấp và nhiều việc", "I meet a deadline."),
            Chunk("c3", "work", "work overtime", "làm thêm giờ", "I work overtime."),
        )
        rule.setContent { StudyHerosTheme { LessonMatchScreen(chunks, onBack = {}, onFinish = { _, _ -> }) } }

        fun cells(texts: List<String>) = texts
            .map { rule.onNode(hasClickAction() and hasText(it)).fetchSemanticsNode().boundsInRoot }
            .sortedBy { it.top }

        val left = cells(chunks.map { it.text })
        val right = cells(chunks.map { it.meaning })
        for (i in chunks.indices) {
            assertEquals("hàng $i lệch cạnh trên", left[i].top, right[i].top, 1f)
            assertEquals("hàng $i lệch chiều cao", left[i].height, right[i].height, 1f)
        }
    }
}

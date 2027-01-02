package com.example.studyheros.ui.common

import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.ui.theme.StudyHerosTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReviewRequestTest {
    @get:Rule val compose = createComposeRule()

    private var asked by mutableStateOf(false)
    private var firstShown by mutableStateOf(false)
    private var firstOn by mutableStateOf(false)
    private var secondShown by mutableStateOf(false)
    private var secondOn by mutableStateOf(false)
    private var opened = 0
    private var handled = 0

    @Composable
    private fun Screen() {
        StudyHerosTheme {
            Text("Nội dung đang làm")
            if (firstShown) UnsavedWork(firstOn)
            if (secondShown) UnsavedWork(secondOn)
            ReviewRequest(
                asked = asked,
                onHandled = { handled++; asked = false },
                onOpen = { opened++ },
            )
        }
    }

    private fun start() {
        compose.setContent { Screen() }
        compose.waitForIdle()
    }

    private fun startWithUnsavedWork() {
        firstShown = true
        firstOn = true
        start()
    }

    private fun change(block: () -> Unit) {
        compose.runOnIdle(block)
        compose.waitForIdle()
    }

    private fun tapNotification() = change { asked = true }

    private fun click(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun assertDialog() {
        compose.onNodeWithText("Sang Ôn tập?").assertIsDisplayed()
        compose.onNodeWithText("Phần đang làm dở chưa lưu sẽ mất.").assertIsDisplayed()
        compose.onNodeWithText("Sang Ôn tập").assertIsDisplayed()
        compose.onNodeWithText("Ở lại").assertIsDisplayed()
    }

    private fun assertNoDialog() {
        compose.onNodeWithText("Sang Ôn tập?").assertDoesNotExist()
        compose.onNodeWithText("Ở lại").assertDoesNotExist()
    }

    private fun waitForDialogToClose() {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Sang Ôn tập?").fetchSemanticsNodes().isEmpty()
        }
    }

    /** Chờ cửa sổ hộp thoại nhận focus, để phím và cú chạm không rơi vào Activity phía sau. */
    private fun settleDialogWindow() {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(700)
    }

    private fun pressBack() {
        settleDialogWindow()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    private fun tapOutsideDialog() {
        settleDialogWindow()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val screen = instrumentation.targetContext.resources.displayMetrics
        val x = screen.widthPixels / 2f
        val y = screen.heightPixels * 0.12f
        val down = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            instrumentation.sendPointerSync(event)
            event.recycle()
        }
        compose.waitForIdle()
    }

    // AC-2
    @Test fun nothingHappensWithoutARequest() {
        startWithUnsavedWork()
        assertNoDialog()
        assertEquals(0, opened)
        assertEquals(0, handled)
    }

    // AC-2
    @Test fun withoutUnsavedWorkItOpensOnceWithoutAsking() {
        start()
        tapNotification()
        assertNoDialog()
        assertEquals(1, opened)
        assertEquals(1, handled)
    }

    // AC-9
    @Test fun screenWithNothingToLoseOpensWithoutAsking() {
        firstShown = true
        start()
        tapNotification()
        assertNoDialog()
        assertEquals(1, opened)
        assertEquals(1, handled)
    }

    // AC-2
    @Test fun requestPresentOnTheFirstFrameIsHandled() {
        asked = true
        start()
        assertNoDialog()
        assertEquals(1, opened)
        assertEquals(1, handled)
    }

    // AC-5
    @Test fun requestPresentOnTheFirstFrameWithUnsavedWorkAsks() {
        asked = true
        startWithUnsavedWork()
        assertDialog()
        assertEquals(0, opened)
        assertEquals(1, handled)
    }

    // AC-14
    @Test fun everyNewTapOpensAgain() {
        start()
        tapNotification()
        tapNotification()
        assertEquals(2, opened)
        assertEquals(2, handled)
    }

    // AC-5
    @Test fun unsavedWorkShowsTheDialogAndDoesNotOpenYet() {
        startWithUnsavedWork()
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
        assertEquals(1, handled)
    }

    // AC-6
    @Test fun agreeingOpensOnceAndClosesTheDialog() {
        startWithUnsavedWork()
        tapNotification()
        click("Sang Ôn tập")
        assertNoDialog()
        assertEquals(1, opened)
        assertEquals(1, handled)
    }

    // AC-7
    @Test fun stayingDoesNotOpenAndKeepsTheContent() {
        startWithUnsavedWork()
        tapNotification()
        click("Ở lại")
        assertNoDialog()
        compose.onNodeWithText("Nội dung đang làm").assertIsDisplayed()
        assertEquals(0, opened)
        assertEquals(1, handled)
    }

    // AC-7, AC-14
    @Test fun tappingAgainAfterStayingAsksAgain() {
        startWithUnsavedWork()
        tapNotification()
        click("Ở lại")
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
        assertEquals(2, handled)
    }

    // AC-7
    @Test fun backClosesTheDialogWithoutOpeningAndTheNextTapAsksAgain() {
        startWithUnsavedWork()
        tapNotification()
        assertDialog()
        pressBack()
        waitForDialogToClose()
        compose.onNodeWithText("Nội dung đang làm").assertIsDisplayed()
        assertEquals(0, opened)
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
    }

    // AC-7
    @Test fun tappingOutsideClosesTheDialogWithoutOpening() {
        startWithUnsavedWork()
        tapNotification()
        assertDialog()
        tapOutsideDialog()
        waitForDialogToClose()
        compose.onNodeWithText("Nội dung đang làm").assertIsDisplayed()
        assertEquals(0, opened)
        change { firstOn = false }
        assertNoDialog()
        assertEquals(0, opened)
    }

    // AC-7
    @Test fun cancelledRequestDoesNotOpenWhenTheWorkIsLaterDone() {
        startWithUnsavedWork()
        tapNotification()
        click("Ở lại")
        change { firstOn = false }
        assertNoDialog()
        assertEquals(0, opened)
        change { firstShown = false }
        assertNoDialog()
        assertEquals(0, opened)
    }

    // AC-8
    @Test fun dialogSurvivesRecreationAndAgreeingStillOpensOnce() {
        firstShown = true
        firstOn = true
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Screen() }
        tapNotification()
        assertDialog()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertDialog()
        assertEquals(0, opened)
        click("Sang Ôn tập")
        assertNoDialog()
        assertEquals(1, opened)
    }

    // AC-7, AC-8
    @Test fun dismissedDialogStaysClosedAfterRecreation() {
        firstShown = true
        firstOn = true
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Screen() }
        tapNotification()
        click("Ở lại")
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertNoDialog()
        assertEquals(0, opened)
    }

    // AC-9
    @Test fun noQuestionOnceTheConditionTurnsFalse() {
        startWithUnsavedWork()
        change { firstOn = false }
        tapNotification()
        assertNoDialog()
        assertEquals(1, opened)
    }

    // AC-5
    @Test fun asksOnceTheConditionTurnsTrue() {
        firstShown = true
        start()
        change { firstOn = true }
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
    }

    // AC-9
    @Test fun noQuestionAfterTheScreenWithUnsavedWorkLeaves() {
        startWithUnsavedWork()
        change { firstShown = false }
        tapNotification()
        assertNoDialog()
        assertEquals(1, opened)
    }

    // AC-5
    @Test fun stillAsksWhenTheFirstOfTwoUnsavedWorksLeaves() {
        secondShown = true
        secondOn = true
        startWithUnsavedWork()
        change { firstShown = false }
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
    }

    // AC-5
    @Test fun stillAsksWhenTheSecondOfTwoUnsavedWorksLeaves() {
        secondShown = true
        secondOn = true
        startWithUnsavedWork()
        change { secondShown = false }
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
    }

    // AC-5
    @Test fun aCleanUnsavedWorkDoesNotHideADirtyOne() {
        secondShown = true
        startWithUnsavedWork()
        tapNotification()
        assertDialog()
        assertEquals(0, opened)
    }

    // AC-9
    @Test fun noQuestionAfterBothUnsavedWorksLeave() {
        secondShown = true
        secondOn = true
        startWithUnsavedWork()
        change { firstShown = false; secondShown = false }
        tapNotification()
        assertNoDialog()
        assertEquals(1, opened)
    }
}

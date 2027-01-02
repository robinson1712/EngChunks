package com.example.studyheros.work

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.MainActivity
import com.example.studyheros.domain.ReminderNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

// Không test nào gửi PendingIntent: app không được mở thật.
@RunWith(AndroidJUnit4::class)
class OpenAppTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun mainIntent() = Intent().setComponent(ComponentName(context, MainActivity::class.java))

    // AC-15, AC-16
    @Test fun homeAndReviewAreDifferentPendingIntents() {
        assertNotEquals(OpenApp.home(context), OpenApp.review(context))
    }

    // AC-15
    @Test fun askingForHomeAgainGivesAnEqualPendingIntent() {
        assertEquals(OpenApp.home(context), OpenApp.home(context))
    }

    // AC-15
    @Test fun askingForReviewAgainGivesAnEqualPendingIntent() {
        assertEquals(OpenApp.review(context), OpenApp.review(context))
    }

    // AC-15
    @Test fun creatingReviewLaterDoesNotTurnHomeIntoReview() {
        val home: PendingIntent = OpenApp.home(context)
        val review = OpenApp.review(context)
        assertNotEquals(home, review)
        assertEquals(home, OpenApp.home(context))
    }

    // AC-15
    @Test fun creatingHomeLaterDoesNotTurnReviewIntoHome() {
        val review: PendingIntent = OpenApp.review(context)
        val home = OpenApp.home(context)
        assertNotEquals(review, home)
        assertEquals(review, OpenApp.review(context))
    }

    // AC-1, AC-14
    @Test fun theIntentBehindReviewWantsReview() {
        assertTrue(OpenApp.wantsReview(OpenApp.reviewIntent(context)))
    }

    // AC-13
    @Test fun theSameIntentReplayedFromRecentsDoesNotWantReview() {
        assertFalse(OpenApp.wantsReview(OpenApp.reviewIntent(context).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
    }

    /** Đích của thông báo nhắc học vừa đăng; đăng xong là gỡ. */
    private fun reminderTarget(openReview: Boolean): PendingIntent {
        assumeTrue(NotificationPermission.granted(context))
        val nm = context.getSystemService(NotificationManager::class.java)
        ReminderWorker.notify(context, ReminderNote("Thử", "Thử", openReview))
        try {
            repeat(20) {
                nm.activeNotifications.firstOrNull { it.id == 1 }?.let { return it.notification.contentIntent }
                Thread.sleep(100)
            }
            error("Thông báo nhắc học không hiện")
        } finally {
            SoloNotification.cancel(context, 1)
        }
    }

    // AC-1
    @Test fun reminderWithDueCardsOpensReview() {
        assertEquals(OpenApp.review(context), reminderTarget(openReview = true))
    }

    // AC-16
    @Test fun reminderWithoutDueCardsOnlyOpensTheApp() {
        assertEquals(OpenApp.home(context), reminderTarget(openReview = false))
    }

    // AC-16
    @Test fun noIntentDoesNotWantReview() {
        assertFalse(OpenApp.wantsReview(null))
    }

    // AC-16
    @Test fun emptyIntentDoesNotWantReview() {
        assertFalse(OpenApp.wantsReview(Intent()))
    }

    // AC-16
    @Test fun plainIntentToMainActivityDoesNotWantReview() {
        assertFalse(OpenApp.wantsReview(mainIntent()))
    }

    // AC-12, AC-13
    @Test fun launcherIconIntentDoesNotWantReview() {
        val launcher = mainIntent()
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        assertFalse(OpenApp.wantsReview(launcher))
    }
}

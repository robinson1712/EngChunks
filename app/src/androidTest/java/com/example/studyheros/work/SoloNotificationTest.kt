package com.example.studyheros.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Dùng mã và kênh riêng của test, không đụng thông báo thật của app.
@RunWith(AndroidJUnit4::class)
class SoloNotificationTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val nm = context.getSystemService(NotificationManager::class.java)
    private val ids = mapOf(50 to "test_solo_a", 51 to "test_solo_b")

    @Before fun setUp() {
        assumeTrue(NotificationPermission.granted(context))
        ids.values.forEach { nm.createNotificationChannel(NotificationChannel(it, it, NotificationManager.IMPORTANCE_DEFAULT)) }
    }

    @After fun tearDown() {
        ids.keys.forEach { SoloNotification.cancel(context, it) }
        ids.values.forEach { nm.deleteNotificationChannel(it) }
    }

    private fun mine(): List<StatusBarNotification> = nm.activeNotifications.filter { it.notification.channelId in ids.values }

    private fun show(id: Int) {
        val channel = ids.getValue(id)
        val notice = NotificationCompat.Builder(context, channel).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(channel).setSilent(true)
        SoloNotification.show(context, id, channel, notice, OpenApp.review(context))
    }

    private fun waitFor(count: Int) {
        repeat(30) { if (mine().size == count) return; Thread.sleep(100) }
        assertEquals(count, mine().size)
    }

    // AC-19: hệ thống chờ vài giây mới gộp nên phải đợi rồi mới xem nhóm
    @Test fun twoNotificationsAreNotBundledBySystem() {
        ids.keys.forEach(::show)
        waitFor(4)
        Thread.sleep(6_000)
        mine().forEach { assertTrue("bị gộp vào ${it.groupKey}", it.groupKey.endsWith("g:${it.notification.channelId}")) }
    }

    // AC-19
    @Test fun everyPartOpensTheSamePlace() {
        show(50)
        waitFor(2)
        mine().forEach { assertEquals(OpenApp.review(context), it.notification.contentIntent) }
    }

    // AC-20
    @Test fun cancellingLeavesNothingBehind() {
        show(50)
        waitFor(2)
        SoloNotification.cancel(context, 50)
        waitFor(0)
    }
}

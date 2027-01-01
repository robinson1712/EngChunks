package com.example.studyheros

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.work.ReminderWorker
import com.example.studyheros.ui.AppRoot
import com.example.studyheros.ui.auth.LoginScreen
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.sync.ContentSync
import com.example.studyheros.data.sync.UserSync
import kotlinx.coroutines.launch
import com.example.studyheros.ui.components.OfflineBar
import com.example.studyheros.ui.theme.StudyHerosTheme
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.skyColors
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import com.example.studyheros.ui.components.StatusBarTone

// Activity chính. Thứ tự mở app: AuthRepository.ensureInit -> AppStartup.run (chờ xong) -> đã vào app thì AppRoot, chưa thì LoginScreen.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AuthRepository.ensureInit(this)
        // true khi mở từ thông báo nhắc học (ReminderWorker): AppRoot vào thẳng màn ôn
        val openReview = intent.getBooleanExtra(ReminderWorker.EXTRA_REVIEW, false)
        setContent {
            val dark = Appearance.isDark()
            // icon thanh trạng thái/điều hướng đổi theo chế độ sáng/tối của app, không theo máy
            // khối màu đậm dưới thanh trạng thái thì giờ/pin phải trắng dù app đang sáng
            val onColor = StatusBarTone.onColor
            LaunchedEffect(dark, onColor) {
                fun style(light: Boolean) =
                    if (light) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style(!dark && !onColor), navigationBarStyle = style(!dark))
            }
            StudyHerosTheme(darkTheme = dark) {
                val sky = skyColors(Appearance.palette, dark)
                Surface(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(sky)),
                    color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    // mở database, xoá dữ liệu khách, chép dữ liệu bản cũ, nạp bài học (lần đầu nạp dữ liệu mẫu) trước khi vào app
                    val contentLoaded by AppStartup.ready.collectAsState()
                    LaunchedEffect(Unit) { AppStartup.run(applicationContext) }
                    Column {
                        // có mạng (kể cả lúc mở app) thì tải bài học mới từ máy chủ
                        OfflineBar(onOnline = {
                            AppScope.launch { ContentSync.pull(applicationContext) }
                            UserSync.request(applicationContext, 1_000)
                        })
                        // dải mất mạng đã chừa thanh trạng thái thì màn bên dưới không chừa nữa
                        Box(if (StatusBarTone.offline) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier) {
                            if (!contentLoaded) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            // key theo tài khoản: đổi tài khoản thì dựng lại app với dữ liệu của tài khoản đó
                            else if (AuthRepository.isEntered) key(AuthRepository.account.uid) { AppRoot(startOnReview = openReview) } else LoginScreen()
                        }
                    }
                }
            }
        }
    }
}

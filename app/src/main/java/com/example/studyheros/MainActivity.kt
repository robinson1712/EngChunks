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
import com.example.studyheros.data.AuthRepository
import com.example.studyheros.data.ReminderWorker
import com.example.studyheros.ui.AppRoot
import com.example.studyheros.ui.auth.LoginScreen
import androidx.compose.runtime.key
import com.example.studyheros.ui.components.OfflineBar
import com.example.studyheros.ui.theme.StudyHerosTheme
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.skyColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Appearance.load(this)
        AuthRepository.ensureInit(this)
        ReminderWorker.schedule(this)
        val openReview = intent.getBooleanExtra(ReminderWorker.EXTRA_REVIEW, false)
        setContent {
            val dark = Appearance.isDark()
            // icon thanh trạng thái/điều hướng đổi theo chế độ sáng/tối của app, không theo máy
            LaunchedEffect(dark) {
                val bar = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
            }
            StudyHerosTheme(darkTheme = dark) {
                val sky = skyColors(Appearance.palette, dark)
                Surface(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(sky)),
                    color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    Column {
                        OfflineBar()
                        // key theo tài khoản: đổi tài khoản thì dựng lại app với dữ liệu của tài khoản đó
                        if (AuthRepository.isEntered) key(AuthRepository.account.uid) { AppRoot(startOnReview = openReview) } else LoginScreen()
                    }
                }
            }
        }
    }
}

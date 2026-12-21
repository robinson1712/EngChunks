package com.example.englishstudyapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.englishstudyapp.data.ReminderWorker
import com.example.englishstudyapp.ui.AppRoot
import com.example.englishstudyapp.ui.components.OfflineBar
import com.example.englishstudyapp.ui.theme.EnglishStudyAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Biểu tượng thanh hệ thống luôn tối vì app chỉ có nền sáng.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        ReminderWorker.schedule(this)
        val openReview = intent.getBooleanExtra(ReminderWorker.EXTRA_REVIEW, false)
        setContent {
            EnglishStudyAppTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        OfflineBar()
                        AppRoot(startOnReview = openReview)
                    }
                }
            }
        }
    }
}

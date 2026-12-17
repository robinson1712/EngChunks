package com.example.englishstudyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import com.example.englishstudyapp.data.ReminderWorker
import com.example.englishstudyapp.ui.AppRoot
import com.example.englishstudyapp.ui.components.OfflineBar
import com.example.englishstudyapp.ui.theme.EnglishStudyAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.schedule(this)
        val openReview = intent.getBooleanExtra(ReminderWorker.EXTRA_REVIEW, false)
        setContent {
            EnglishStudyAppTheme {
                Column {
                    OfflineBar()
                    AppRoot(startOnReview = openReview)
                }
            }
        }
    }
}

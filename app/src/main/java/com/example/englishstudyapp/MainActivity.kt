package com.example.englishstudyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.englishstudyapp.data.ReminderWorker
import com.example.englishstudyapp.ui.AppRoot
import com.example.englishstudyapp.ui.components.OfflineBar
import com.example.englishstudyapp.ui.theme.EnglishStudyAppTheme
import com.example.englishstudyapp.ui.theme.Night
import com.example.englishstudyapp.ui.theme.NightTop
import com.example.englishstudyapp.ui.theme.SkyBottom
import com.example.englishstudyapp.ui.theme.SkyTop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.schedule(this)
        val openReview = intent.getBooleanExtra(ReminderWorker.EXTRA_REVIEW, false)
        setContent {
            EnglishStudyAppTheme {
                val sky = if (isSystemInDarkTheme()) listOf(NightTop, Night) else listOf(SkyTop, SkyBottom)
                Surface(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(sky)),
                    color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    Column {
                        OfflineBar()
                        AppRoot(startOnReview = openReview)
                    }
                }
            }
        }
    }
}

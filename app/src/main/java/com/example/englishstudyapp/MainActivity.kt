package com.example.englishstudyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.englishstudyapp.ui.AppRoot
import com.example.englishstudyapp.ui.theme.EnglishStudyAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { EnglishStudyAppTheme { AppRoot() } }
    }
}

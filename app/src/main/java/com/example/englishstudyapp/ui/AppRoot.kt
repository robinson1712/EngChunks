package com.example.englishstudyapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.englishstudyapp.ui.questions.QuestionPickerScreen

sealed interface Screen {
    data object Questions : Screen
}

// shortcut: state-based navigation (no back stack, not saved on process death); move to navigation-compose when screens > ~8.
@Composable
fun AppRoot() {
    var screen by remember { mutableStateOf<Screen>(Screen.Questions) }
    when (screen) {
        Screen.Questions -> QuestionPickerScreen(onContinue = { /* nối sang màn Chọn cụm ở việc #5 */ })
    }
}

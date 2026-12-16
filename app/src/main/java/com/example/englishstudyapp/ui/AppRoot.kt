package com.example.englishstudyapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.ui.chunks.ChunkPickerScreen
import com.example.englishstudyapp.ui.questions.QuestionPickerScreen

sealed interface Screen {
    data object Questions : Screen
    data class Chunks(val questionId: String) : Screen
}

// shortcut: state-based navigation (no back stack, not saved on process death); move to navigation-compose when screens > ~8.
@Composable
fun AppRoot() {
    var screen by remember { mutableStateOf<Screen>(Screen.Questions) }
    BackHandler(enabled = screen !is Screen.Questions) { screen = Screen.Questions }
    when (val s = screen) {
        Screen.Questions -> QuestionPickerScreen(onContinue = { screen = Screen.Chunks(it.id) })
        is Screen.Chunks -> ChunkPickerScreen(
            question = ContentRepository.question(s.questionId)!!,
            onBack = { screen = Screen.Questions },
            onContinue = { /* nối sang trò chơi ở việc #6 */ },
        )
    }
}

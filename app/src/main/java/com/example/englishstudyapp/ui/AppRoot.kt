package com.example.englishstudyapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.ui.chunks.ChunkPickerScreen
import com.example.englishstudyapp.ui.games.MatchGameScreen
import com.example.englishstudyapp.ui.questions.QuestionPickerScreen

sealed interface Screen {
    data object Questions : Screen
    data class Chunks(val questionId: String) : Screen
    data class Match(val questionId: String, val chunkIds: List<String>) : Screen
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
            onContinue = { screen = Screen.Match(s.questionId, it.map { c -> c.id }) },
        )
        is Screen.Match -> MatchGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.Chunks(s.questionId) },
            onFinish = { /* nối sang trò điền từ ở việc #7 */ screen = Screen.Questions },
        )
    }
}

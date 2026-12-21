package com.example.englishstudyapp.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.SettingsStore
import com.example.englishstudyapp.domain.SpeakingLevel
import com.example.englishstudyapp.ui.components.ChoiceCard
import com.example.englishstudyapp.ui.components.GradientHeader

/** Lần đầu mở app: chọn trình độ rồi mục tiêu tuần. */
@Composable
fun OnboardingScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableStateOf(SpeakingLevel.B1) }
    var goal by rememberSaveable { mutableIntStateOf(3) }
    BackHandler(enabled = step > 0) { step = 0 }

    Column(modifier.fillMaxSize()) {
        if (step == 0) GradientHeader("Chào bạn 👋", "Bạn tự trả lời trước, rồi nói tự nhiên hơn từng chút. Trình độ nói của bạn đang ở đâu?")
        else GradientHeader("Mỗi tuần học mấy ngày?", "Chọn mức thoải mái thôi, đổi lại lúc nào cũng được.", onBack = { step = 0 })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step == 0) SpeakingLevel.entries.forEach { ChoiceCard(it.label, it.hint, it == level) { level = it } }
            else listOf(3 to "Nhẹ nhàng", 5 to "Đều đặn", 7 to "Ngày nào cũng học").forEach { (days, hint) ->
                ChoiceCard("$days ngày", hint, days == goal) { goal = days }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            Button(
                onClick = {
                    if (step == 0) step = 1
                    else {
                        SettingsStore(context).apply { this.level = level; weeklyGoal = goal }
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(if (step == 0) "Tiếp tục" else "Bắt đầu học") }
            if (step > 0) TextButton({ step = 0 }, Modifier.fillMaxWidth()) { Text("Quay lại") }
        }
    }
}

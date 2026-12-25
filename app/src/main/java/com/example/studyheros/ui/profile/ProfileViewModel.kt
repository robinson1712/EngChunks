package com.example.studyheros.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.UserStats
import com.example.studyheros.data.UserStatsRepository
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** Hồ sơ: streak, XP và lịch học lấy từ database, tự cập nhật. */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val stats: StateFlow<UserStats?> = UserStatsRepository.observe(app, today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

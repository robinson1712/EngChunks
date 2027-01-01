package com.example.studyheros.ui.lock

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.domain.LockSpot
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.work.LockScreenNotifier
import com.example.studyheros.work.LockWord
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Trang từ vựng trên màn hình khoá: giữ từ riêng, cách chấm giống thông báo và widget. */
// PHỤC VỤ MÀN: trang từ vựng trên màn hình khoá (LockScreenVocabScreen)
// GỌI: LockScreenNotifier (chỗ LockSpot.PAGE) để lấy từ đang hiện, đổi từ, mở nghĩa, chấm
// STATE: word = từ đang hiện; null = chưa chọn được từ
class LockScreenVocabViewModel(app: Application) : AndroidViewModel(app) {
    val word: StateFlow<LockWord?> = LockScreenNotifier.word

    // Gọi khi: LockScreenVocabActivity được tạo hoặc mở lại | Đọc: SettingsStore, bộ từ, lịch ôn | Ghi: từ đang hiện nếu chưa có
    fun load() = viewModelScope.launch {
        Appearance.load(getApplication())
        LockScreenNotifier.refresh(getApplication(), LockSpot.PAGE)
    }

    // Gọi khi: vuốt ngang hoặc nút "Từ khác" | Đọc: bộ từ, lịch ôn | Ghi: SettingsStore (từ đang hiện)
    fun turn(forward: Boolean) = viewModelScope.launch { LockScreenNotifier.turn(getApplication(), forward) }
    // Gọi khi: nút "Hiện nghĩa" | Đọc: SettingsStore | Ghi: SettingsStore (đã mở nghĩa)
    fun reveal(id: Int) = viewModelScope.launch { LockScreenNotifier.reveal(getApplication(), LockSpot.PAGE, id) }
    // Gọi khi: nút "Chưa nhớ" hoặc "Đã nhớ" | Ghi: vocab_progress, progress, day_xp (qua ReviewRepository), rồi đổi từ
    fun answer(id: Int, remembered: Boolean) = viewModelScope.launch { LockScreenNotifier.answer(getApplication(), LockSpot.PAGE, id, remembered) }
}

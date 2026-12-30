package com.example.studyheros.ui.lock

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.work.LockScreenNotifier
import com.example.studyheros.work.LockWord
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Trang từ vựng trên màn hình khoá: cùng một từ và cùng cách chấm với thông báo và widget. */
class LockPageViewModel(app: Application) : AndroidViewModel(app) {
    val word: StateFlow<LockWord?> = LockScreenNotifier.word

    fun load() = viewModelScope.launch {
        Appearance.load(getApplication())
        LockScreenNotifier.refresh(getApplication())
    }

    fun turn(forward: Boolean) = viewModelScope.launch { LockScreenNotifier.turn(getApplication(), forward) }
    fun reveal(id: Int) = viewModelScope.launch { LockScreenNotifier.reveal(getApplication(), id) }
    fun answer(id: Int, remembered: Boolean) = viewModelScope.launch { LockScreenNotifier.answer(getApplication(), id, remembered) }
}

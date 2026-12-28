package com.example.studyheros.ui.deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckStats
import kotlinx.coroutines.flow.StateFlow

data class DeckRow(val deck: Deck, val stats: DeckStats)

/** Danh sách bộ thẻ kèm số liệu; tự cập nhật khi database đổi. */
class DeckListViewModel(app: Application) : AndroidViewModel(app) {
    /** Khách bị xoá dữ liệu khi mở lại app nên màn hình phải báo trước (AC-39). */
    val isGuest: Boolean get() = TODO()

    /** null = đang tải. */
    val state: StateFlow<List<DeckRow>?> get() = TODO()

    /** Tạo bộ rồi gọi [onCreated] với id để mở ngay bộ đó. */
    fun create(name: String, onCreated: (String) -> Unit): Unit = TODO()
}

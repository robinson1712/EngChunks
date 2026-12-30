package com.example.studyheros.ui.deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.DeckRepository
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckStats
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DeckRow(val deck: Deck, val stats: DeckStats)

/** Danh sách bộ thẻ kèm số liệu; tự cập nhật khi database đổi. */
class DeckListViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DeckRepository(app)
    private val today = LocalDate.now(XpStreak.VN)

    /** Khách bị xoá dữ liệu khi mở lại app nên màn hình phải báo trước (AC-39). */
    val isGuest: Boolean get() = AuthRepository.account.isGuest

    /** null = đang tải. */
    val state: StateFlow<List<DeckRow>?> = combine(repo.observeDecks(), repo.observeAllCards()) { decks, cards ->
        decks.map { DeckRow(it, Decks.stats(cards[it.id].orEmpty(), today)) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Tạo bộ rồi gọi [onCreated] với id để mở ngay bộ đó. */
    fun create(name: String, onCreated: (String) -> Unit) {
        // ghi ở phạm vi app để rời màn vẫn lưu; chuyển màn thì chỉ khi màn này còn
        val id = AppScope.async { repo.create(name) }
        viewModelScope.launch { onCreated(id.await()) }
    }
}

package com.example.studyheros.ui.deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckStats
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ImportPreview
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/** [items] đã xếp để hiện danh sách; [cards] để kiểm tra form; [otherDecks] để kiểm tra trùng tên. */
data class DeckUiState(val deck: Deck, val stats: DeckStats, val items: List<ReviewItem>, val cards: List<Flashcard>, val otherDecks: List<Deck>)

/** Một bộ thẻ: danh sách thẻ, thêm/sửa/xoá, đổi tên, nhập danh sách. */
class DeckViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    /** null = đang tải. */
    val state: StateFlow<DeckUiState?> get() = TODO()

    /** true khi bộ không còn (đã xoá ở máy này hoặc máy khác): màn hình quay về danh sách. */
    val gone: StateFlow<Boolean> get() = TODO()

    /** Văn bản đang dán; để ở ViewModel vì có thể dài hơn mức cho phép của saved state. */
    val importText: StateFlow<String> get() = TODO()

    /** Xem trước kết quả nhập của [importText]; tính ở luồng nền. */
    val importPreview: StateFlow<ImportPreview> get() = TODO()

    /** Gọi khi mở màn; gọi lại lúc xoay màn hình thì không làm gì. */
    fun open(deckId: String): Unit = TODO()

    fun rename(name: String): Unit = TODO()

    fun delete(): Unit = TODO()

    /** [cardId] = null: thêm thẻ mới. */
    fun saveCard(cardId: String?, draft: CardDraft): Unit = TODO()

    fun deleteCard(cardId: String): Unit = TODO()

    fun setImportText(text: String): Unit = TODO()

    /** Nhập xong thì xoá văn bản và gọi [onDone] với kết quả thật sự đã ghi. */
    fun import(onDone: (ImportPreview) -> Unit): Unit = TODO()
}

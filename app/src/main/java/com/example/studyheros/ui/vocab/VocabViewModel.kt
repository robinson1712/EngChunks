package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Một bộ từ để hiện và luyện: chủ đề ([icon] = emoji của chủ đề) hoặc bài học tự tạo. */
data class DeckUi(val deck: FlashDeck, val icon: String, val title: String, val words: List<VocabEntry>)

/**
 * Dữ liệu cho phần Flash card: các chủ đề, bài học tự tạo, tiến độ ôn theo lịch lặp lại ngắt quãng
 * và lưu từ vào sổ tay.
 */
class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val progressStore = VocabProgressStore(app)
    private val cards = CardStore(app)
    private val lessons = MyLessonStore(app)

    /** Khách bị xoá dữ liệu mỗi lần mở app nên cần báo trước khi tạo bài. */
    val isGuest: Boolean = !AccountStorage.canSaveHistory(app)

    suspend fun all(): List<VocabEntry> = VocabRepository.all(getApplication())

    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = progressStore.all()

    fun topicDecks(): List<DeckUi> = ContentRepository.topics().map { t ->
        DeckUi(FlashDeck.OfTopic(t.id), t.emoji, t.name, ContentRepository.snapshot.value.topicChunks(t.id).map(VocabEntry::of))
    }

    suspend fun myDecks(): List<DeckUi> = lessons.all().map(::toDeck)

    /** null nếu chủ đề đã bị ẩn hoặc bài học đã xoá. */
    suspend fun deck(deck: FlashDeck): DeckUi? = when (deck) {
        is FlashDeck.OfTopic -> topicDecks().firstOrNull { it.deck == deck }
        is FlashDeck.Mine -> lessons.get(deck.lessonId)?.let(::toDeck)
    }

    suspend fun deckWords(deck: FlashDeck): List<VocabEntry> = deck(deck)?.words.orEmpty()

    suspend fun deleteLesson(id: String) = lessons.delete(id)

    private fun toDeck(l: MyLesson) = DeckUi(FlashDeck.Mine(l.id), "📝", l.title, l.words)

    /** Lấy lại các từ theo [ids] (đúng thứ tự, có thể lặp) để mở lại phiên đang học dở. */
    suspend fun words(ids: List<Int>): List<VocabEntry> {
        val byId = all().associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    /**
     * Ghi kết quả luyện; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. Một bộ từ có thể luyện nhiều lần trong ngày
     * nên trả lời đúng khi chưa đến hạn không đẩy lịch ôn.
     */
    fun review(ids: Collection<Int>, correct: Boolean) {
        AppScope.launch { progressStore.review(ids, correct, today, practice = true) }
    }

    fun isSaved(entry: VocabEntry): Flow<Boolean> = cards.observeHas(Notebook.vocabId(entry))

    /** Lưu hoặc bỏ từ khỏi sổ tay; trả về true nếu giờ đã lưu. */
    suspend fun toggleSaved(entry: VocabEntry): Boolean = cards.toggleVocab(entry, today)
}

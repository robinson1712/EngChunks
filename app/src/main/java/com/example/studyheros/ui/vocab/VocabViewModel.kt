package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.DeckRepository
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.domain.model.Chunk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Một bộ từ để hiện và luyện: chủ đề ([icon] = emoji của chủ đề) hoặc bài học tự tạo. */
data class DeckUi(val deck: FlashDeck, val icon: String, val title: String, val words: List<VocabEntry>)

/** Số cặp mỗi vòng nối từ. */
private const val PAIRS = 5

/** Cụm dùng cho trò nối và gợi ý; mức gợi ý cuối là câu ví dụ, thiếu thì chính mặt trước. */
fun ReviewItem.toChunk() = vocab?.toChunk() ?: Chunk(id, "vocab", text, meaning, card?.example.orEmpty().ifEmpty { text })

/**
 * Dữ liệu cho phần Flash card: các chủ đề, bài học tự tạo, tiến độ ôn theo lịch lặp lại ngắt quãng và lưu từ vào sổ tay.
 * Ba màn học (lật thẻ, nối từ, gõ chữ) dùng chung cho chủ đề, bài học và bộ thẻ, khác nhau ở [StudySource].
 *
 * Màn học chỉ lưu id vào saved state; nội dung giữ ở [loaded] nên xoay màn không đọc lại database, và thẻ bị xoá
 * giữa phiên (đồng bộ) không làm lệch vị trí đang học.
 */
class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val progressStore = VocabProgressStore(app)
    private val cards = CardStore(app)
    private val decks = DeckRepository(app)
    private val reviews = ReviewRepository(app)
    private val lessons = MyLessonStore(app)
    private val loaded = HashMap<String, ReviewItem>()

    /** Khách bị xoá dữ liệu mỗi lần mở app nên cần báo trước khi tạo bài. */
    val isGuest: Boolean = !AccountStorage.canSaveHistory(app)

    suspend fun all(): List<VocabEntry> = withContext(Dispatchers.IO) { VocabRepository.all(getApplication()) }

    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = withContext(Dispatchers.IO) { progressStore.all() }

    fun topicDecks(): List<DeckUi> = ContentRepository.topics().map { t ->
        DeckUi(FlashDeck.OfTopic(t.id), t.emoji, t.name, ContentRepository.snapshot.value.topicChunks(t.id).map(VocabEntry::of))
    }

    suspend fun myDecks(): List<DeckUi> = lessons.all().map(::toDeck)

    /** null nếu chủ đề đã bị ẩn hoặc bài học đã xoá. */
    suspend fun deck(deck: FlashDeck): DeckUi? = when (deck) {
        is FlashDeck.OfTopic -> topicDecks().firstOrNull { it.deck == deck }
        is FlashDeck.Mine -> lessons.get(deck.lessonId)?.let(::toDeck)
    }

    suspend fun deleteLesson(id: String) = lessons.delete(id)

    private fun toDeck(l: MyLesson) = DeckUi(FlashDeck.Mine(l.id), "📝", l.title, l.words)

    /** Các mục của một phiên mới. */
    suspend fun session(source: StudySource): List<ReviewItem> = when (source) {
        is StudySource.Deck -> Decks.session(decks.cards(source.id), today)
        is StudySource.Vocab -> deck(source.deck)?.words.orEmpty().shuffled().map(::item)
    }.also(::keep)

    /** Các vòng nối từ của một phiên mới. */
    suspend fun rounds(source: StudySource): List<List<ReviewItem>> {
        val items = session(source)
        return if (source is StudySource.Deck) Vocab.rounds(items, PAIRS) { Decks.key(it.meaning) } else Vocab.rounds(items, PAIRS) { it.meaning }
    }

    /**
     * Lấy lại các mục của phiên đang học theo [ids] (đúng thứ tự, có thể lặp). Chỉ đọc database khi tiến trình vừa bị
     * kill; mục không còn thì bị bỏ nên màn hình phải chỉnh vị trí theo số mục còn lại.
     */
    suspend fun items(source: StudySource, ids: List<String>): List<ReviewItem> {
        if (!ids.all { it in loaded }) keep(
            when (source) {
                is StudySource.Deck -> decks.cards(source.id).map { ReviewItem(it, null, it.schedule.takeUnless { s -> s.isNew }) }
                is StudySource.Vocab -> all().map(::item)
            },
        )
        return ids.mapNotNull { loaded[it] }
    }

    /** Với mỗi mục: các từ/thẻ khác cùng nghĩa, gõ mặt trước của chúng cũng đúng. Thẻ bộ xét cả bộ, không chỉ phiên. */
    suspend fun sameMeaning(source: StudySource, items: List<ReviewItem>): Map<String, List<VocabEntry>> = when (source) {
        is StudySource.Deck -> {
            val byMeaning = decks.cards(source.id).groupBy { Decks.key(it.meaning) }
            items.associate { i ->
                i.id to byMeaning[Decks.key(i.meaning)].orEmpty().filter { it.id != i.id }.map { VocabEntry(0, it.text, it.meaning) }
            }
        }
        is StudySource.Vocab -> {
            val byMeaning = all().groupBy { it.meaning }
            items.associate { i -> i.id to byMeaning[i.meaning].orEmpty().filter { it.id.toString() != i.id } }
        }
    }

    /**
     * Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. Một bộ từ có thể luyện nhiều lần trong ngày nên trả lời
     * đúng khi chưa đến hạn không đẩy lịch ôn.
     */
    fun review(items: List<ReviewItem>, correct: Boolean) {
        val words = items.mapNotNull { it.vocab?.id }
        if (words.isNotEmpty()) AppScope.launch { progressStore.review(words, correct, today, practice = true) }
        val deckItems = items.filter { it.card != null }
        // UNDISPATCHED: xếp hàng vào khoá ngay theo thứ tự bấm, để "chưa nhớ" rồi "nhớ" không bị ghi đảo nhau
        if (deckItems.isNotEmpty()) AppScope.launch(start = CoroutineStart.UNDISPATCHED) {
            answerLock.withLock { deckItems.forEach { reviews.answer(it, correct, today) } }
        }
    }

    fun isSaved(entry: VocabEntry): Flow<Boolean> = cards.observeHas(Notebook.vocabId(entry))

    /** Lưu hoặc bỏ từ khỏi sổ tay; trả về true nếu giờ đã lưu. */
    suspend fun toggleSaved(entry: VocabEntry): Boolean = cards.toggleVocab(entry, today)

    private fun item(e: VocabEntry) = ReviewItem(null, e, null)

    private fun keep(items: List<ReviewItem>) = items.forEach { loaded[it.id] = it }

    private companion object {
        /** Dùng chung cho mọi màn: rời màn rồi mở lại ngay vẫn giữ thứ tự ghi. */
        val answerLock = Mutex()
    }
}

package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.repository.DeckRepository
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.StudyMode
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

/** Số từ của một phiên học nhanh (không theo bài). */
const val VOCAB_SESSION_SIZE = 10

/** Số cặp mỗi vòng nối từ. */
private const val PAIRS = 5

/** Cụm dùng cho trò nối và gợi ý; mức gợi ý cuối là câu ví dụ (thẻ bộ) hoặc phiên âm (từ vựng), thiếu thì chính mặt trước. */
fun ReviewItem.toChunk() = Chunk(id, "vocab", text, meaning, (card?.example ?: vocab?.ipa).orEmpty().ifEmpty { text })

/**
 * Dữ liệu cho các màn từ vựng: danh sách từ (assets/vocab.tsv trong database), bài học ~20 từ,
 * tiến độ ôn theo lịch lặp lại ngắt quãng và lưu từ vào sổ tay. Ba màn học (flashcard, nối từ, gõ chữ) dùng chung cho
 * từ có sẵn và bộ thẻ tự tạo, khác nhau ở [StudySource].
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
    private val loaded = HashMap<String, ReviewItem>()

    suspend fun all(): List<VocabEntry> = withContext(Dispatchers.IO) { VocabRepository.all(getApplication()) }

    suspend fun lessons(): List<List<VocabEntry>> = withContext(Dispatchers.IO) { VocabRepository.lessons(getApplication()) }

    suspend fun lesson(index: Int): List<VocabEntry> = lessons()[index]

    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = withContext(Dispatchers.IO) { progressStore.all() }

    /** Các mục của một phiên mới. */
    suspend fun session(source: StudySource, mode: StudyMode): List<ReviewItem> = when (source) {
        is StudySource.Deck -> Decks.session(decks.cards(source.id), today)
        // học nhanh ưu tiên từ đến hạn ôn rồi từ mới
        is StudySource.Vocab -> (source.lesson?.let { lesson(it) }
            ?: Vocab.pick(all(), progress(), today, VOCAB_SESSION_SIZE, distinctMeanings = mode == StudyMode.MATCH))
            .map(::item)
    }.also(::keep)

    /** Các vòng nối từ của một phiên mới. */
    suspend fun rounds(source: StudySource): List<List<ReviewItem>> {
        val items = session(source, StudyMode.MATCH)
        return when {
            source is StudySource.Deck -> Vocab.rounds(items, PAIRS) { Decks.key(it.meaning) }
            (source as StudySource.Vocab).lesson != null -> Vocab.rounds(items, PAIRS) { it.meaning }
            else -> items.chunked(PAIRS)
        }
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
                i.id to byMeaning[Decks.key(i.meaning)].orEmpty().filter { it.id != i.id }.map { VocabEntry(0, it.text, "", "", it.meaning) }
            }
        }
        is StudySource.Vocab -> {
            val byMeaning = all().groupBy { it.meaning }
            items.associate { i -> i.id to byMeaning[i.meaning].orEmpty().filter { it.id.toString() != i.id } }
        }
    }

    /** Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. */
    fun review(items: List<ReviewItem>, correct: Boolean) {
        val words = items.mapNotNull { it.vocab?.id }
        if (words.isNotEmpty()) AppScope.launch { progressStore.review(words, correct, today) }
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

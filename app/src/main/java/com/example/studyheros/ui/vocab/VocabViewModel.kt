package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.repository.CardStudyRepository
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Một bộ từ để hiện và luyện: chủ đề ([icon] = emoji của chủ đề) hoặc bài học tự tạo. */
data class DeckUi(val deck: FlashDeck, val icon: String, val title: String, val words: List<VocabEntry>)

/** Số cặp mỗi vòng nối từ. */
private const val PAIRS = 5

/**
 * Dữ liệu cho phần Flash card: các chủ đề, bài học tự tạo, tiến độ ôn theo lịch lặp lại ngắt quãng và lưu từ vào sổ tay.
 *
 * Màn học chỉ lưu id vào saved state; nội dung giữ ở [loaded] nên xoay màn không đọc lại database, và từ bị gỡ
 * giữa phiên (đồng bộ) không làm lệch vị trí đang học.
 */
class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val progressStore = VocabProgressStore(app)
    private val cards = CardStore(app)
    private val lessons = MyLessonStore(app)
    private val loaded = HashMap<Int, VocabEntry>()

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
        is FlashDeck.Cards -> DeckUi(deck, "📒", CardStudy.TITLE, CardStudy.entries(deck.ids, cards.all()))
    }

    suspend fun deleteLesson(id: String) = lessons.delete(id)

    private fun toDeck(l: MyLesson) = DeckUi(FlashDeck.Mine(l.id), "📝", l.title, l.words)

    /** Các từ của một phiên mới. */
    suspend fun session(deck: FlashDeck): List<VocabEntry> = deck(deck)?.words.orEmpty().shuffled().also(::keep)

    /** Các vòng nối từ của một phiên mới. Thẻ Sổ tay chỉ 4–6 từ nên nằm hết trong một vòng, kể cả từ trùng nghĩa. */
    suspend fun rounds(deck: FlashDeck): List<List<VocabEntry>> =
        if (deck is FlashDeck.Cards) listOf(session(deck)).filter { it.isNotEmpty() } else Vocab.rounds(session(deck), PAIRS)

    /**
     * Lấy lại các từ của phiên đang học theo [ids] (đúng thứ tự, có thể lặp). Chỉ đọc database khi tiến trình vừa bị
     * kill; từ không còn thì bị bỏ nên màn hình phải chỉnh vị trí theo số từ còn lại.
     */
    suspend fun words(deck: FlashDeck, ids: List<Int>): List<VocabEntry> {
        // id của thẻ Sổ tay là vị trí trong lựa chọn nên phải nạp lại từ đúng lựa chọn đó
        if (!ids.all { it in loaded }) keep(if (deck is FlashDeck.Cards) deck(deck)?.words.orEmpty() else all())
        return ids.mapNotNull { loaded[it] }
    }

    /** Với mỗi từ: các từ khác cùng nghĩa, gõ chúng cũng đúng. */
    suspend fun sameMeaning(deck: FlashDeck, words: List<VocabEntry>): Map<Int, List<VocabEntry>> {
        if (deck is FlashDeck.Cards) {
            val saved = cards.all()
            return CardStudy.sameMeaning(words, all() + CardStudy.entries(saved.map { it.id }, saved))
        }
        val byMeaning = all().groupBy { it.meaning }
        return words.associate { w -> w.id to byMeaning[w.meaning].orEmpty().filter { it.id != w.id } }
    }

    /**
     * Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. Một bộ từ có thể luyện nhiều lần trong ngày nên trả lời
     * đúng khi chưa đến hạn không đẩy lịch ôn, và từ đã sai hôm nay thì vẫn ở lại Ôn tập (xem [SpacedRepetition.drill]).
     */
    // Gọi khi (Nối từ): nối sai (onMistake) hoặc xong vòng (onFinish)
    // Ghi: thẻ sổ tay -> CardStudyRepository (bảng cards); từ vựng -> VocabProgressStore (bảng vocab_progress)
    fun review(words: List<VocabEntry>, recall: Recall) {
        val (fromCards, rest) = words.partition { it.cardId != null }
        AppScope.launch {
            if (fromCards.isNotEmpty()) CardStudyRepository(getApplication()).review(fromCards.mapNotNull { it.cardId }, recall, today)
            if (rest.isNotEmpty()) progressStore.review(rest.map { it.id }, recall, today, drill = true)
        }
    }

    /** Giữ streak khi mới nối đúng vài cặp thẻ Sổ tay: lịch thẻ chỉ ghi lúc xong vòng hoặc nối sai. */
    // Gọi khi (Nối từ với thẻ sổ tay): nối đúng cặp đầu tiên | Ghi: ngày học để giữ streak (bảng progress, day_xp); khách không ghi
    fun markStudied() {
        AppScope.launch { ProgressStore(getApplication()).record(0, today) }
    }

    fun isSaved(entry: VocabEntry): Flow<Boolean> = cards.observeHas(Notebook.vocabId(entry))

    /** Lưu hoặc bỏ từ khỏi sổ tay; trả về true nếu giờ đã lưu. */
    suspend fun toggleSaved(entry: VocabEntry): Boolean = cards.toggleVocab(entry, today)

    private fun keep(words: List<VocabEntry>) = words.forEach { loaded[it.id] = it }
}

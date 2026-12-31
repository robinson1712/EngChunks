package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.WordPick
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Một chủ đề ở màn Ôn theo chủ đề; [words] là từ của mọi bài trong chủ đề. */
data class TopicUi(val id: String, val icon: String, val title: String, val lessons: Int, val words: List<VocabEntry>)

/** Một bộ từ để hiện và luyện: bài trong chủ đề ([number] = số thứ tự từ 1) hoặc bài học tự tạo ([number] = null). */
data class DeckUi(val deck: FlashDeck, val icon: String, val title: String, val words: List<VocabEntry>, val number: Int? = null)

/** Số cặp mỗi vòng nối từ. */
private const val PAIRS = 5

/**
 * Dữ liệu cho phần Flash card: các chủ đề, bài học tự tạo, tiến độ ôn theo lịch lặp lại ngắt quãng.
 *
 * Màn học chỉ lưu id vào saved state; nội dung giữ ở [loaded] nên xoay màn không đọc lại database, và từ bị gỡ
 * giữa phiên (đồng bộ) không làm lệch vị trí đang học.
 */
class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val schedules = ScheduleStore(app)
    private val lessons = MyLessonStore(app)
    private val loaded = HashMap<Int, VocabEntry>()

    /** Khách bị xoá dữ liệu mỗi lần mở app nên cần báo trước khi tạo bài. */
    val isGuest: Boolean = !AccountStorage.canSaveHistory(app)

    suspend fun all(): List<VocabEntry> = withContext(Dispatchers.IO) { VocabRepository.all(getApplication()) }

    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = withContext(Dispatchers.IO) { schedules.all() }

    /** Các chủ đề người học thấy. */
    fun topics(): List<TopicUi> {
        val content = ContentRepository.snapshot.value
        return content.topics.map { t ->
            TopicUi(t.id, t.emoji, t.name, content.questions(t.id).size, content.topicChunks(t.id).map(VocabEntry::of))
        }
    }

    /** Các bài đang xuất bản của chủ đề, theo thứ tự ở Trang chủ; rỗng nếu chủ đề đã ẩn. */
    fun lessonDecks(topicId: String): List<DeckUi> {
        val content = ContentRepository.snapshot.value
        return content.questions(topicId).mapIndexed { i, q ->
            DeckUi(FlashDeck.OfLesson(q.id), "${i + 1}", q.text, content.chunks(q).map(VocabEntry::of), number = i + 1)
        }
    }

    suspend fun myDecks(): List<DeckUi> = lessons.all().map(::toDeck)

    /** null nếu bài đã bị ẩn hoặc đã xoá. */
    suspend fun deck(deck: FlashDeck): DeckUi? = when (deck) {
        is FlashDeck.OfLesson -> ContentRepository.snapshot.value.question(deck.questionId)
            ?.let { q -> lessonDecks(q.topicId).firstOrNull { it.deck == deck } }
        is FlashDeck.Mine -> lessons.get(deck.lessonId)?.let(::toDeck)
    }

    suspend fun deleteLesson(id: String) = lessons.delete(id)

    private fun toDeck(l: MyLesson) = DeckUi(FlashDeck.Mine(l.id), "📝", l.title, l.words)

    /** Các từ của một phiên mới; [skipped] = id các từ của bài mà người học bỏ tick (xem [WordPick]). */
    suspend fun session(deck: FlashDeck, skipped: Set<Int>): List<VocabEntry> =
        WordPick.picked(deck(deck)?.words.orEmpty(), skipped).shuffled().also(::keep)

    /** Các vòng nối từ của một phiên mới. */
    suspend fun rounds(deck: FlashDeck, skipped: Set<Int>): List<List<VocabEntry>> = Vocab.rounds(session(deck, skipped), PAIRS)

    /**
     * Lấy lại các từ của phiên đang học theo [ids] (đúng thứ tự, có thể lặp). Chỉ đọc database khi tiến trình vừa bị
     * kill; từ không còn thì bị bỏ nên màn hình phải chỉnh vị trí theo số từ còn lại.
     */
    suspend fun words(ids: List<Int>): List<VocabEntry> {
        if (!ids.all { it in loaded }) keep(all())
        return ids.mapNotNull { loaded[it] }
    }

    /** Với mỗi từ: các từ khác cùng nghĩa, gõ chúng cũng đúng. */
    suspend fun sameMeaning(words: List<VocabEntry>): Map<Int, List<VocabEntry>> {
        val byMeaning = all().groupBy { it.meaning }
        return words.associate { w -> w.id to byMeaning[w.meaning].orEmpty().filter { it.id != w.id } }
    }

    /**
     * Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. Một bộ từ có thể luyện nhiều lần trong ngày nên từ đã sai
     * hôm nay thì vẫn ở lại Ôn tập (xem [SpacedRepetition.drill]).
     */
    fun review(words: List<VocabEntry>, recall: Recall) {
        if (words.isEmpty()) return
        AppScope.launch {
            schedules.answer(words.associate { it.id to recall }, today, drill = true)
            ProgressStore(getApplication()).record(0, today)
        }
    }

    private fun keep(words: List<VocabEntry>) = words.forEach { loaded[it.id] = it }
}

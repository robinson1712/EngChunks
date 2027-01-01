package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage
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
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.MyLessonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** Một chủ đề ở màn Ôn theo chủ đề; [words] là từ của mọi bài trong chủ đề. */
data class TopicUi(val id: String, val icon: String, val title: String, val lessons: Int, val words: List<VocabEntry>)

/** Một bộ từ để hiện và luyện: bài trong chủ đề ([number] = số thứ tự từ 1) hoặc bài học tự tạo ([number] = null). */
data class DeckUi(val deck: FlashDeck, val icon: String, val title: String, val words: List<VocabEntry>, val number: Int? = null)

/** Nội dung màn Bài học của bạn; [progress] = lịch ôn theo id từ. */
data class MyDecksUi(val decks: List<DeckUi>, val progress: Map<Int, SpacedRepetition.Schedule>)

/** Số cặp mỗi vòng nối từ. */
private const val PAIRS = 5

/**
 * Dữ liệu cho phần Flash card: các chủ đề, bài học tự tạo, tiến độ ôn theo lịch lặp lại ngắt quãng.
 *
 * Màn học chỉ lưu id vào saved state; nội dung giữ ở [loaded] nên xoay màn không đọc lại database, và từ bị gỡ
 * giữa phiên (đồng bộ) không làm lệch vị trí đang học.
 */
// PHỤC VỤ MÀN: FlashCardHomeScreen, FlashCardTopicsScreen, FlashCardLessonsScreen, MyLessonsScreen, FlashCardWordListScreen,
//              FlashCardFlipScreen, FlashCardTypingScreen, FlashCardMatchScreen
// GỌI: ContentRepository, VocabRepository, MyLessonRepository để lấy từ; ScheduleStore để đọc và ghi lịch ôn; ProgressStore ghi streak
// STATE: myDecks = các bài tự tạo và lịch ôn (null = đang tải); còn lại mỗi màn gọi hàm rồi tự giữ kết quả
class FlashCardViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val schedules = ScheduleStore(app)
    private val lessons = MyLessonRepository(app)
    private val loaded = HashMap<Int, VocabEntry>()

    /** Khách bị xoá dữ liệu mỗi lần mở app nên cần báo trước khi tạo bài. */
    val isGuest: Boolean = !AccountStorage.canSaveHistory(app)

    // Gọi khi: mở màn Flash card, tìm từ cùng nghĩa, nạp lại phiên | Đọc: cụm chủ đề và bài tự tạo
    suspend fun all(): List<VocabEntry> = withContext(Dispatchers.IO) { VocabRepository.all(getApplication()) }

    // Gọi khi: mở màn Flash card và các màn danh sách | Đọc: bảng vocab_progress
    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = withContext(Dispatchers.IO) { schedules.all() }

    /** Các chủ đề người học thấy. */
    // Gọi khi: mở "Ôn theo chủ đề" hoặc danh sách bài | Đọc: nội dung đang có trong ContentRepository
    fun topics(): List<TopicUi> {
        val content = ContentRepository.snapshot.value
        return content.topics.map { t ->
            TopicUi(t.id, t.emoji, t.name, content.questions(t.id).size, content.topicChunks(t.id).map(VocabEntry::of))
        }
    }

    /** Các bài đang xuất bản của chủ đề, theo thứ tự ở Trang chủ; rỗng nếu chủ đề đã ẩn. */
    // Gọi khi: mở một chủ đề | Đọc: nội dung đang có trong ContentRepository
    fun lessonDecks(topicId: String): List<DeckUi> {
        val content = ContentRepository.snapshot.value
        return content.questions(topicId).mapIndexed { i, q ->
            DeckUi(FlashDeck.OfLesson(q.id), "${i + 1}", q.text, content.chunks(q).map(VocabEntry::of), number = i + 1)
        }
    }

    /** Các bài tự tạo và lịch ôn, tự đổi khi bài đổi (kể cả do máy khác) hoặc lịch ôn vừa đồng bộ về. null = đang tải. */
    // Gọi khi: mở "Bài học của bạn" | Đọc: Firestore users/{uid}/lessons và bài chờ (khách thì đọc bộ nhớ), bảng vocab_progress
    // lazy: các màn Flash card khác cũng dùng ViewModel này mà không cần nghe bài
    val myDecks: StateFlow<MyDecksUi?> by lazy {
        combine(lessons.observe().filterNotNull(), schedules.observe()) { all, progress -> MyDecksUi(all.map(::toDeck), progress) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    /** null nếu bài đã bị ẩn hoặc đã xoá. */
    // Gọi khi: mở màn một bộ từ, đóng hộp thoại "Ôn luyện toàn diện", bắt đầu phiên luyện | Đọc: nội dung chủ đề hoặc bài tự tạo
    suspend fun deck(deck: FlashDeck): DeckUi? = when (deck) {
        is FlashDeck.OfLesson -> ContentRepository.snapshot.value.question(deck.questionId)
            ?.let { q -> lessonDecks(q.topicId).firstOrNull { it.deck == deck } }
        is FlashDeck.Mine -> lessons.get(deck.lessonId)?.let(::toDeck)
    }

    // Gọi khi: bấm "Xoá" trong hộp thoại "Xoá bài học?" | Ghi: MyLessonRepository.delete
    suspend fun deleteLesson(id: String) = lessons.delete(id)

    private fun toDeck(l: MyLesson) = DeckUi(FlashDeck.Mine(l.id), "📝", l.title, l.words)

    /** Các từ của một phiên mới; [skipped] = id các từ của bài mà người học bỏ tick (xem [WordPick]). */
    // Gọi khi: mở màn "Gõ chữ" hoặc "Lật thẻ" (Nối từ gọi qua rounds) | Trả: từ đã tick, xáo thứ tự
    suspend fun session(deck: FlashDeck, skipped: Set<Int>): List<VocabEntry> =
        WordPick.picked(deck(deck)?.words.orEmpty(), skipped).shuffled().also(::keep)

    /** Các vòng nối từ của một phiên mới. */
    // Gọi khi: mở màn "Nối từ" | Trả: các vòng nối, mỗi vòng tối đa PAIRS cặp
    suspend fun rounds(deck: FlashDeck, skipped: Set<Int>): List<List<VocabEntry>> = Vocab.rounds(session(deck, skipped), PAIRS)

    /**
     * Lấy lại các từ của phiên đang học theo [ids] (đúng thứ tự, có thể lặp). Chỉ đọc database khi tiến trình vừa bị
     * kill; từ không còn thì bị bỏ nên màn hình phải chỉnh vị trí theo số từ còn lại.
     */
    // Gọi khi: ba màn luyện được dựng lại (xoay màn hình) | Đọc: bộ nhớ loaded, thiếu mới đọc lại database
    suspend fun words(ids: List<Int>): List<VocabEntry> {
        if (!ids.all { it in loaded }) keep(all())
        return ids.mapNotNull { loaded[it] }
    }

    /** Với mỗi từ: các từ khác cùng nghĩa, gõ chúng cũng đúng. */
    // Gọi khi: mở màn "Gõ chữ" | Đọc: mọi từ, để chấp nhận cả từ khác cùng nghĩa
    suspend fun sameMeaning(words: List<VocabEntry>): Map<Int, List<VocabEntry>> {
        val byMeaning = all().groupBy { it.meaning }
        return words.associate { w -> w.id to byMeaning[w.meaning].orEmpty().filter { it.id != w.id } }
    }

    /**
     * Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. Một bộ từ có thể luyện nhiều lần trong ngày nên từ đã sai
     * hôm nay thì vẫn ở lại Ôn tập (xem [SpacedRepetition.drill]).
     */
    // Gọi khi: chấm thẻ (Lật thẻ), "Kiểm tra" hoặc "Hiện đáp án" (Gõ chữ), nối sai hoặc xong vòng (Nối từ)
    // Ghi: lịch ôn (bảng vocab_progress); streak hôm nay (progress, day_xp), khách thì không ghi streak
    fun review(words: List<VocabEntry>, recall: Recall) {
        if (words.isEmpty()) return
        AppScope.launch {
            schedules.answer(words.associate { it.id to recall }, today, drill = true)
            ProgressStore(getApplication()).record(0, today)
        }
    }

    private fun keep(words: List<VocabEntry>) = words.forEach { loaded[it.id] = it }
}

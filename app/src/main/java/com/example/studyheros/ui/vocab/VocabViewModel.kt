package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Số từ của một phiên học nhanh (không theo bài). */
const val VOCAB_SESSION_SIZE = 10

/**
 * Dữ liệu cho các màn từ vựng: danh sách từ (assets/vocab.tsv trong database), bài học ~20 từ,
 * tiến độ ôn theo lịch lặp lại ngắt quãng và lưu từ vào sổ tay.
 */
class VocabViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val progressStore = VocabProgressStore(app)
    private val cards = CardStore(app)

    suspend fun all(): List<VocabEntry> = withContext(Dispatchers.IO) { VocabRepository.all(getApplication()) }

    suspend fun lessons(): List<List<VocabEntry>> = withContext(Dispatchers.IO) { VocabRepository.lessons(getApplication()) }

    suspend fun lesson(index: Int): List<VocabEntry> = lessons()[index]

    suspend fun progress(): Map<Int, SpacedRepetition.Schedule> = withContext(Dispatchers.IO) { progressStore.all() }

    /** Từ cho một phiên học nhanh: ưu tiên từ đến hạn ôn rồi từ mới. */
    suspend fun pick(distinctMeanings: Boolean = false): List<VocabEntry> =
        Vocab.pick(all(), progress(), today, VOCAB_SESSION_SIZE, distinctMeanings = distinctMeanings)

    /** Từ của bài [lesson], hoặc một phiên học nhanh khi [lesson] = null. */
    suspend fun sessionWords(lesson: Int?): List<VocabEntry> = if (lesson != null) lesson(lesson) else pick()

    /** Lấy lại các từ theo [ids] (đúng thứ tự, có thể lặp) để mở lại phiên đang học dở. */
    suspend fun words(ids: List<Int>): List<VocabEntry> {
        val byId = all().associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    /** Ghi kết quả ôn; chạy ở phạm vi app để rời màn ngay vẫn kịp lưu. */
    fun review(ids: Collection<Int>, correct: Boolean) {
        AppScope.launch { progressStore.review(ids, correct, today) }
    }

    fun isSaved(entry: VocabEntry): Flow<Boolean> = cards.observeHas(Notebook.vocabId(entry))

    /** Lưu hoặc bỏ từ khỏi sổ tay; trả về true nếu giờ đã lưu. */
    suspend fun toggleSaved(entry: VocabEntry): Boolean = cards.toggleVocab(entry, today)
}

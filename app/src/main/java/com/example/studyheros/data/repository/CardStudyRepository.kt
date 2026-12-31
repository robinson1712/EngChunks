package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.model.Chunk
import java.time.LocalDate

/**
 * Học thẻ trong Sổ tay ([com.example.studyheros.domain.CardStudy]): lấy nội dung thẻ để chơi và ghi kết quả vào lịch của chính thẻ.
 * Không đụng tới tiến độ từ vựng của Flash card.
 */
// AI GỌI: VocabViewModel, LessonViewModel, NotebookViewModel, FullPracticeDialog
// ĐỌC/GHI: CardStore (bảng cards), ProgressStore (bảng progress, day_xp), MyLessonStore (đọc bài tự tạo)
// LUẬT DÙNG (domain): CardStudy (đổi thẻ thành cụm để chơi); lịch ôn do CardStore tính bằng SpacedRepetition
class CardStudyRepository(private val context: Context) {
    private val cards = CardStore(context)

    /** Các thẻ [ids] dưới dạng cụm, theo thứ tự [ids]; bỏ thẻ không còn. Cụm gốc tra trong nội dung bài học và bài tự tạo. */
    suspend fun chunks(ids: List<String>): List<Chunk> {
        ContentRepository.load(context) // mở lại app giữa lượt học thì nội dung có thể chưa được nạp
        val own = MyLessonStore(context).words().associate { Notebook.vocabId(it) to it.toChunk() }
        val taught = ContentRepository.snapshot.value.flashcardChunks().associateBy { Notebook.vocabId(VocabEntry.of(it)) }
        val byId = cards.all().associateBy { it.id }
        return ids.mapNotNull { id -> byId[id]?.let { CardStudy.chunk(it, taught[id] ?: own[id]) } }
    }

    /** Ghi kết quả học các thẻ [ids] theo luật luyện ([com.example.studyheros.domain.SpacedRepetition.drill]), giữ streak và cộng [xp]; thẻ đã xoá thì bỏ qua. */
    suspend fun review(ids: Collection<String>, recall: Recall, today: LocalDate, xp: Int = 0) {
        ids.forEach { cards.review(it, recall, today, again = true) }
        ProgressStore(context).record(xp, today)
    }

    /** Lưu câu Gemini viết, khoá là id thẻ (xem [CardStore.addExample]). */
    suspend fun addExamples(found: Map<String, Phrase>): Unit =
        found.forEach { (id, p) -> if (p.example.isNotEmpty()) cards.addExample(id, p.text, p.example) }
}

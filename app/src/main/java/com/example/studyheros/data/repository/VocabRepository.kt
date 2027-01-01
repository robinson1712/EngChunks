package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.VocabPickEntity
import kotlinx.coroutines.flow.Flow
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.domain.MyLessons
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Bộ từ của phần Flash card: cụm trong các chủ đề đang xuất bản và từ trong bài học người học tự tạo. */
// AI GỌI: FlashCardViewModel, ReviewHomeViewModel, ReviewWordPickerViewModel, ReviewRepository, LockScreenWorker, VocabPickStore
// ĐỌC/GHI: chỉ đọc: ContentRepository (cụm chủ đề) và MyLessonRepository (từ trong bài tự tạo)
// LUẬT DÙNG (domain): VocabEntry.of (đổi cụm thành từ)
object VocabRepository {
    suspend fun all(context: Context): List<VocabEntry> {
        ContentRepository.load(context) // thông báo màn hình khoá có thể chạy khi app chưa mở
        return ContentRepository.snapshot.value.flashcardChunks().map(VocabEntry::of) + MyLessonRepository(context).words()
    }

    /** Như [all], phát lại khi nội dung hoặc bài tự tạo đổi; bài chưa tải về thì trước mắt chỉ có cụm chủ đề. */
    fun observe(context: Context): Flow<List<VocabEntry>> = flow {
        ContentRepository.load(context)
        emitAll(
            combine(ContentRepository.snapshot, MyLessonRepository(context).observe()) { content, lessons ->
                content.flashcardChunks().map(VocabEntry::of) + MyLessons.words(lessons.orEmpty())
            }.distinctUntilChanged(),
        )
    }
}

/** Các từ vựng tài khoản hiện tại tự chọn để ôn (bảng vocab_picks), theo thứ tự đã chọn. */
// AI GỌI: ReviewRepository, ReviewHomeViewModel, ReviewWordPickerViewModel, LockScreenWorker
// ĐỌC/GHI: bảng vocab_picks (Room), chỉ trên máy
// LUẬT DÙNG (domain): ReviewPlan.MAX_PICKS
class VocabPickStore(private val context: Context) {
    private val dao = AppDatabase.get(context).user()
    private val owner = AccountStorage.owner(context)

    suspend fun all(): List<Int> = dao.vocabPicks(owner)

    fun observe(): Flow<List<Int>> = dao.observeVocabPicks(owner)

    /** Chọn hoặc bỏ chọn; trả về false nếu đã chọn đủ [ReviewPlan.MAX_PICKS] từ. */
    suspend fun toggle(id: Int): Boolean {
        val cur = all()
        if (id in cur) { dao.deleteVocabPicks(owner, listOf(id)); return true }
        // từ đã xoá khỏi bài tự tạo hoặc chủ đề đã ẩn không còn hiện ra để bỏ chọn, nên không tính vào số tối đa
        val ids = VocabRepository.all(context).mapTo(HashSet()) { it.id }
        if (cur.count { it in ids } >= ReviewPlan.MAX_PICKS) return false
        dao.upsertVocabPick(VocabPickEntity(owner, id, System.currentTimeMillis()))
        return true
    }
}

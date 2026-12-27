package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.VocabEntity
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import androidx.room.withTransaction
import com.example.studyheros.data.local.db.VocabPickEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.ProgressStore

/**
 * Bộ từ vựng (~7 nghìn từ, từ TDict) nằm trong bảng `vocab` của database. Lần đầu mở (hoặc khi vocab.tsv đổi phiên bản)
 * thì đọc vocab.tsv trong assets và ghi vào database; sau đó đọc từ database rồi giữ trong bộ nhớ. Gọi từ luồng nền.
 */
object VocabRepository {
    /** Tăng khi thay vocab.tsv để máy đã cài nạp lại bộ từ. */
    private const val VERSION = 1
    private const val VERSION_KEY = "vocab_version"

    @Volatile private var cache: List<VocabEntry>? = null

    @Volatile private var lessonCache: List<List<VocabEntry>>? = null

    /** ~355 bài học cố định, mỗi bài ~20 từ rải đều chữ cái đầu. */
    fun lessons(context: Context): List<List<VocabEntry>> = lessonCache ?: synchronized(this) {
        lessonCache ?: Vocab.lessons(all(context)).also { lessonCache = it }
    }

    fun all(context: Context): List<VocabEntry> = cache ?: synchronized(this) {
        cache ?: load(context).also { cache = it }
    }

    private fun load(context: Context): List<VocabEntry> {
        val dao = AppDatabase.get(context).vocab()
        val have = dao.meta(VERSION_KEY)?.toIntOrNull() ?: 0
        if (have < VERSION || dao.count() == 0) {
            val parsed = context.assets.open("vocab.tsv").bufferedReader().useLines { Vocab.parse(it) }
            dao.replaceAll(parsed.map(VocabEntity::of), VERSION_KEY, VERSION)
            return parsed
        }
        return dao.all().map { it.toModel() }
    }
}

/** Tiến độ ôn từng từ vựng của tài khoản hiện tại (bảng vocab_progress), chỉ có dòng cho từ đã học. */
class VocabProgressStore(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val owner = AccountStorage.owner(context)

    suspend fun all(): Map<Int, SpacedRepetition.Schedule> = dao.vocabProgress(owner).associate(::toPair)

    fun observe(): Flow<Map<Int, SpacedRepetition.Schedule>> = dao.observeVocabProgress(owner).map { l -> l.associate(::toPair) }

    suspend fun schedule(id: Int): SpacedRepetition.Schedule? = all()[id]

    /**
     * Ghi kết quả ôn một nhóm từ (từ mới bắt đầu từ lịch ban đầu); học từ vựng cũng giữ streak.
     * [practice] = ôn thêm: đúng khi chưa đến hạn thì không đẩy lịch ôn (xem [SpacedRepetition.practice]).
     */
    suspend fun review(ids: Collection<Int>, correct: Boolean, today: LocalDate, practice: Boolean = false, xp: Int = 0) {
        ProgressStore(context).record(xp, today)
        db.withTransaction {
            val cur = all()
            val now = System.currentTimeMillis()
            dao.upsertVocabProgress(
                ids.map { id ->
                    val old = cur[id]
                    val s = if (practice && old != null) SpacedRepetition.practice(old, correct, today)
                    else SpacedRepetition.review(old ?: SpacedRepetition.initial(today), correct, today)
                    VocabProgressEntity(owner, id, s.level, s.nextReview.toString(), s.mastered, now)
                },
            )
        }
    }

    companion object {
        fun toPair(e: VocabProgressEntity) = e.vocabId to SpacedRepetition.Schedule(e.level, LocalDate.parse(e.nextReview), e.mastered)
    }
}

/** Các từ vựng tài khoản hiện tại tự chọn để ôn (bảng vocab_picks), theo thứ tự đã chọn. */
class VocabPickStore(context: Context) {
    private val dao = AppDatabase.get(context).user()
    private val owner = AccountStorage.owner(context)

    suspend fun all(): List<Int> = dao.vocabPicks(owner)

    fun observe(): Flow<List<Int>> = dao.observeVocabPicks(owner)

    /** Chọn hoặc bỏ chọn; trả về false nếu đã chọn đủ [ReviewPlan.MAX_PICKS] từ. */
    suspend fun toggle(id: Int): Boolean {
        val cur = all()
        if (id in cur) { dao.deleteVocabPick(owner, id); return true }
        if (cur.size >= ReviewPlan.MAX_PICKS) return false
        dao.upsertVocabPick(VocabPickEntity(owner, id, System.currentTimeMillis()))
        return true
    }
}

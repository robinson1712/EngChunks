package com.example.studyheros.data.local

import com.example.studyheros.data.local.ScheduleStore.Companion.saved
import com.example.studyheros.data.local.ScheduleStore.Companion.toEntity
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.OldCard
import com.example.studyheros.domain.OldNotebook
import java.util.UUID

/**
 * Ghi thẻ của Sổ tay cũ đọc từ ngoài database (SharedPreferences đời đầu, Firestore) theo [OldNotebook].
 *
 * Thẻ chỉ có trong Sổ tay thành bài chờ ([WaitingLessons]), UserSync gửi lên sau.
 *
 * Meta [metaKey] của một tài khoản giữ id các thẻ đã có trên máy (ngăn cách bằng dấu phẩy) cho tới khi thẻ trên máy chủ đã đọc xong
 * thì thành [DONE].
 */
// AI GỌI: LegacyPrefsImport, UserSync (thẻ trên Firestore); Migration10To11 chỉ dùng metaKey
// ĐỌC/GHI: bảng vocab_progress, meta (kể cả bài chờ)
// LUẬT DÙNG (domain): OldNotebook (cách chuyển thẻ Sổ tay cũ)
internal object OldCardImport {
    const val DONE = "done"

    fun metaKey(owner: String) = "old_cards_$owner"

    /** Nơi gọi mở sẵn transaction. [serverWords] = id các từ đã có trong bài trên máy chủ, không dựng lại. */
    suspend fun import(db: AppDatabase, owner: String, cards: List<OldCard>, serverWords: Set<Int> = emptySet()) {
        val dao = db.user()
        // thẻ đã có trên máy thì chỉ gộp lịch, không dựng lại từ người học đã xoá
        val known = db.content().meta(metaKey(owner))?.takeIf { it != DONE }.orEmpty()
            .split(',').filter { it.isNotEmpty() }.map(OldNotebook::wordId)
        val progress = dao.vocabProgress(owner).mapNotNull { row -> runCatching { row.vocabId to row.saved() }.getOrNull() }.toMap()
        val waitingWords = WaitingLessons.all(db, owner).flatMap { l -> l.words.map { it.id } }
        val moved = OldNotebook.move(cards, progress, serverWords + waitingWords + known)
        dao.upsertVocabProgress(moved.progress.map { (id, saved) -> saved.toEntity(owner, id) })
        val now = System.currentTimeMillis()
        // danh sách bài xếp bài mới trước, nên bài đầu phải có lúc ghi lớn nhất
        val lessons = moved.lessons.mapIndexed { i, words -> MyLesson(UUID.randomUUID().toString(), OldNotebook.title(i), words, now - i) }
        WaitingLessons.add(db, owner, lessons)
    }

    /** Ghi nhớ thẻ [ids] đã có trên máy, để lần đọc thẻ trên máy chủ không thêm lại từ. */
    suspend fun remember(db: AppDatabase, owner: String, ids: List<String>) {
        val old = db.content().meta(metaKey(owner))
        if (old == DONE) return
        val all = (old.orEmpty().split(',') + ids).filter { it.isNotEmpty() }.distinct()
        db.content().setMeta(MetaEntity(metaKey(owner), all.joinToString(",")))
    }
}

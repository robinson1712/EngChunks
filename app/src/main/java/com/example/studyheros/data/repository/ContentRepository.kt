package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.ChunkEntity
import com.example.studyheros.data.local.db.ContentDao
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.data.local.db.QuestionEntity
import com.example.studyheros.data.local.db.TopicEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.data.local.SeedData
import com.example.studyheros.data.local.seed.SeedUpgrade

/**
 * Nội dung bài học. Nguồn gốc là database Room (bảng topics/questions/chunks); lần đầu mở app thì nạp dữ liệu mẫu
 * [SeedData] vào database. Màn hình đọc [snapshot] (bản sao trong bộ nhớ) nên không phải chờ truy vấn khi vẽ;
 * mỗi lần dữ liệu đổi (admin sửa bài, tải từ Firestore) thì [refresh] để màn hình vẽ lại.
 */
// AI GỌI: AppStartup (load), ContentSync (load, snapshot, refresh), AppRoot, HomeViewModel, LessonViewModel, LessonPickerViewModel,
//         FlashCardViewModel, VocabRepository, PhraseRepository, UserStatsRepository, AdminLessonListViewModel, AdminLessonEditViewModel (đọc nội dung),
//         AdminRepository (đọc nội dung, refresh sau khi admin sửa)
// ĐỌC/GHI: ContentDao, bảng topics, questions, chunks, meta (seed_version); không gọi Firestore
// LUẬT DÙNG (domain): ContentSnapshot (lọc bài người học được thấy)
object ContentRepository {
    private const val SEED_KEY = "seed_version"

    // Trước khi đọc xong database thì dùng dữ liệu mẫu (cũng là dữ liệu cho unit test chạy không cần máy).
    private val _snapshot = MutableStateFlow(SeedData.snapshot())
    val snapshot: StateFlow<ContentSnapshot> = _snapshot.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /** Đã đọc nội dung từ database (chặn [load] nạp lần hai; MainActivity chờ AppStartup.ready, không chờ cờ này). */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val mutex = Mutex()

    fun topics(): List<Topic> = snapshot.value.topics
    fun questions(topicId: String): List<Question> = snapshot.value.questions(topicId)
    fun question(id: String): Question? = snapshot.value.question(id)
    fun chunks(question: Question): List<Chunk> = snapshot.value.chunks(question)

    /** Mở database, nạp dữ liệu mẫu nếu cần rồi đọc nội dung vào [snapshot]. Gọi nhiều lần cũng chỉ nạp một lần. */
    suspend fun load(context: Context) = mutex.withLock {
        if (_loaded.value) return@withLock
        val dao = AppDatabase.get(context).content()
        seedIfNeeded(dao)
        _snapshot.value = read(dao)
        _loaded.value = true
    }

    /** Đọc lại database sau khi nội dung thay đổi. */
    suspend fun refresh(context: Context) {
        _snapshot.value = read(AppDatabase.get(context).content())
    }

    internal suspend fun seedIfNeeded(dao: ContentDao) {
        val have = dao.meta(SEED_KEY)?.toIntOrNull() ?: 0
        if (have >= SeedData.VERSION) return
        dao.insertTopicsIfMissing(SeedData.topics.map(TopicEntity::of))
        dao.insertChunksIfMissing(SeedData.chunks.map(ChunkEntity::of))
        val questions = SeedData.questions.map(QuestionEntity::of)
        dao.insertQuestionsIfMissing(questions)
        dao.renameAskedQuestions(questions)
        // bài đã có trong database không được nạp đè nên danh sách cụm cũ phải đổi riêng
        dao.upsertQuestions(dao.questions().mapNotNull { q ->
            SeedUpgrade.chunkIds(q.id, q.chunkIds).takeIf { it != q.chunkIds }?.let { q.copy(chunkIds = it) }
        })
        dao.setMeta(MetaEntity(SEED_KEY, SeedData.VERSION.toString()))
    }

    private suspend fun read(dao: ContentDao) =
        ContentSnapshot(dao.topics().map { it.toModel() }, dao.questions().map { it.toModel() }, dao.chunks().map { it.toModel() })
}

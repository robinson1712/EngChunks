package com.example.studyheros.data.sync

import com.example.studyheros.data.remote.await
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.ChunkEntity
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.data.local.db.QuestionEntity
import com.example.studyheros.data.local.db.TopicEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.ContentDocs
import com.example.studyheros.data.remote.ContentMerge
import com.example.studyheros.data.remote.RemoteContent
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.UserRepository

/**
 * Tải nội dung bài học từ Firestore về database Room trên máy.
 * Người học chỉ tải bài Đã xuất bản (Security Rules cũng chỉ cho đọc như vậy); admin tải tất cả để quản lý.
 * Bài đã tải nằm trong Room nên mất mạng vẫn mở được; Firestore còn có bộ nhớ đệm riêng (xem [Cloud]).
 * Gọi khi mở app, khi có mạng lại, khi vai trò đổi và khi bấm Cập nhật; các lần tự gọi gần nhau được gộp lại.
 */
// AI GỌI: MainActivity (có mạng, kể cả lúc mở app), ProfileViewModel (nút "Cập nhật"), UserRepository (vai trò đổi)
// ĐỌC/GHI: đọc Firestore topics, questions, chunks; ghi Room topics, questions, chunks, meta. Không gửi gì lên.
// LUẬT DÙNG: ContentMerge (chọn bản mới hơn, ẩn bài đã gỡ)
object ContentSync {
    private const val TAG = "ContentSync"
    private const val KNOWN_TOPICS = "remote_topic_ids"
    private const val KNOWN_QUESTIONS = "remote_question_ids"
    private const val SYNCED_AT = "content_synced_at"
    private const val MIN_INTERVAL_MS = 60_000L

    var syncing by mutableStateOf(false)
        private set
    /** Lần tải thành công gần nhất từ máy chủ (millis), null = chưa từng. */
    var lastSyncedAt by mutableStateOf<Long?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val mutex = Mutex()
    private var lastAttempt = 0L
    private var lastAdmin: Boolean? = null

    /** Tải và gộp; trả về số thay đổi đã ghi. [force] bỏ qua giới hạn 1 phút. */
    suspend fun pull(context: Context, force: Boolean = false): Result<Int> = mutex.withLock {
        val app = context.applicationContext
        ContentRepository.load(app)
        val dao = AppDatabase.get(app).content()
        if (lastSyncedAt == null) lastSyncedAt = dao.meta(SYNCED_AT)?.toLongOrNull()
        val admin = UserRepository.isAdmin
        val now = System.currentTimeMillis()
        if (!force && admin == lastAdmin && now - lastAttempt < MIN_INTERVAL_MS) return@withLock Result.success(0)
        val db = Cloud.firestore(app) ?: return@withLock Result.success(0)
        lastAttempt = now; lastAdmin = admin
        syncing = true
        runCatching {
            val remote = fetch(db, admin)
            val plan = ContentMerge.plan(
                ContentRepository.snapshot.value, remote,
                ids(dao.meta(KNOWN_TOPICS)), ids(dao.meta(KNOWN_QUESTIONS)),
            )
            val meta = buildList {
                add(MetaEntity(KNOWN_TOPICS, plan.knownTopicIds.sorted().joinToString(",")))
                add(MetaEntity(KNOWN_QUESTIONS, plan.knownQuestionIds.sorted().joinToString(",")))
                if (!remote.fromCache) add(MetaEntity(SYNCED_AT, now.toString()))
            }
            dao.applyRemote(
                plan.topics.map(TopicEntity::of), plan.questions.map(QuestionEntity::of), plan.chunks.map(ChunkEntity::of),
                plan.hideTopicIds, plan.hideQuestionIds, meta,
            )
            if (plan.changes > 0) ContentRepository.refresh(app)
            if (!remote.fromCache) { lastSyncedAt = now; error = null }
            Log.i(TAG, "Đã gộp ${plan.changes} thay đổi (admin=$admin, cache=${remote.fromCache})")
            plan.changes
        }.onFailure {
            Log.w(TAG, "Không tải được nội dung", it)
            error = UserRepository.message(it)
        }.also { syncing = false }
    }

    private suspend fun fetch(db: FirebaseFirestore, admin: Boolean): RemoteContent {
        // người học: phải lọc status == PUBLISHED thì rules mới cho truy vấn
        fun col(name: String) = if (admin) db.collection(name) else db.collection(name).whereEqualTo("status", LessonStatus.PUBLISHED.name)
        val topics = col("topics").get().await()
        val questions = col("questions").get().await()
        val chunks = db.collection("chunks").get().await()
        return RemoteContent(
            topics.documents.mapNotNull { d -> d.data?.let { ContentDocs.topic(d.id, it) } },
            questions.documents.mapNotNull { d -> d.data?.let { ContentDocs.question(d.id, it) } },
            chunks.documents.mapNotNull { d -> d.data?.let { ContentDocs.chunk(d.id, it) } },
            fromCache = listOf(topics, questions, chunks).any { it.metadata.isFromCache },
        )
    }

    private fun ids(s: String?) = s?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()
}

package com.example.studyheros.data.repository

import com.example.studyheros.data.remote.await
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.ChunkEntity
import com.example.studyheros.data.local.db.QuestionEntity
import com.example.studyheros.data.local.db.TopicEntity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.launch
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.ContentDocs

/**
 * Việc của admin: thêm/sửa/xoá câu hỏi, đổi Nháp ↔ Xuất bản ↔ Ẩn, thêm chủ đề.
 * Ghi vào Room trước (màn hình đổi ngay, mất mạng vẫn sửa được) rồi gửi lên Firestore; Firestore tự xếp hàng
 * khi mất mạng và gửi lại sau. Trạng thái gửi hiện ở [serverStatus]. Security Rules chỉ cho admin ghi nội dung.
 */
// AI GỌI: AdminLessonListViewModel (đổi trạng thái, xoá, đẩy tất cả, trạng thái gửi), AdminLessonEditViewModel (lưu chủ đề, lưu và xoá bài)
// ĐỌC/GHI: ContentDao, bảng topics, questions, chunks; ghi Firestore topics, questions, chunks
// LUẬT DÙNG: ContentDocs (đổi model sang tài liệu Firestore)
object AdminRepository {
    private const val TAG = "AdminRepository"
    /** Firestore giới hạn 500 thao tác mỗi lần ghi gộp. */
    private const val BATCH = 400

    /** Kết quả lần gửi lên máy chủ gần nhất (null = chưa gửi gì). */
    var serverStatus by mutableStateOf<String?>(null)
        private set
    var uploading by mutableStateOf(false)
        private set

    // Gọi khi: nút "Tạo" ở hộp thoại chủ đề mới | Đọc: không | Ghi: bảng topics, Firestore topics
    suspend fun saveTopic(context: Context, topic: Topic) {
        AppDatabase.get(context).content().upsertTopics(listOf(TopicEntity.of(topic)))
        ContentRepository.refresh(context)
        send(context, "chủ đề “${topic.name}”") { db, b -> b.set(db.collection("topics").document(topic.id), ContentDocs.toMap(topic)) }
    }

    // Gọi khi: "Lưu bài học" / "Lưu thay đổi" | Đọc: chủ đề của bài | Ghi: bảng questions, chunks; Firestore topics, chunks, questions
    suspend fun saveQuestion(context: Context, q: Question, chunks: List<Chunk>) {
        AppDatabase.get(context).content().saveQuestion(QuestionEntity.of(q), chunks.map(ChunkEntity::of))
        ContentRepository.refresh(context)
        val topic = ContentRepository.snapshot.value.topic(q.topicId)
        send(context, "bài học") { db, b ->
            topic?.let { b.set(db.collection("topics").document(it.id), ContentDocs.toMap(it)) }
            chunks.forEach { b.set(db.collection("chunks").document(it.id), ContentDocs.toMap(it)) }
            b.set(db.collection("questions").document(q.id), ContentDocs.toMap(q))
        }
    }

    // Gọi khi: mục đổi trạng thái trong menu "⋮" | Đọc: cụm, chủ đề của bài | Ghi: bảng questions; Firestore topics, chunks, questions
    suspend fun setStatus(context: Context, q: Question, status: LessonStatus) {
        val now = System.currentTimeMillis()
        AppDatabase.get(context).content().setQuestionStatus(q.id, status, now)
        ContentRepository.refresh(context)
        // ghi đủ câu hỏi và cụm: câu có sẵn trong app có thể chưa từng có trên máy chủ
        val updated = q.copy(status = status, updatedAt = now)
        val chunks = ContentRepository.snapshot.value.chunks(updated)
        val topic = ContentRepository.snapshot.value.topic(q.topicId)
        send(context, "trạng thái “${status.label}”") { db, b ->
            topic?.let { b.set(db.collection("topics").document(it.id), ContentDocs.toMap(it)) }
            chunks.forEach { b.set(db.collection("chunks").document(it.id), ContentDocs.toMap(it)) }
            b.set(db.collection("questions").document(q.id), ContentDocs.toMap(updated))
        }
    }

    /** Xoá câu hỏi (các cụm giữ lại vì có thể dùng chung với bài khác và lịch ôn của người học trỏ tới cụm). */
    // Gọi khi: "Xoá" trong hộp thoại xác nhận (danh sách hoặc form) | Đọc: không | Ghi: bảng questions, Firestore questions
    suspend fun deleteQuestion(context: Context, q: Question) {
        AppDatabase.get(context).content().deleteQuestion(q.id)
        ContentRepository.refresh(context)
        send(context, "xoá bài học") { db, b -> b.delete(db.collection("questions").document(q.id)) }
    }

    /**
     * Đẩy toàn bộ nội dung trên máy lên máy chủ (dùng lần đầu khi Firestore còn trống, hoặc để đồng bộ lại).
     * Ghi theo từng đợt ≤ [BATCH] thao tác và chờ máy chủ xác nhận từng đợt.
     */
    // Gọi khi: "Đẩy lên" trong hộp thoại | Đọc: nội dung đang có trên máy | Ghi: Firestore topics, chunks, questions
    suspend fun uploadAll(context: Context): Result<Int> = runCatching {
        val db = Cloud.firestore(context) ?: error("Chưa cấu hình Firebase")
        val s = ContentRepository.snapshot.value
        val ops: List<(WriteBatch) -> Unit> =
            s.allTopics.map { t -> { b: WriteBatch -> b.set(db.collection("topics").document(t.id), ContentDocs.toMap(t)); Unit } } +
                s.allQuestions.flatMap { s.chunks(it) }.distinctBy { it.id }.map { c -> { b: WriteBatch -> b.set(db.collection("chunks").document(c.id), ContentDocs.toMap(c)); Unit } } +
                s.allQuestions.map { q -> { b: WriteBatch -> b.set(db.collection("questions").document(q.id), ContentDocs.toMap(q)); Unit } }
        uploading = true
        serverStatus = "Đang gửi ${ops.size} mục lên máy chủ…"
        ops.chunked(BATCH).forEachIndexed { i, part ->
            val b = db.batch()
            part.forEach { it(b) }
            b.commit().await()
            serverStatus = "Đã gửi ${minOf((i + 1) * BATCH, ops.size)}/${ops.size} mục…"
        }
        serverStatus = "Đã gửi ${ops.size} mục lên máy chủ"
        ops.size
    }.onFailure {
        Log.w(TAG, "Không đẩy được nội dung", it)
        serverStatus = UserRepository.message(it)
    }.also { uploading = false }

    /** Gửi một lần ghi gộp lên Firestore ở nền; lỗi (vd. máy chủ không nhận quyền admin) hiện ở [serverStatus]. */
    private fun send(context: Context, what: String, build: (FirebaseFirestore, WriteBatch) -> Unit) {
        val db = Cloud.firestore(context) ?: run { serverStatus = "Đã lưu trên máy (chưa cấu hình máy chủ)"; return }
        val batch = db.batch().also { build(db, it) }
        serverStatus = "Đã lưu trên máy, đang gửi $what lên máy chủ…"
        AppScope.launch {
            runCatching { batch.commit().await() }
                .onSuccess { serverStatus = "Đã lưu $what lên máy chủ" }
                .onFailure { Log.w(TAG, "Gửi $what lỗi", it); serverStatus = UserRepository.message(it) }
        }
    }
}

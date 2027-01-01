package com.example.studyheros.data.remote

import com.example.studyheros.data.local.seed.SeedUpgrade
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic

/**
 * Đổi tài liệu Firestore (`topics`, `questions`, `chunks`) sang model và ngược lại.
 * Tên trường khớp với firebase/firestore.rules. Tài liệu thiếu trường bắt buộc thì bỏ qua (trả về null) thay vì làm hỏng app.
 */
// AI GỌI: ContentSync (tài liệu -> model), AdminRepository (model -> tài liệu)
object ContentDocs {
    fun topic(id: String, d: Map<String, Any?>): Topic? {
        val name = d["name"] as? String ?: return null
        return Topic(id, name, d["emoji"] as? String ?: "📘", num(d["order"]), status(d["status"]) ?: return null, num(d["updatedAt"]).toLong())
    }

    fun question(id: String, d: Map<String, Any?>): Question? {
        val topicId = d["topicId"] as? String ?: return null
        val text = d["text"] as? String ?: return null
        val chunkIds = strings(d["chunkIds"]).ifEmpty { return null }
        return Question(
            id, topicId, text, SeedUpgrade.chunkIds(id, chunkIds), status(d["status"]) ?: return null, num(d["order"]),
            d["hint"] as? String ?: "", d["sampleAnswer"] as? String ?: "", num(d["updatedAt"]).toLong(),
        )
    }

    fun chunk(id: String, d: Map<String, Any?>): Chunk? {
        val text = d["text"] as? String ?: return null
        val meaning = d["meaning"] as? String ?: return null
        return Chunk(
            id, d["topicId"] as? String ?: "", text, meaning, d["example"] as? String ?: "",
            strings(d["variants"]), d["exampleVi"] as? String ?: "", num(d["updatedAt"]).toLong(),
        )
    }

    fun toMap(t: Topic): Map<String, Any?> = mapOf("name" to t.name, "emoji" to t.emoji, "order" to t.order, "status" to t.status.name, "updatedAt" to t.updatedAt)

    fun toMap(q: Question): Map<String, Any?> = mapOf(
        "topicId" to q.topicId, "text" to q.text, "chunkIds" to q.chunkIds, "status" to q.status.name, "order" to q.order,
        "hint" to q.hint, "sampleAnswer" to q.sampleAnswer, "updatedAt" to q.updatedAt,
    )

    fun toMap(c: Chunk): Map<String, Any?> = mapOf(
        "topicId" to c.topicId, "text" to c.text, "meaning" to c.meaning, "example" to c.example,
        "exampleVi" to c.exampleVi, "variants" to c.variants, "updatedAt" to c.updatedAt,
    )

    private fun status(v: Any?) = LessonStatus.entries.firstOrNull { it.name == v }
    private fun num(v: Any?) = (v as? Number)?.toInt() ?: 0
    private fun strings(v: Any?) = (v as? List<*>)?.filterIsInstance<String>().orEmpty()
}

/**
 * Nội dung đọc được từ Firestore; người học chỉ thấy bài Đã xuất bản, admin thấy tất cả.
 * [fromCache] = đọc từ bộ nhớ đệm khi mất mạng (có thể thiếu), khi đó không được suy ra bài nào đã bị gỡ.
 */
data class RemoteContent(val topics: List<Topic>, val questions: List<Question>, val chunks: List<Chunk>, val fromCache: Boolean = false)

/** Việc cần ghi vào Room sau khi gộp. [knownQuestionIds]/[knownTopicIds] là các id từng thấy trên máy chủ (lưu lại cho lần sau). */
data class MergePlan(
    val topics: List<Topic>,
    val questions: List<Question>,
    val chunks: List<Chunk>,
    val hideTopicIds: List<String>,
    val hideQuestionIds: List<String>,
    val knownTopicIds: Set<String>,
    val knownQuestionIds: Set<String>,
) {
    val changes get() = topics.size + questions.size + chunks.size + hideTopicIds.size + hideQuestionIds.size
}

/**
 * Gộp nội dung máy chủ vào database trên máy:
 * - bản trên máy chủ mới hơn ([updatedAt] lớn hơn) hoặc máy chưa có thì lấy bản máy chủ; bản trên máy mới hơn thì giữ;
 * - bài từng có trên máy chủ mà nay không còn trong danh sách (bị ẩn, về nháp hoặc bị xoá) thì ẩn trên máy
 *   (trừ khi đọc từ bộ nhớ đệm offline);
 * - bài mẫu có sẵn trong app nhưng chưa từng có trên máy chủ thì giữ nguyên (máy chủ trống thì app vẫn có bài).
 */
object ContentMerge {
    fun plan(local: ContentSnapshot, remote: RemoteContent, knownTopicIds: Set<String>, knownQuestionIds: Set<String>): MergePlan {
        fun <T> newer(items: List<T>, id: (T) -> String, at: (T) -> Long, localAt: (String) -> Long?) =
            items.filter { val l = localAt(id(it)); l == null || at(it) > l }

        val topics = newer(remote.topics, Topic::id, Topic::updatedAt) { local.topic(it)?.updatedAt }
        val questions = newer(remote.questions, Question::id, Question::updatedAt) { local.anyQuestion(it)?.updatedAt }
        val chunks = newer(remote.chunks, Chunk::id, Chunk::updatedAt) { local.chunk(it)?.updatedAt }

        val remoteTopicIds = remote.topics.map { it.id }.toSet()
        val remoteQuestionIds = remote.questions.map { it.id }.toSet()
        // máy chủ trống hẳn (dự án mới, emulator vừa khởi động, chưa đẩy bài lên) thì không coi là admin đã xoá hết bài
        val keepAll = remote.fromCache || (remote.topics.isEmpty() && remote.questions.isEmpty())
        val hideTopics = if (keepAll) emptyList()
        else (knownTopicIds - remoteTopicIds).filter { local.topic(it)?.let { t -> t.status != LessonStatus.HIDDEN } == true }
        val hideQuestions = if (keepAll) emptyList()
        else (knownQuestionIds - remoteQuestionIds).filter { local.anyQuestion(it)?.let { q -> q.status != LessonStatus.HIDDEN } == true }
        return MergePlan(
            topics, questions, chunks, hideTopics, hideQuestions,
            knownTopicIds + remoteTopicIds, knownQuestionIds + remoteQuestionIds,
        )
    }
}

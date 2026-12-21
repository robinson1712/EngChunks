package com.example.englishstudyapp.data

import org.json.JSONArray
import org.json.JSONObject

/** Một bài giao tiếp: ba cụm, kết thúc bằng việc đáp lại câu [line] của một người bạn trong tình huống [situation]. */
data class TalkLesson(val id: String, val topicId: String, val title: String, val chunks: List<Chunk>, val situation: String, val line: String)

data class TalkTopic(val id: String, val title: String, val emoji: String, val place: String, val chunks: List<Chunk>, val lessons: List<TalkLesson>)

/** Cụm giao tiếp hằng ngày đọc từ resources/talk.json (đóng gói sẵn, không cần mạng). */
object TalkRepository {
    val topics: List<TalkTopic> by lazy {
        val json = TalkRepository::class.java.getResourceAsStream("/talk.json")!!.bufferedReader().use { it.readText() }
        JSONArray(json).objects().map { t ->
            val topic = t.getString("id")
            val chunks = t.getJSONArray("phrases").objects().map { p ->
                val blank = p.getJSONObject("blank")
                Chunk(
                    // Tiền tố "talk-" để không trùng mã cụm IELTS trong sổ tay.
                    "talk-$topic:" + p.getString("phrase").lowercase().replace(' ', '-'), "talk-$topic",
                    p.getString("phrase"), p.getString("meaning"), p.getString("example"),
                    p.optJSONArray("forms").strings(), blank.getString("word"), blank.getJSONArray("wrong").strings(),
                )
            }
            val byText = chunks.associateBy { it.text }
            TalkTopic(
                topic, t.getString("title"), t.getString("emoji"), t.getString("place"), chunks,
                t.getJSONArray("lessons").objects().map { l ->
                    val scene = l.getJSONObject("scene")
                    TalkLesson(
                        l.getString("id"), topic, l.getString("title"), l.getJSONArray("phrases").strings().map { byText.getValue(it) },
                        scene.getString("vi"), scene.getString("line"),
                    )
                },
            )
        }
    }

    val lessons: List<TalkLesson> get() = topics.flatMap { it.lessons }

    fun lesson(id: String): TalkLesson? = lessons.find { it.id == id }

    /** Cụm để làm phương án sai: cùng chủ đề xếp trước, rồi tới phần còn lại. */
    fun pool(lesson: TalkLesson): List<Chunk> = topics.sortedByDescending { it.id == lesson.topicId }.flatMap { it.chunks }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map(::getString)
}

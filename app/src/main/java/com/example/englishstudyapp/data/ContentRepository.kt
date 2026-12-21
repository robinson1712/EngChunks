package com.example.englishstudyapp.data

import org.json.JSONArray
import org.json.JSONObject

/** Nội dung đọc từ resources/ielts.json (đóng gói sẵn, học được khi không có mạng). */
object ContentRepository {
    private val units by lazy {
        val json = ContentRepository::class.java.getResourceAsStream("/ielts.json")!!.bufferedReader().use { it.readText() }
        JSONArray(json).objects()
    }

    private val topics by lazy {
        units.mapIndexed { i, u -> Topic(u.getString("id"), u.getString("title"), u.getString("emoji"), i + 1) }
    }

    private val chunks by lazy {
        units.flatMap { u ->
            u.getJSONArray("phrases").objects().map { p ->
                Chunk(
                    chunkId(u.getString("id"), p.getString("phrase")), u.getString("id"),
                    p.getString("phrase"), p.getString("meaning"), p.getString("example"),
                    listOfNotNull(p.optString("ing").ifEmpty { null }) + p.optJSONArray("forms").strings(),
                    p.optJSONObject("blank")?.optString("word").orEmpty(), p.optJSONObject("blank")?.optJSONArray("wrong").strings(),
                )
            }
        }
    }

    private val questions by lazy {
        units.flatMap { u ->
            val topic = u.getString("id")
            val bank = u.getJSONArray("phrases").objects().map { it.getString("phrase") }
            u.getJSONArray("lessons").objects().map { l ->
                val focus = l.getJSONArray("focus").strings()
                Question(
                    l.getString("id"), topic, l.getString("question"),
                    // Cụm hợp câu hỏi nhất xếp trước, sau đó là các cụm còn lại của chủ đề.
                    (focus + bank).distinct().map { chunkId(topic, it) },
                    l.getString("questionVi"), l.getInt("part"),
                    l.getJSONObject("sample").getString("simple"), l.getJSONObject("sample").getString("strong"),
                    l.getJSONObject("guide").getJSONArray("ideas").strings(),
                    l.getJSONObject("guide").getString("reason"), l.getJSONObject("guide").getString("example"),
                )
            }
        }
    }

    private val chunksById by lazy { chunks.associateBy { it.id } }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map(::getString)
    private fun chunkId(topic: String, phrase: String) = "$topic:" + phrase.lowercase().replace(' ', '-')

    fun topics(): List<Topic> = topics
    fun questions(topicId: String): List<Question> = questions.filter { it.topicId == topicId }
    fun question(id: String): Question? = questions.find { it.id == id }
    fun chunks(question: Question): List<Chunk> = question.chunkIds.mapNotNull { chunksById[it] }
    fun allQuestions(): List<Question> = questions
    fun allChunks(): List<Chunk> = chunks
}

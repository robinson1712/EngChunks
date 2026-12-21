package com.example.englishstudyapp.data

import org.json.JSONArray
import org.json.JSONObject

/** Một câu ý sẵn để nhắc theo, chứa một cụm của chủ đề. */
data class GiotOption(val id: String, val vi: String, val en: String, val phrase: String, val keywords: List<String>)

/** Ý tầng một; [ask] là câu Giọt hỏi tiếp, [en] là câu dùng luôn nếu không chọn tầng hai. */
data class GiotIdea(val id: String, val vi: String, val ask: String, val en: String, val options: List<GiotOption>)

data class GiotSample(val id: String, val title: String, val sentences: List<String>)

data class GiotLesson(val ask: String, val ideas: List<GiotIdea>, val samples: List<GiotSample>)

/** Nội dung "Học cùng Giọt" đọc từ resources/giot.json, mỗi câu hỏi IELTS một mục. */
object GiotRepository {
    private val lessons: Map<String, GiotLesson> by lazy {
        val json = GiotRepository::class.java.getResourceAsStream("/giot.json")!!.bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        root.keys().asSequence().associateWith { lesson(root.getJSONObject(it)) }
    }

    fun lesson(questionId: String): GiotLesson? = lessons[questionId]

    private fun lesson(o: JSONObject) = GiotLesson(
        o.getString("ask"),
        o.getJSONArray("ideas").objects().map { i ->
            GiotIdea(
                i.getString("id"), i.getString("vi"), i.getString("ask"), i.getString("en"),
                i.getJSONArray("options").objects().map { p ->
                    GiotOption(p.getString("id"), p.getString("vi"), p.getString("en"), p.getString("phrase"), p.getJSONArray("keywords").strings())
                },
            )
        },
        o.getJSONArray("samples").objects().map { s -> GiotSample(s.getString("id"), s.getString("title"), s.getJSONArray("sentences").strings()) },
    )

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
    private fun JSONArray.strings(): List<String> = (0 until length()).map(::getString)
}

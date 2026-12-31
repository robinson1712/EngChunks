package com.example.studyheros.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Các gợi ý cụm đã lấy được, khoá là từ đã hỏi theo dạng [Vocab.normalize]. Đầy [max] từ thì bỏ từ lâu không dùng nhất
 * (đọc bằng [get] cũng tính là dùng). Không tự khoá luồng: nơi dùng phải tự đồng bộ.
 */
class PhraseCache(private val max: Int = MAX) {
    // accessOrder = true: duyệt từ lâu không dùng nhất đến mới dùng nhất
    private val map = LinkedHashMap<String, List<Phrase>>(16, 0.75f, true)

    /** null = chưa hỏi từ này; danh sách rỗng = đã hỏi mà không có cụm nào. */
    operator fun get(query: String): List<Phrase>? = map[Vocab.normalize(query)]

    operator fun set(query: String, phrases: List<Phrase>) {
        map[Vocab.normalize(query)] = phrases
        while (map.size > max) map.remove(map.keys.first())
    }

    /** JSON để ghi ra tệp, giữ thứ tự dùng gần đây. Kết quả rỗng không được ghi, để lần mở app sau còn hỏi lại được (AC-16 việc 93). */
    fun encode(): String {
        val entries = JSONArray()
        map.entries.filter { it.value.isNotEmpty() }.forEach { (query, phrases) ->
            val list = JSONArray()
            phrases.forEach { list.put(JSONObject().put("text", it.text).put("meaning", it.meaning).put("example", it.example).put("exampleVi", it.exampleVi)) }
            entries.put(JSONObject().put("query", query).put("phrases", list))
        }
        return entries.toString()
    }

    companion object {
        const val MAX = 200

        /** Đọc lại [encode]. [json] null hoặc hỏng thì trả về bộ rỗng; mục hỏng (thiếu cụm hoặc nghĩa) thì bỏ riêng mục đó. */
        fun decode(json: String?, max: Int = MAX): PhraseCache {
            val cache = PhraseCache(max)
            val entries = runCatching { JSONArray(json.orEmpty()) }.getOrNull() ?: return cache
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val list = entry.optJSONArray("phrases") ?: continue
                val phrases = (0 until list.length()).mapNotNull { list.optJSONObject(it)?.let(::phrase) }
                val query = with(ExampleSuggest) { entry.text("query") }
                if (query.isNotBlank() && phrases.isNotEmpty()) cache[query] = phrases
            }
            return cache
        }

        private fun phrase(o: JSONObject): Phrase? = with(ExampleSuggest) {
            Phrase(o.text("text"), o.text("meaning"), o.text("example"), o.text("exampleVi")).takeIf { it.text.isNotBlank() && it.meaning.isNotBlank() }
        }
    }
}

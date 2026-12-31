package com.example.studyheros.data.local

import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonRun
import com.example.studyheros.domain.Recall
import org.json.JSONArray
import org.json.JSONObject

/** Chuyển kết quả các bài và tiến độ trong bài sang chuỗi để lưu vào một dòng của bảng lesson_session. */
// AI GỌI: SessionStore
// ĐỌC/GHI: không tự chạm database, chỉ đổi qua lại giữa object và chuỗi
object LessonSessionCodec {
    fun encodeRun(r: LessonRun): Pair<String, String> =
        r.games.joinToString(",") { when (it) { true -> "1"; false -> "0"; null -> "" } } to r.scores.joinToString(",") { it?.toString().orEmpty() }

    fun decodeRun(games: String, scores: String): LessonRun = runCatching {
        val g = games.split(',').map { when (it) { "1" -> true; "0" -> false; else -> null } }
        val s = scores.split(',').map { it.toIntOrNull() }
        LessonRun(g.padTo(LessonRun.GAMES), s.padTo(LessonRun.STEPS))
    }.getOrDefault(LessonRun())

    fun encodeRecalls(recalls: Map<String, Recall>): String =
        JSONObject().also { o -> recalls.forEach { (id, r) -> o.put(id, r.name) } }.toString()

    fun decodeRecalls(s: String?): Map<String, Recall> = runCatching {
        val o = JSONObject(s.orEmpty())
        o.keys().asSequence().associateWith { Recall.valueOf(o.getString(it)) }
    }.getOrDefault(emptyMap())

    private fun <T> List<T?>.padTo(n: Int): List<T?> = take(n) + List(maxOf(0, n - size)) { null }

    fun encodeProgress(p: GameProgress): String = JSONObject()
        .put("i", p.index).put("m", p.mistakes).put("s", p.solved)
        .put("mt", JSONArray(p.matched)).put("pl", JSONArray(p.placed))
        .put("h", JSONObject().also { o -> p.hints.forEach { (k, v) -> o.put(k, v) } })
        .put("sp", JSONArray(p.spoken)).put("d", p.draft)
        .toString()

    fun decodeProgress(s: String?): GameProgress = runCatching {
        val o = JSONObject(s ?: return GameProgress())
        fun strings(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map(a::getString) }.orEmpty()
        val h = o.optJSONObject("h")
        GameProgress(
            o.optInt("i"), o.optInt("m"), o.optBoolean("s"), strings("mt"),
            o.optJSONArray("pl")?.let { a -> (0 until a.length()).map(a::getInt) }.orEmpty(),
            h?.keys()?.asSequence()?.associateWith { h.getInt(it) }.orEmpty(),
            strings("sp"), o.optString("d"),
        )
    }.getOrDefault(GameProgress())
}

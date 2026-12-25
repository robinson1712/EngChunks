package com.example.studyheros.data

import android.content.Context
import androidx.room.withTransaction
import com.example.studyheros.data.db.AppDatabase
import com.example.studyheros.data.db.CardEntity
import com.example.studyheros.data.db.DayXpEntity
import com.example.studyheros.data.db.MetaEntity
import com.example.studyheros.data.db.ProgressEntity
import com.example.studyheros.data.db.VocabProgressEntity
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.SessionResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Chép dữ liệu học tập của bản cũ (chuỗi JSON trong SharedPreferences "cards_u_<uid>", "session_results_u_<uid>",
 * "vocab_progress_u_<uid>", "progress_u_<uid>") vào database Room một lần, rồi xoá tệp cũ. Dữ liệu của khách không chép
 * vì vốn bị xoá mỗi lần mở app.
 */
object LegacyPrefsImport {
    private const val KEY = "legacy_prefs_imported"
    private val bases = listOf("cards", "session_results", "vocab_progress", "progress")

    suspend fun runOnce(context: Context) {
        val db = AppDatabase.get(context)
        if (db.content().meta(KEY) == "1") return
        val dir = File(context.applicationInfo.dataDir, "shared_prefs")
        val names = dir.listFiles().orEmpty().map { it.name.removeSuffix(".xml") }
        val owners = names.mapNotNull { n -> bases.firstNotNullOfOrNull { b -> n.removePrefix("${b}_").takeIf { n.startsWith("${b}_u_") } } }.toSet()
        db.withTransaction {
            owners.forEach { owner -> import(context, db, owner) }
            db.content().setMeta(MetaEntity(KEY, "1"))
        }
        names.filter { n -> bases.any { n.startsWith("${it}_") } }.forEach(context::deleteSharedPreferences)
    }

    private suspend fun import(context: Context, db: AppDatabase, owner: String) {
        val dao = db.user()
        fun prefs(base: String) = context.getSharedPreferences("${base}_$owner", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        parseCards(prefs("cards").getString("list", null)).map { c ->
            CardEntity(owner, c.id, c.text, c.meaning, c.topicId, c.example, c.schedule.level, c.schedule.nextReview.toString(), c.schedule.mastered, now)
        }.let { dao.upsertCards(it) }

        parseResults(prefs("session_results").getString("list", null)).mapIndexed { i, r ->
            SessionResultStore.toEntity(owner, r, "legacy-$i", now - 1000L * (1000 - i))
        }.let { dao.insertResults(it) }

        parseVocab(prefs("vocab_progress").getString("p2", null)).map { (id, s) ->
            VocabProgressEntity(owner, id, s.level, s.nextReview.toString(), s.mastered, now)
        }.let { dao.upsertVocabProgress(it) }

        val p = prefs("progress")
        if (p.contains("total") || p.contains("streak")) {
            val prog = Progress(
                p.getInt("streak", 0), p.getString("last", null)?.let(java.time.LocalDate::parse),
                p.getInt("total", 0), p.getInt("weekly", 0), p.getString("week", null), p.getInt("best", 0),
                Progress.decodeDays(p.getString("days", null)),
            )
            dao.upsertProgress(ProgressEntity(owner, prog.streak, prog.lastStudy?.toString(), prog.totalXp, prog.weeklyXp, prog.weekId, prog.bestStreak, now))
            dao.upsertDayXp(prog.dayXp.map { (d, xp) -> DayXpEntity(owner, d.toString(), xp) })
        }
    }

    /** Định dạng cũ của sổ tay: [{"id","t","m","topic","lv","next","done"}]. */
    fun parseCards(json: String?): List<com.example.studyheros.domain.Flashcard> {
        val arr = JSONArray(json ?: "[]")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            com.example.studyheros.domain.Flashcard(
                o.getString("id"), o.getString("t"), o.getString("m"), o.getString("topic"),
                com.example.studyheros.domain.SpacedRepetition.Schedule(o.getInt("lv"), java.time.LocalDate.parse(o.getString("next")), o.getBoolean("done")),
            )
        }
    }

    /** Định dạng cũ của lịch sử: [{"q","t","u":[],"g":[],"xp","d","s":[]}]. */
    fun parseResults(json: String?): List<SessionResult> {
        val arr = JSONArray(json ?: "[]")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SessionResult(
                o.getString("q"), o.getString("t"),
                o.getJSONArray("u").let { a -> (0 until a.length()).map(a::getString) },
                o.getJSONArray("g").let { a -> (0 until a.length()).map(a::getBoolean) },
                o.getInt("xp"), o.getString("d"),
                o.optJSONArray("s")?.let { a -> (0 until a.length()).map { j -> a.getInt(j).takeIf { it >= 0 } } }.orEmpty(),
            )
        }
    }

    /** Định dạng cũ của tiến độ từ vựng: {"<id>": [level, "yyyy-MM-dd", mastered]}. */
    fun parseVocab(json: String?): Map<Int, com.example.studyheros.domain.SpacedRepetition.Schedule> {
        val o = JSONObject(json ?: "{}")
        return o.keys().asSequence().associate { k ->
            val a = o.getJSONArray(k)
            k.toInt() to com.example.studyheros.domain.SpacedRepetition.Schedule(a.getInt(0), java.time.LocalDate.parse(a.getString(1)), a.getBoolean(2))
        }
    }
}

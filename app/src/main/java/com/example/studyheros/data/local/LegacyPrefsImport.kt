package com.example.studyheros.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.DayXpEntity
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.data.local.db.ProgressEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.OldCard
import com.example.studyheros.domain.OldNotebook
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.SavedSchedule
import com.example.studyheros.domain.SessionResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Chép dữ liệu học tập của bản cũ (chuỗi JSON trong SharedPreferences "cards_u_<uid>", "session_results_u_<uid>",
 * "vocab_progress_u_<uid>", "progress_u_<uid>") vào database Room một lần, rồi xoá tệp cũ. Dữ liệu của khách không chép
 * vì vốn bị xoá mỗi lần mở app.
 */
// AI GỌI: AppStartup (runOnce)
// ĐỌC/GHI: đọc SharedPreferences bản cũ; ghi Room (session_results, vocab_progress, progress, day_xp, lesson_session, meta)
object LegacyPrefsImport {
    private const val KEY = "legacy_prefs_imported"
    private const val SESSION_KEY = "legacy_session_imported"
    private val bases = listOf("cards", "session_results", "vocab_progress", "progress")

    suspend fun runOnce(context: Context) {
        importSessions(context)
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

    /** Bài đang học dở của bản cũ: tệp "session_u_<uid>" gồm "screen" = "Kind|questionId|id,id" và "in_lesson". */
    private suspend fun importSessions(context: Context) {
        val db = AppDatabase.get(context)
        if (db.content().meta(SESSION_KEY) == "1") return
        val names = File(context.applicationInfo.dataDir, "shared_prefs").listFiles().orEmpty().map { it.name.removeSuffix(".xml") }
            .filter { it == "session" || it.startsWith("session_") }
        db.withTransaction {
            names.filter { it.startsWith("session_u_") }.forEach { n ->
                val p = context.getSharedPreferences(n, Context.MODE_PRIVATE)
                parseSession(p.getString("screen", null), p.getBoolean("in_lesson", false))?.let {
                    db.user().upsertLessonSession(SessionStore.toEntity(n.removePrefix("session_"), it, System.currentTimeMillis()))
                }
            }
            db.content().setMeta(MetaEntity(SESSION_KEY, "1"))
        }
        names.forEach(context::deleteSharedPreferences)
    }

    fun parseSession(screen: String?, inLesson: Boolean): com.example.studyheros.domain.LessonSession? {
        val p = screen?.split('|')?.takeIf { it.size == 3 } ?: return null
        val step = when (p[0]) {
            "Chunks" -> com.example.studyheros.domain.LessonStep.CHUNKS
            "Match" -> com.example.studyheros.domain.LessonStep.MATCH
            "FillBlank" -> com.example.studyheros.domain.LessonStep.FILL_BLANK
            "Build" -> com.example.studyheros.domain.LessonStep.BUILD
            "Speak" -> com.example.studyheros.domain.LessonStep.SPEAK
            else -> return null
        }
        val ids = p[2].split(',').filter { it.isNotEmpty() }
        if (p[1].isEmpty() || (step != com.example.studyheros.domain.LessonStep.CHUNKS && ids.isEmpty())) return null
        return com.example.studyheros.domain.LessonSession(p[1], ids, step, inLesson = inLesson)
    }

    private suspend fun import(context: Context, db: AppDatabase, owner: String) {
        val dao = db.user()
        fun prefs(base: String) = context.getSharedPreferences("${base}_$owner", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        parseResults(prefs("session_results").getString("list", null)).mapIndexed { i, r ->
            SessionResultStore.toEntity(owner, r, "legacy-$i", now - 1000L * (1000 - i))
        }.let { dao.insertResults(it) }

        parseVocab(prefs("vocab_progress").getString("p2", null)).map { (id, s) ->
            VocabProgressEntity(owner, id, s.level, s.nextReview.toString(), s.mastered, now)
        }.let { dao.upsertVocabProgress(it) }

        // phải sau tiến độ đời đầu để lịch của thẻ được so với nó
        val cards = parseCards(prefs("cards").getString("list", null))
        OldCardImport.import(db, owner, cards)
        OldCardImport.remember(db, owner, cards.map { it.id })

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

    /** Định dạng cũ của Sổ tay: [{"id","t","m","topic","lv","next","done"}]. Không có lúc ghi nên tính là 0 (AC-20). */
    fun parseCards(json: String?): List<OldCard> {
        val arr = JSONArray(json ?: "[]")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val next = o.getString("next")
            val saved = if (next == OldNotebook.NEVER) null else SavedSchedule(
                com.example.studyheros.domain.SpacedRepetition.Schedule(o.getInt("lv"), java.time.LocalDate.parse(next), o.getBoolean("done")), 0,
            )
            OldCard(o.getString("id"), o.getString("t"), o.getString("m"), "", saved)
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

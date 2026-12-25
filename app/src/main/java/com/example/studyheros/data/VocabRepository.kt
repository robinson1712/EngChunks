package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.data.db.AppDatabase
import com.example.studyheros.data.db.VocabEntity
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import org.json.JSONObject
import java.time.LocalDate

/**
 * Bộ từ vựng (~7 nghìn từ, từ TDict) nằm trong bảng `vocab` của database. Lần đầu mở (hoặc khi vocab.tsv đổi phiên bản)
 * thì đọc vocab.tsv trong assets và ghi vào database; sau đó đọc từ database rồi giữ trong bộ nhớ. Gọi từ luồng nền.
 */
object VocabRepository {
    /** Tăng khi thay vocab.tsv để máy đã cài nạp lại bộ từ. */
    private const val VERSION = 1
    private const val VERSION_KEY = "vocab_version"

    @Volatile private var cache: List<VocabEntry>? = null

    @Volatile private var lessonCache: List<List<VocabEntry>>? = null

    /** ~355 bài học cố định, mỗi bài ~20 từ rải đều chữ cái đầu. */
    fun lessons(context: Context): List<List<VocabEntry>> = lessonCache ?: synchronized(this) {
        lessonCache ?: Vocab.lessons(all(context)).also { lessonCache = it }
    }

    fun all(context: Context): List<VocabEntry> = cache ?: synchronized(this) {
        cache ?: load(context).also { cache = it }
    }

    private fun load(context: Context): List<VocabEntry> {
        val dao = AppDatabase.get(context).vocab()
        val have = dao.meta(VERSION_KEY)?.toIntOrNull() ?: 0
        if (have < VERSION || dao.count() == 0) {
            val parsed = context.assets.open("vocab.tsv").bufferedReader().useLines { Vocab.parse(it) }
            dao.replaceAll(parsed.map(VocabEntity::of), VERSION_KEY, VERSION)
            return parsed
        }
        return dao.all().map { it.toModel() }
    }
}

// shortcut: JSON trong SharedPreferences, chỉ lưu từ đã học (không lưu cả bộ từ); đổi sang Room khi cần đồng bộ.
// Khóa "p2": id là số dòng của bộ từ TDict, không dùng lại tiến độ của bộ từ cũ.
class VocabProgressStore(private val context: Context) {
    private val prefs = AccountStorage.prefs(context, "vocab_progress")

    fun all(): Map<Int, SpacedRepetition.Schedule> {
        val o = JSONObject(prefs.getString("p2", "{}")!!)
        return o.keys().asSequence().associate { k ->
            val a = o.getJSONArray(k)
            k.toInt() to SpacedRepetition.Schedule(a.getInt(0), LocalDate.parse(a.getString(1)), a.getBoolean(2))
        }
    }

    /** Ghi kết quả ôn một từ (từ mới bắt đầu từ lịch ban đầu). */
    fun review(ids: Collection<Int>, correct: Boolean, today: LocalDate) {
        ProgressStore(context).record(0, today) // học từ vựng cũng giữ streak
        val cur = all().toMutableMap()
        ids.forEach { cur[it] = SpacedRepetition.review(cur[it] ?: SpacedRepetition.initial(today), correct, today) }
        val o = JSONObject()
        cur.forEach { (k, s) -> o.put(k.toString(), org.json.JSONArray().put(s.level).put(s.nextReview.toString()).put(s.mastered)) }
        prefs.edit().putString("p2", o.toString()).apply()
    }
}

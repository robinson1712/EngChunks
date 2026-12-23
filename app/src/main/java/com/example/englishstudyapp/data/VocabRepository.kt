package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.Vocab
import com.example.englishstudyapp.domain.VocabEntry
import org.json.JSONObject
import java.time.LocalDate

/** Đọc vocab.tsv trong assets (~7 nghìn từ, từ TDict) một lần rồi giữ trong bộ nhớ. Gọi từ luồng nền. */
object VocabRepository {
    @Volatile private var cache: List<VocabEntry>? = null

    @Volatile private var lessonCache: List<List<VocabEntry>>? = null

    /** ~355 bài học cố định, mỗi bài ~20 từ rải đều chữ cái đầu. */
    fun lessons(context: Context): List<List<VocabEntry>> = lessonCache ?: synchronized(this) {
        lessonCache ?: Vocab.lessons(all(context)).also { lessonCache = it }
    }

    fun all(context: Context): List<VocabEntry> = cache ?: synchronized(this) {
        cache ?: context.assets.open("vocab.tsv").bufferedReader().useLines { Vocab.parse(it) }.also { cache = it }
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

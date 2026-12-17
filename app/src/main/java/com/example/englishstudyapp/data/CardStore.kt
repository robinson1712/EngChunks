package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.Flashcard
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.SpacedRepetition
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// shortcut: JSON trong SharedPreferences thay Room; đủ cho vài trăm thẻ, đổi sang Room khi cần đồng bộ/truy vấn lớn.
class CardStore(context: Context) {
    private val prefs = context.getSharedPreferences("cards", Context.MODE_PRIVATE)

    fun all(): List<Flashcard> {
        val arr = JSONArray(prefs.getString("list", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Flashcard(
                o.getString("id"), o.getString("t"), o.getString("m"), o.getString("topic"),
                SpacedRepetition.Schedule(o.getInt("lv"), LocalDate.parse(o.getString("next")), o.getBoolean("done")),
            )
        }
    }

    fun saveAll(cards: List<Flashcard>) {
        val arr = JSONArray()
        cards.forEach {
            arr.put(JSONObject().put("id", it.id).put("t", it.text).put("m", it.meaning).put("topic", it.topicId)
                .put("lv", it.schedule.level).put("next", it.schedule.nextReview.toString()).put("done", it.schedule.mastered))
        }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    fun upsert(card: Flashcard) {
        val cur = all()
        saveAll(if (cur.any { it.id == card.id }) cur.map { if (it.id == card.id) card else it } else cur + card)
    }

    fun delete(id: String) = saveAll(all().filter { it.id != id })

    /** Thêm cụm vừa học vào sổ tay nếu chưa có. */
    fun addChunks(chunks: List<Chunk>, today: LocalDate) {
        val have = all().map { it.id }.toSet()
        saveAll(all() + chunks.map { Notebook.fromChunk(it, today) }.filter { it.id !in have })
    }
}

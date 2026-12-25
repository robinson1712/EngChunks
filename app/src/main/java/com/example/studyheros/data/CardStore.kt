package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// shortcut: JSON trong SharedPreferences thay Room; đủ cho vài trăm thẻ, đổi sang Room khi cần đồng bộ/truy vấn lớn.
class CardStore(context: Context) {
    private val prefs = AccountStorage.prefs(context, "cards")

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

    fun has(id: String) = all().any { it.id == id }

    /** Lưu từ vựng vào sổ tay nếu chưa có, có rồi thì bỏ ra; trả về true nếu sau đó từ đang có trong sổ tay. */
    fun toggleVocab(e: VocabEntry, today: LocalDate): Boolean {
        val id = Notebook.vocabId(e)
        return if (has(id)) { delete(id); false } else { upsert(Notebook.fromVocab(e, today)); true }
    }
}

package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.SessionResult
import org.json.JSONArray
import org.json.JSONObject

// shortcut: JSON trong SharedPreferences thay Room/Firestore; đổi khi cần truy vấn lịch sử lớn.
class SessionResultStore(private val context: Context) {
    private val prefs = AccountStorage.prefs(context, "session_results")

    fun all(): List<SessionResult> {
        val arr = JSONArray(prefs.getString("list", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SessionResult(
                o.getString("q"), o.getString("t"),
                o.getJSONArray("u").let { a -> (0 until a.length()).map(a::getString) },
                o.getJSONArray("g").let { a -> (0 until a.length()).map(a::getBoolean) },
                o.getInt("xp"), o.getString("d"),
            )
        }
    }

    fun add(r: SessionResult) {
        if (!AccountStorage.canSaveHistory(context)) return // khách không lưu lịch sử
        val arr = JSONArray(prefs.getString("list", "[]"))
        arr.put(JSONObject().put("q", r.questionId).put("t", r.transcript).put("u", JSONArray(r.usedChunkIds))
            .put("g", JSONArray(r.gameResults)).put("xp", r.xp).put("d", r.date))
        prefs.edit().putString("list", arr.toString()).apply()
    }
}

package com.example.studyheros.data.local

import android.content.Context

/** Câu tự trả lời của lượt học vừa xong (để màn Kết quả nhận xét), lưu riêng từng tài khoản, giữ qua xoay màn hình. */
data class LastAnswer(val questionId: String, val answer: String, val chunkIds: List<String>)

object LastAnswerStore {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("last_answer_${AccountStorage.owner(context)}", Context.MODE_PRIVATE)

    fun save(context: Context, a: LastAnswer) = prefs(context).edit()
        .putString("question", a.questionId).putString("answer", a.answer).putString("chunks", a.chunkIds.joinToString(",")).apply()

    fun get(context: Context, questionId: String): LastAnswer? {
        val p = prefs(context)
        if (p.getString("question", null) != questionId) return null
        return LastAnswer(questionId, p.getString("answer", "").orEmpty(), p.getString("chunks", "").orEmpty().split(',').filter { it.isNotEmpty() })
    }
}

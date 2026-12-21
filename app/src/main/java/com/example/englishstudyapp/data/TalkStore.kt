package com.example.englishstudyapp.data

import android.content.Context

/** Các bài giao tiếp đã học xong, lưu trên máy. */
class TalkStore(context: Context) {
    private val prefs = context.getSharedPreferences("talk", Context.MODE_PRIVATE)

    fun done(): Set<String> = prefs.getStringSet("done", emptySet())!!.toSet()

    fun complete(lessonId: String) = prefs.edit().putStringSet("done", done() + lessonId).apply()
}

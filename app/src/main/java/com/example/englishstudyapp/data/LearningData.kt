package com.example.englishstudyapp.data

import android.content.Context
import java.io.File

/** Xoá toàn bộ tiến độ, sổ tay và bản ghi trên máy; giữ nguyên cài đặt nhắc ôn. */
object LearningData {
    // Thêm kho lưu mới thì thêm tên vào đây.
    private val STORES = listOf("cards", "session_results", "session", "talk", "review_log", "vocab_progress")

    fun clear(context: Context) {
        STORES.forEach { context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().apply() }
        File(context.cacheDir, "answer.m4a").delete()
    }
}

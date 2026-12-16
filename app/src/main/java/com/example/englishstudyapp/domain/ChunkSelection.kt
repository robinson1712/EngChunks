package com.example.englishstudyapp.domain

/** Chọn 1–3 cụm muốn học: bấm lần nữa để bỏ chọn, đủ 3 thì không thêm được. */
object ChunkSelection {
    const val MAX = 3
    fun toggle(selected: Set<String>, id: String): Set<String> = when {
        id in selected -> selected - id
        selected.size >= MAX -> selected
        else -> selected + id
    }
}

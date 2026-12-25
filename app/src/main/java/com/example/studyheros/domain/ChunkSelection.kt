package com.example.studyheros.domain

/** Chọn 3–6 cụm muốn học: bấm lần nữa để bỏ chọn, đủ 6 thì không thêm được, chưa đủ 3 thì chưa bắt đầu được. */
object ChunkSelection {
    const val MIN = 3
    const val MAX = 6
    fun toggle(selected: Set<String>, id: String): Set<String> = when {
        id in selected -> selected - id
        selected.size >= MAX -> selected
        else -> selected + id
    }

    fun canStart(selected: Collection<String>): Boolean = selected.size in MIN..MAX
}

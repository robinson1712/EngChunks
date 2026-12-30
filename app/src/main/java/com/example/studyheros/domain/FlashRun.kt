package com.example.studyheros.domain

import java.io.Serializable

/**
 * Một phiên flashcard: id các thẻ theo thứ tự học (kể cả thẻ xếp lại cuối) và kết quả chấm ở từng vị trí, null = chưa chấm.
 * Người học lướt tới lui tuỳ ý nên kết quả gắn với vị trí. Serializable để giữ được khi xoay màn hình.
 */
data class FlashRun(val ids: List<String>, val grades: List<Boolean?> = ids.map { null }) : Serializable {
    val graded get() = grades.count { it != null }
    val remembered get() = grades.count { it == true }

    /**
     * Chấm thẻ ở vị trí [index]; "chưa nhớ" thì xếp lại cuối phiên. Vị trí đã chấm thì giữ nguyên kết quả cũ.
     * [once] = thẻ chỉ quay lại đúng một lần (bộ thẻ tự tạo, AC-22), ngược lại quay lại đến khi nhớ.
     */
    fun grade(index: Int, ok: Boolean, once: Boolean): FlashRun {
        if (grades[index] != null) return this
        val id = ids[index]
        val marked = grades.toMutableList().also { it[index] = ok }
        val again = !ok && if (once) ids.count { it == id } == 1 else id !in ids.drop(index + 1)
        return if (again) FlashRun(ids + id, marked + null) else copy(grades = marked)
    }

    /** Bỏ các thẻ không còn trong [left] (bị xoá giữa phiên). */
    fun keep(left: Set<String>): FlashRun {
        val at = ids.indices.filter { ids[it] in left }
        return FlashRun(at.map { ids[it] }, at.map { grades[it] })
    }
}

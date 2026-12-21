package com.example.englishstudyapp.domain

/** Phần tính toán nhỏ của "Học cùng Giọt": đổi gợi ý và khay từ khoá. */
object GiotPicks {
    const val PAGE = 4
    const val MAX_KEYWORDS = 8

    /** Nhóm ý thứ [page] (vòng lại từ đầu khi hết). */
    fun <T> page(ideas: List<T>, page: Int): List<T> =
        if (ideas.size <= PAGE) ideas else List(PAGE) { ideas[(page * PAGE + it) % ideas.size] }

    /** Từ khoá của các ý đã chọn, bỏ trùng (không phân biệt hoa thường), tối đa [MAX_KEYWORDS]. */
    fun keywords(chosen: List<List<String>>): List<String> = chosen.flatten().distinctBy { it.lowercase() }.take(MAX_KEYWORDS)
}

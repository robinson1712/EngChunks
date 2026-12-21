package com.example.englishstudyapp.domain

import kotlin.math.sin

/** Bản đồ hành trình: không khoá trạm nào, chỉ gợi ý trạm tiếp theo. */
object Journey {
    /** Trạm chưa học đầu tiên theo thứ tự đi; học hết thì là trạm cuối. */
    fun suggested(ids: List<String>, done: Set<String>): String? = ids.firstOrNull { it !in done } ?: ids.lastOrNull()

    /** Độ lệch ngang (-1..1) của đường mòn tại vị trí [t]; t nguyên là tâm một trạm. */
    fun sway(t: Float): Float = sin(t * 0.95f + 0.6f)
}

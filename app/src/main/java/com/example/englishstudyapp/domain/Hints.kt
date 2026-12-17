package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk

/** Gợi ý 3 mức: 1 nghĩa, 2 chữ cái đầu mỗi từ, 3 câu mẫu. Ghi nhận mức cao nhất đã dùng cho từng cụm. */
data class HintState(val levels: Map<String, Int> = emptyMap()) {
    fun level(chunkId: String) = levels[chunkId] ?: 0
    val anyUsed get() = levels.isNotEmpty()
    fun next(chunkId: String) = copy(levels = levels + (chunkId to minOf(level(chunkId) + 1, MAX)))

    companion object {
        const val MAX = 3

        fun text(c: Chunk, level: Int): String = when (level) {
            0 -> ""
            1 -> c.meaning
            2 -> c.text.split(' ').filter { it.isNotEmpty() }.joinToString(" ") { it.first() + "_".repeat(it.length - 1) }
            else -> c.example
        }
    }
}

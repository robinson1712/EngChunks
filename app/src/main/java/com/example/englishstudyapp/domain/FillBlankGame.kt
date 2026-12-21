package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk

/** Trò điền từ: câu ví dụ bị khuyết đúng cụm; người học chọn cụm đúng trong danh sách đáp án. */
data class FillBlankState(val chunks: List<Chunk>, val index: Int = 0, val mistakes: Int = 0, val solved: Boolean = false) {
    val current get() = chunks[index]
    val finished get() = index >= chunks.size
    val correctWithoutHint get() = mistakes == 0

    /** Câu ví dụ với cụm được thay bằng ____ (khớp theo biến thể, không phân biệt hoa thường). */
    val sentence: String get() = ChunkMatcher.blank(current)

    fun pick(chunkId: String) =
        if (solved) this
        else if (chunkId == current.id) copy(solved = true)
        else copy(mistakes = mistakes + 1)

    fun next() = copy(index = index + 1, solved = false)
}

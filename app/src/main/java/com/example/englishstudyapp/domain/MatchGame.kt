package com.example.englishstudyapp.domain

/** Trò chơi nối cụm với nghĩa. [answer] nhận id cụm bên trái và id cụm mà nghĩa bên phải thuộc về. */
data class MatchState(val total: Int, val matched: Set<String> = emptySet(), val mistakes: Int = 0) {
    val done get() = matched.size == total
    val correctWithoutHint get() = mistakes == 0

    fun answer(chunkId: String, meaningOfChunkId: String) =
        if (chunkId in matched) this
        else if (chunkId == meaningOfChunkId) copy(matched = matched + chunkId)
        else copy(mistakes = mistakes + 1)
}

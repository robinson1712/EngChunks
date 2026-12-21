package com.example.englishstudyapp.data

data class Topic(val id: String, val name: String, val emoji: String, val order: Int)

data class Question(val id: String, val topicId: String, val text: String, val chunkIds: List<String>, val textVi: String = "", val part: Int = 1, val sampleSimple: String = "", val sampleStrong: String = "",
    val ideas: List<String> = emptyList(), val reasonFrame: String = "", val exampleFrame: String = "",
)

/** [variants]: extra surface forms (irregular verbs) used when matching speech, e.g. "took a break". */
data class Chunk(
    val id: String,
    val topicId: String,
    val text: String,
    val meaning: String,
    val example: String,
    val variants: List<String> = emptyList(),
    /** Một từ trong câu ví dụ để khoét ra, cùng các từ hay bị dùng nhầm. */
    val blankWord: String = "",
    val blankWrong: List<String> = emptyList(),
)

package com.example.studyheros.data

data class Topic(val id: String, val name: String, val emoji: String, val order: Int)

data class Question(val id: String, val topicId: String, val text: String, val chunkIds: List<String>)

/** [variants]: extra surface forms (irregular verbs) used when matching speech, e.g. "took a break". */
data class Chunk(
    val id: String,
    val topicId: String,
    val text: String,
    val meaning: String,
    val example: String,
    val variants: List<String> = emptyList(),
    /** Nghĩa tiếng Việt của cả câu [example]. */
    val exampleVi: String = "",
)

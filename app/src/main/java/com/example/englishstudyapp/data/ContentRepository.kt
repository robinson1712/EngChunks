package com.example.englishstudyapp.data

/** In-memory content source; swap the body for Firestore later without touching the UI. */
object ContentRepository {
    fun topics(): List<Topic> = SeedData.topics.sortedBy { it.order }
    fun questions(topicId: String): List<Question> = SeedData.questions.filter { it.topicId == topicId }
    fun question(id: String): Question? = SeedData.questions.find { it.id == id }
    fun chunks(question: Question): List<Chunk> {
        val byId = SeedData.chunks.associateBy { it.id }
        return question.chunkIds.mapNotNull { byId[it] }
    }
}

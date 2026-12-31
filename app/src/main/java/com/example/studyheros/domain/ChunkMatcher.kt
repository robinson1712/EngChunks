package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Khớp cụm trong lời nói theo biến thể (stay/stayed/staying focused). */
object ChunkMatcher {
    private val BE_FORMS = listOf("be", "am", "is", "are", "was", "were", "been", "being")

    fun normalize(s: String) = s.lowercase().replace(Regex("[^a-z0-9' ]"), " ").replace(Regex("\\s+"), " ").trim()

    // Trả về mọi dạng được tính là đã dùng cụm: chia đuôi từ đầu tiên (be thì dùng các dạng của be), biến thể khai báo sẵn và cụm gốc
    fun variantsOf(c: Chunk): Set<String> {
        val words = normalize(c.text).split(' ')
        val first = words.first()
        val rest = words.drop(1).joinToString(" ")
        val forms = if (first == "be") BE_FORMS else listOf(
            first, first + "s", first + "es",
            if (first.endsWith("e")) first + "d" else first + "ed",
            (if (first.endsWith("e")) first.dropLast(1) else first) + "ing",
        )
        return (forms.map { "$it $rest".trim() } + c.variants.map(::normalize) + normalize(c.text)).toSet()
    }

    // Trả về các cụm xuất hiện trong lời nói, khớp nguyên từ
    fun usedChunks(transcript: String, chunks: List<Chunk>): List<Chunk> {
        val padded = " ${normalize(transcript)} "
        return chunks.filter { c -> variantsOf(c).any { padded.contains(" $it ") } }
    }
}

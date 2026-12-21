package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk

/** Khớp cụm trong lời nói theo biến thể (stay/stayed/staying focused) và kiểm tra độ dài lời đáp. */
object ChunkMatcher {
    private val BE_FORMS = listOf("be", "am", "is", "are", "was", "were", "been", "being")

    fun normalize(s: String) = s.lowercase().replace(Regex("[^a-z0-9' ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun wordCount(s: String) = normalize(s).split(' ').count { it.isNotEmpty() }

    /** Số câu: tách theo . ! ? xuống dòng; lời nói không dấu câu tính là 1 câu. */
    fun sentenceCount(s: String) = s.split(Regex("[.!?\\n]+")).count { it.isNotBlank() }

    fun lengthOk(s: String) = sentenceCount(s) in 2..4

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

    fun usedChunks(transcript: String, chunks: List<Chunk>): List<Chunk> {
        val padded = " ${normalize(transcript)} "
        return chunks.filter { c -> variantsOf(c).any { padded.contains(" $it ") } }
    }

    /** Vị trí của cụm trong [sentence] (khớp theo biến thể, không phân biệt hoa thường), null nếu không có. */
    fun span(sentence: String, c: Chunk): IntRange? = variantsOf(c).sortedByDescending { it.length }.firstNotNullOfOrNull { f ->
        // Dạng đã chuẩn hoá mất dấu gạch nối, nên khoảng trắng khớp cả "close-knit".
        val words = f.split(' ').joinToString("[ -]") { Regex.escape(it) }
        Regex("\\b$words\\b", RegexOption.IGNORE_CASE).find(sentence)?.range
    }

    /** Câu ví dụ với cụm được thay bằng ____. */
    fun blank(c: Chunk): String = span(c.example, c)?.let { c.example.replaceRange(it, "____") } ?: c.example
}

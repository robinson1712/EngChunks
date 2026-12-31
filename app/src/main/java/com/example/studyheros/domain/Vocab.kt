package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import java.text.Normalizer
import java.util.zip.CRC32

/**
 * Một từ/cụm trong phần Flash card: cụm của chủ đề ([chunkId] khác null) hoặc từ trong bài học người học tự tạo.
 * [id] là khoá của tiến độ ôn (xem [VocabIds]).
 */
data class VocabEntry(
    val id: Int, val word: String, val meaning: String,
    val example: String = "", val chunkId: String? = null, val topicId: String = "",
    /** Nghĩa tiếng Việt của cả câu [example]. */
    val exampleVi: String = "",
    /** Id thẻ khi từ này là một thẻ đang học trong Sổ tay: kết quả ghi vào lịch của thẻ, còn [id] chỉ là vị trí trong lượt học. */
    val cardId: String? = null,
) {
    /** Dạng cụm để dùng chung trò nối và gợi ý của phần bài học. */
    fun toChunk() = Chunk(id.toString(), topicId, word, meaning, example.ifEmpty { word }, exampleVi = exampleVi)

    companion object {
        fun of(c: Chunk) = VocabEntry(VocabIds.ofChunk(c.id), c.text, c.meaning, c.example, c.id, c.topicId, c.exampleVi)
    }
}

/**
 * Tiến độ ôn lưu theo số nguyên (cả trên Firestore), nên id cụm được đổi thành số cố định, giống nhau trên mọi máy.
 * Ba khoảng tách nhau: dưới 2^30 là bộ từ cũ (đã bỏ), rồi cụm chủ đề, rồi từ người học tự thêm.
 */
object VocabIds {
    /** Id nhỏ nhất đang dùng; nhỏ hơn là từ của bộ cũ. */
    const val FIRST = 0x40000000
    private const val CHUNK = FIRST
    private const val OWN = 0x60000000
    private const val MASK = 0x1FFFFFFF

    /** CRC32 chứ không dùng hashCode: id cụm rất ngắn ("w1", "te12") nên hashCode bị trùng. */
    fun ofChunk(chunkId: String): Int = CHUNK or (CRC32().apply { update(chunkId.toByteArray()) }.value.toInt() and MASK)

    /** Id của từ tự thêm khi nó đi qua chuỗi trò chơi dưới dạng cụm ([VocabEntry.toChunk]); null nếu [chunkId] là cụm của chủ đề. */
    fun ownOf(chunkId: String): Int? = chunkId.toIntOrNull()?.takeIf { it >= OWN }

    fun newOwn(): Int = OWN or (kotlin.random.Random.nextInt() and MASK)
}

object Vocab {
    /** Chuẩn hóa để so chữ gõ: bỏ hoa/thường, dấu phụ, dấu câu; gạch nối thành khoảng trắng. */
    private val MARKS = Regex("\\p{Mn}+")
    private val DASHES = Regex("[-–]")
    private val PUNCT = Regex("[^\\p{L}\\p{N} ]")
    private val SPACES = Regex("\\s+")

    fun normalize(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(MARKS, "").lowercase()
        .replace(DASHES, " ").replace(PUNCT, "")
        .replace(SPACES, " ").trim()

    /** Đúng nếu khớp từ đích hoặc một từ khác cùng nghĩa ([alternatives]). */
    fun isCorrect(input: String, entry: VocabEntry, alternatives: List<VocabEntry> = emptyList()): Boolean {
        val typed = input.trim()
        if (typed.isEmpty()) return false
        val n = normalize(typed)
        return (listOf(entry) + alternatives).any {
            val w = normalize(it.word)
            // từ chỉ gồm ký hiệu ("?!", "+") chuẩn hoá ra rỗng nên phải so y nguyên
            if (w.isEmpty()) typed == it.word.trim() else w == n
        }
    }

    /** Tìm theo từ tiếng Anh (không phân biệt dấu/hoa thường) hoặc nghĩa; từ bắt đầu bằng [query] xếp trước. */
    fun search(all: List<VocabEntry>, query: String, limit: Int): List<VocabEntry> {
        val word = normalize(query)
        val meaning = query.trim().lowercase()
        if (meaning.isEmpty()) return emptyList()
        return all.mapNotNull { e ->
            val w = e.word.lowercase()
            val rank = when {
                word.isNotEmpty() && w == word -> 0
                word.isNotEmpty() && w.startsWith(word) -> 1
                word.isNotEmpty() && word in normalize(w) -> 2
                meaning in e.meaning.lowercase() -> 3
                else -> return@mapNotNull null
            }
            rank to e
        }.sortedBy { it.first }.take(limit).map { it.second }
    }

    /** Chia [words] thành các vòng nối ≤ [size] cặp, không có hai từ trùng nghĩa trong cùng vòng. */
    fun rounds(words: List<VocabEntry>, size: Int = 5): List<List<VocabEntry>> {
        val rounds = ArrayList<ArrayList<VocabEntry>>()
        for (w in words) {
            val r = rounds.firstOrNull { it.size < size && it.none { o -> o.meaning == w.meaning } }
            if (r != null) r += w else rounds += arrayListOf(w)
        }
        return rounds
    }
}

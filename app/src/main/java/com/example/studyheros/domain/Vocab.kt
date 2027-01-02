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
    /** Các dạng khác của cụm chủ đề ([Chunk.variants]), để tìm được cụm trong câu ví dụ; từ tự thêm thì rỗng. */
    val variants: List<String> = emptyList(),
) {
    /** Dạng cụm để dùng chung trò nối và gợi ý của phần bài học. */
    fun toChunk() = Chunk(id.toString(), topicId, word, meaning, example.ifEmpty { word }, variants, exampleVi)

    companion object {
        fun of(c: Chunk) = VocabEntry(VocabIds.ofChunk(c.id), c.text, c.meaning, c.example, c.id, c.topicId, c.exampleVi, c.variants)
    }
}

/**
 * Tiến độ ôn lưu theo số nguyên (cả trên Firestore), nên id cụm được đổi thành số cố định, giống nhau trên mọi máy.
 * Các khoảng tách nhau: dưới 2^30 là dữ liệu cũ không còn dùng (xem [ofCard]), rồi cụm chủ đề, rồi từ người học tự thêm.
 */
object VocabIds {
    /** Id nhỏ nhất đang dùng; nhỏ hơn là từ của bộ cũ. */
    const val FIRST = 0x40000000
    private const val CHUNK = FIRST
    private const val OWN = 0x60000000
    private const val CARD = 0x20000000
    private const val MASK = 0x1FFFFFFF

    /** CRC32 chứ không dùng hashCode: id cụm rất ngắn ("w1", "te12") nên hashCode bị trùng. */
    fun ofChunk(chunkId: String): Int = CHUNK or (crc(chunkId) and MASK)

    private fun crc(s: String) = CRC32().apply { update(s.toByteArray()) }.value.toInt()

    /** Id của từ tự thêm khi nó đi qua chuỗi trò chơi dưới dạng cụm ([VocabEntry.toChunk]); null nếu [chunkId] là cụm của chủ đề. */
    fun ownOf(chunkId: String): Int? = chunkId.toIntOrNull()?.takeIf { it >= OWN }

    /**
     * Số ứng với id một thẻ của bản cũ, chỉ còn dùng để đọc dữ liệu cũ ([OldNotebook]): thẻ của cụm chủ đề là [ofChunk], thẻ của từ
     * bài tự tạo và của bộ từ cũ là chính id từ (nên vẫn khớp dòng tiến độ của từ đó), thẻ khác là CRC32 trong khoảng riêng từ 2^29
     * tới dưới 2^30.
     */
    fun ofCard(cardId: String): Int = when {
        cardId.startsWith("chunk-") -> ofChunk(cardId.removePrefix("chunk-"))
        else -> cardId.takeIf { it.startsWith("vocab-") }?.removePrefix("vocab-")?.toIntOrNull()?.takeIf { it >= 0 }
            ?: (CARD or (crc(cardId) and MASK))
    }

    fun newOwn(): Int = asOwn(kotlin.random.Random.nextInt())

    /** Đưa [number] vào khoảng id của từ tự thêm; cùng một số luôn ra cùng một id. */
    fun asOwn(number: Int): Int = OWN or (number and MASK)
}

object Vocab {
    /** Id các cụm đã có lịch ôn trong [chunks]; [practiced] = id các từ có tiến độ. */
    fun learnedChunks(chunks: List<Chunk>, practiced: Set<Int>): Set<String> =
        // từ tự thêm đi qua chuỗi trò chơi giữ lịch theo chính id từ, không theo CRC của cụm
        chunks.filter { (VocabIds.ownOf(it.id) ?: VocabIds.ofChunk(it.id)) in practiced }.map { it.id }.toSet()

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

    /**
     * Chia [words] thành các vòng nối ≤ [size] cặp, không có hai từ trùng nghĩa trong cùng vòng. Số vòng ít nhất có thể và chia
     * đều, để không có vòng lẻ một cặp khi người học bỏ bớt từ.
     */
    fun rounds(words: List<VocabEntry>, size: Int = 5): List<List<VocabEntry>> {
        val rounds = MutableList((words.size + size - 1) / size) { ArrayList<VocabEntry>() }
        for (w in words) {
            val r = rounds.filter { it.size < size && it.none { o -> o.meaning == w.meaning } }.minByOrNull { it.size }
            if (r != null) r += w else rounds += arrayListOf(w)
        }
        return rounds
    }

    /** Nghĩa để so hai từ có trùng nghĩa không: không kể hoa/thường và khoảng trắng thừa. */
    fun meaningKey(w: VocabEntry): String = MyLessonForm.clean(w.meaning).lowercase()

    /** Với mỗi từ trong [words]: các từ khác trong [all] có cùng nghĩa ([meaningKey]), gõ chúng cũng đúng. */
    fun sameMeaning(words: List<VocabEntry>, all: List<VocabEntry>): Map<Int, List<VocabEntry>> {
        val byMeaning = all.groupBy(::meaningKey)
        return words.associate { w -> w.id to byMeaning[meaningKey(w)].orEmpty().filter { it.id != w.id } }
    }
}

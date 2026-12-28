package com.example.studyheros.domain

import java.text.Normalizer
import java.time.LocalDate
import java.util.Random

/** Một từ/cụm trong sổ tay từ vựng; [id] là số dòng trong vocab.tsv (ổn định miễn file chỉ thêm cuối). */
data class VocabEntry(val id: Int, val word: String, val pos: String, val ipa: String, val meaning: String)

object Vocab {
    /** Mỗi dòng: từ \t loại từ \t phiên âm \t nghĩa. Dòng hỏng bị bỏ qua. */
    fun parse(lines: Sequence<String>): List<VocabEntry> = lines.mapIndexedNotNull { i, line ->
        val p = line.split('\t')
        if (p.size < 4 || p[0].isBlank() || p[3].isBlank()) null else VocabEntry(i, p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim())
    }.toList()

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

    const val LESSON_SIZE = 20

    /** Chữ cái đầu (A–Z, có bỏ dấu) của từ; ký tự khác chữ cái gom vào '#'. */
    fun firstLetter(word: String): Char = normalize(word).firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'

    /**
     * Chia từ vựng thành các bài ~[size] từ (21 từ ở vài bài đầu nếu không chia hết), ổn định giữa các lần chạy nhờ [seed].
     * Xáo trộn rồi sắp theo chữ cái đầu và chia vòng tròn nên mỗi chữ cái rải đều: số từ cùng chữ cái đầu giữa hai bài chênh nhau tối đa 1.
     * Thứ tự từ trong bài được xáo lại.
     */
    fun lessons(all: List<VocabEntry>, size: Int = LESSON_SIZE, seed: Long = 42): List<List<VocabEntry>> {
        val count = maxOf(1, all.size / size)
        val rnd = Random(seed)
        val buckets = List(count) { ArrayList<VocabEntry>() }
        // Tính chữ cái đầu một lần cho mỗi từ (sắp xếp ổn định nên kết quả giữ nguyên so với trước).
        all.shuffled(rnd).map { firstLetter(it.word) to it }.sortedBy { it.first }.forEachIndexed { i, (_, e) -> buckets[i % count] += e }
        return buckets.map { it.shuffled(rnd) }
    }

    /** Chia [words] thành các vòng nối ≤ [size] cặp, không có hai từ trùng nghĩa trong cùng vòng. */
    fun rounds(words: List<VocabEntry>, size: Int = 5): List<List<VocabEntry>> = rounds(words, size) { it.meaning }

    /** Như trên cho mọi loại mục; [meaning] = khoá nghĩa dùng để tách các mục trùng nghĩa. */
    fun <T> rounds(words: List<T>, size: Int, meaning: (T) -> String): List<List<T>> {
        val rounds = ArrayList<ArrayList<T>>()
        for (w in words) {
            val r = rounds.firstOrNull { it.size < size && it.none { o -> meaning(o) == meaning(w) } }
            if (r != null) r += w else rounds += arrayListOf(w)
        }
        return rounds
    }

    /**
     * Chọn [n] từ cho một phiên: ưu tiên từ đến hạn ôn, rồi từ chưa học (xáo trộn); bỏ từ "Đã thuộc".
     * Nếu [distinctMeanings] thì không chọn hai từ trùng nghĩa (cần cho trò nối).
     */
    fun pick(
        all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        n: Int, rnd: Random = Random(), distinctMeanings: Boolean = false,
    ): List<VocabEntry> {
        val due = all.filter { progress[it.id]?.let { s -> SpacedRepetition.isDue(s, today) } == true }.shuffled(rnd)
        val fresh = all.filter { it.id !in progress }.shuffled(rnd)
        val seen = HashSet<String>()
        return (due + fresh).filter { !distinctMeanings || seen.add(it.meaning) }.take(n)
    }
}

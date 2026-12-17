package com.example.englishstudyapp.domain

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
    fun normalize(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").lowercase()
        .replace(Regex("[-–]"), " ").replace(Regex("[^\\p{L}\\p{N} ]"), "")
        .replace(Regex("\\s+"), " ").trim()

    /** Đúng nếu khớp từ đích hoặc một từ khác cùng nghĩa ([alternatives]). */
    fun isCorrect(input: String, entry: VocabEntry, alternatives: List<VocabEntry> = emptyList()): Boolean {
        val n = normalize(input)
        return n.isNotEmpty() && (listOf(entry) + alternatives).any { normalize(it.word) == n }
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

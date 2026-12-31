package com.example.studyheros.domain

enum class SpeechGrade(val label: String) { FAIL("Không đạt"), PASS("Đạt"), FAIR("Khá"), GOOD("Tốt"), EXCELLENT("Xuất sắc") }

/** [wrong]: số chữ sai so với câu mẫu; [percent]: tỷ lệ chữ đúng 0–100; [wrongRanges]: vị trí ký tự các chữ nói sai trong câu đã nói. */
data class SpeechScore(val wrong: Int, val total: Int, val percent: Int, val grade: SpeechGrade, val wrongRanges: List<IntRange> = emptyList())

/** Chấm lời đọc theo số chữ sai: 0 = xuất sắc, 1 = tốt, 2 = khá, 3 = đạt, còn lại = không đạt. */
object SpeechScorer {
    private class Token(val range: IntRange, val norm: String)

    // gạch nối cũng tách chữ: bộ nhận dạng thường viết "well known" cho "well-known"
    private fun tokens(s: String) = Regex("[^\\s\\-–]+").findAll(s)
        .map { Token(it.range, it.value.lowercase().replace(Regex("[^a-z0-9']"), "")) }
        .filter { it.norm.isNotEmpty() }.toList()

    fun score(reference: String, spoken: String): SpeechScore {
        val ref = tokens(reference).map { it.norm }
        val got = tokens(spoken)
        val n = ref.size
        val m = got.size
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i
        for (j in 0..m) d[0][j] = j
        for (i in 1..n) for (j in 1..m)
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (ref[i - 1] == got[j - 1].norm) 0 else 1)
        // lần ngược để tìm chữ nói bị nhầm hoặc thừa
        val bad = mutableListOf<IntRange>()
        var i = n; var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && d[i][j] == d[i - 1][j - 1] + (if (ref[i - 1] == got[j - 1].norm) 0 else 1) -> {
                    if (ref[i - 1] != got[j - 1].norm) bad += got[j - 1].range
                    i--; j--
                }
                j > 0 && d[i][j] == d[i][j - 1] + 1 -> { bad += got[j - 1].range; j-- }
                else -> i--
            }
        }
        val wrong = d[n][m]
        val total = maxOf(n, 1)
        val percent = Math.round((total - wrong).coerceAtLeast(0) * 100.0 / total).toInt()
        val grade = when (wrong) { 0 -> SpeechGrade.EXCELLENT; 1 -> SpeechGrade.GOOD; 2 -> SpeechGrade.FAIR; 3 -> SpeechGrade.PASS; else -> SpeechGrade.FAIL }
        return SpeechScore(wrong, n, percent, grade, bad.sortedBy { it.first })
    }
}

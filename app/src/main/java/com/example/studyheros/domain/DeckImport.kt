package com.example.studyheros.domain

/** Nội dung một thẻ sắp tạo (chưa có id và lịch ôn). */
data class CardDraft(val text: String, val meaning: String, val example: String = "")

enum class SkipReason(val label: String) {
    NO_SEPARATOR("không có dấu tách"),
    MISSING_SIDE("thiếu một mặt"),
    TOO_LONG("quá dài"),
    DUPLICATE("trùng"),
}

/** Dòng bị bỏ qua; [line] đếm từ 1 theo văn bản đã dán, tính cả dòng trống. */
data class SkippedLine(val line: Int, val reason: SkipReason)

/** Kết quả đọc văn bản dán vào. [overflow] = số thẻ hợp lệ không nhận được vì bộ đã đủ [Decks.MAX_CARDS]. */
data class ImportPreview(val cards: List<CardDraft>, val skipped: List<SkippedLine>, val overflow: Int)

/** Đọc danh sách "mặt trước – mặt sau" người dùng dán vào, mỗi dòng một thẻ (AC-11 đến AC-16). */
object DeckImport {
    /** [existing] = thẻ đang có trong bộ, để bỏ thẻ trùng và tính chỗ còn lại. */
    fun parse(input: String, existing: List<Flashcard>): ImportPreview {
        val seen = existing.mapTo(HashSet()) { Decks.key(it.text) }
        val room = (Decks.MAX_CARDS - existing.size).coerceAtLeast(0)
        val cards = ArrayList<CardDraft>()
        val skipped = ArrayList<SkippedLine>()
        var overflow = 0
        input.lines().forEachIndexed { i, line ->
            if (line.isBlank() || line.trimStart().startsWith('#')) return@forEachIndexed
            val p = split(line)?.map { it.trim() }
            val reason = when {
                p == null -> SkipReason.NO_SEPARATOR
                p[0].isEmpty() || p[1].isEmpty() -> SkipReason.MISSING_SIDE
                p[0].length > Decks.MAX_TEXT || p[1].length > Decks.MAX_MEANING || p[2].length > Decks.MAX_EXAMPLE -> SkipReason.TOO_LONG
                !seen.add(Decks.key(p[0])) -> SkipReason.DUPLICATE
                else -> null
            }
            when {
                reason != null -> skipped += SkippedLine(i + 1, reason)
                cards.size >= room -> overflow++
                else -> cards += CardDraft(p!![0].replace(SPACES, " "), p[1], p[2])
            }
        }
        return ImportPreview(cards, skipped, overflow)
    }

    private val SPACES = Regex("\\s+")

    // thứ tự ưu tiên của dấu tách khi không có tab; ";" xếp cuối vì hay nằm trong nghĩa
    private val SEPARATORS = listOf(Regex("\\s[-–—]\\s"), Regex(":"), Regex(";"))

    /**
     * Tách một dòng thành [mặt trước, mặt sau, ví dụ]; null = không có dấu tách. Làm trên dòng chưa trim để
     * "apple - " được hiểu là thiếu mặt sau. Chỉ dòng tách bằng tab mới có cột ví dụ.
     */
    private fun split(line: String): List<String>? {
        if ('\t' in line) {
            val p = line.split('\t')
            return listOf(p[0], p[1], p.getOrElse(2) { "" })
        }
        val sep = SEPARATORS.firstNotNullOfOrNull { it.find(line) } ?: return null
        return listOf(line.substring(0, sep.range.first), line.substring(sep.range.last + 1), "")
    }
}

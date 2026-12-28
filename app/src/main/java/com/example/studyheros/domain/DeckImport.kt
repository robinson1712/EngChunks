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
    fun parse(input: String, existing: List<Flashcard>): ImportPreview = TODO()
}

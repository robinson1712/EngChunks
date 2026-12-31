package com.example.studyheros.domain

/**
 * Bỏ tick từ không muốn học ở một bài Flash card. Giữ id các từ bị bỏ chứ không phải các từ được chọn, để từ mới thêm vào bài
 * tự được tick.
 */
object WordPick {
    /** Bỏ tick xong phải còn ít nhất chừng này từ để học. */
    const val MIN = 3

    /** Bài đủ dài để bỏ bớt từ; ngắn hơn thì luôn học cả bài. */
    fun canSkip(words: List<VocabEntry>): Boolean = words.size > MIN

    /** Các từ của bài sẽ học, giữ thứ tự. Còn dưới [MIN] từ (bài ngắn, hoặc bài bị sửa sau khi bỏ tick) thì học cả bài. */
    fun picked(words: List<VocabEntry>, skipped: Set<Int>): List<VocabEntry> =
        words.filterNot { it.id in skipped }.takeIf { it.size >= MIN } ?: words

    /**
     * Tick hoặc bỏ tick từ [id] của bài; trả về id các từ bị bỏ sau đó, chỉ gồm từ còn trong bài. null nếu bỏ thêm thì còn dưới
     * [MIN] từ. Tính từ trạng thái đang hiện ([picked]), không phải từ [skipped] thô.
     */
    fun toggle(words: List<VocabEntry>, skipped: Set<Int>, id: Int): Set<Int>? {
        val on = picked(words, skipped).mapTo(HashSet()) { it.id }
        val off = words.map { it.id }.filterNot { it in on }.toSet()
        return when {
            id in off -> off - id
            id !in on -> off
            else -> (off + id).takeIf { on.size > MIN }
        }
    }
}

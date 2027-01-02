package com.example.studyheros.domain

/**
 * Bỏ tick từ chưa muốn ôn ở nhánh App gợi ý. Giữ id các từ bị bỏ chứ không phải các từ được chọn, để từ mới đến hạn tự được tick.
 * Khác [WordPick] của Flash card: bỏ hết cũng được, vì lượt ôn đã có từ đệm. AC ở docs/ac/109-chon-tu-can-on.md.
 */
object DuePick {
    /** Các từ trong [due] sẽ ôn, giữ thứ tự. */
    fun picked(due: List<ReviewItem>, skipped: Set<Int>): List<ReviewItem> = due.filterNot { it.word.id in skipped }

    /** Tick hoặc bỏ tick từ [id]; trả về [skipped] mới. Từ đã bỏ mà tạm hết đến hạn vẫn được nhớ. [id] không có trong [due] thì không đổi gì. */
    fun toggle(due: List<ReviewItem>, skipped: Set<Int>, id: Int): Set<Int> = when {
        due.none { it.word.id == id } -> skipped
        id in skipped -> skipped - id
        else -> skipped + id
    }

    /** Nút "Chọn tất cả" / "Bỏ chọn tất cả": đang có từ trong [due] bị bỏ thì tick lại hết, không thì bỏ hết. Chỉ đụng tới từ trong [due]. */
    fun toggleAll(due: List<ReviewItem>, skipped: Set<Int>): Set<Int> {
        val ids = due.mapTo(HashSet()) { it.word.id }
        return if (ids.any { it in skipped }) skipped - ids else skipped + ids
    }
}

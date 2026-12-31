package com.example.studyheros.domain

/** Một bản lịch đang lưu và lúc ghi (mili giây). */
data class SavedSchedule(val schedule: SpacedRepetition.Schedule, val at: Long)

/** Một thẻ chưa xoá của Sổ tay cũ. [saved] = null khi thẻ chưa học lần nào. */
data class OldCard(val id: String, val text: String, val meaning: String, val example: String, val saved: SavedSchedule?)

/**
 * Chuyển dữ liệu của Sổ tay (đã bỏ ở việc 90) sang chỗ mới: lịch ôn vào tiến độ của từ, thẻ chỉ có trong Sổ tay thành bài học tự tạo.
 * Dùng chung cho ba nơi còn thẻ cũ: bảng cards khi nâng lên Room v11, SharedPreferences đời đầu, và Firestore ở lần đồng bộ đầu tiên.
 * AC ở docs/ac/90-bo-so-tay.md.
 */
object OldNotebook {
    /** Tên bài học chứa các thẻ chỉ có trong Sổ tay; bài thứ hai trở đi thêm " (2)", " (3)"… */
    const val LESSON_TITLE = "Từ trong Sổ tay cũ"

    /** Id câu hỏi của lượt học thẻ Sổ tay còn dở trong database cũ. */
    const val QUESTION_ID = "notebook"

    /** Ngày ôn mà bản cũ ghi cho thẻ chưa học lần nào. */
    const val NEVER = "9999-12-31"

    /**
     * Kết quả chuyển. [progress] = các dòng tiến độ cần ghi, chỉ gồm dòng mới hoặc đổi. [lessons] = nội dung từng bài mới, mỗi bài không
     * quá [MyLessonForm.MAX_WORDS] từ. [renamed] = số cũ của thẻ ([VocabIds.ofCard]) và id từ mới, chỉ gồm thẻ mà hai số khác nhau.
     */
    data class Moved(
        val progress: Map<Int, SavedSchedule> = emptyMap(),
        val lessons: List<List<VocabEntry>> = emptyList(),
        val renamed: Map<Int, Int> = emptyMap(),
    )

    /** Tên bài thứ [index] (đếm từ 0) trong [Moved.lessons]. */
    fun title(index: Int): String = if (index == 0) LESSON_TITLE else "$LESSON_TITLE (${index + 1})"

    /**
     * Chuyển các thẻ [cards] của một tài khoản. [progress] = tiến độ đang có (khoá là id từ), [ownWords] = id các từ đang có trong
     * bài học tự tạo.
     *
     * Lịch của một từ là [best] của thẻ, tiến độ ở id mới ([wordId]) và tiến độ ở số cũ ([VocabIds.ofCard], bộ từ cũ để lại); lúc ghi
     * so với dòng đang có ở id mới theo AC-11. Hai thẻ ra cùng một id từ thì gộp lịch, và chỉ thêm một từ.
     */
    fun move(cards: List<OldCard>, progress: Map<Int, SavedSchedule>, ownWords: Set<Int>): Moved {
        val schedules = LinkedHashMap<Int, SavedSchedule>()
        val words = LinkedHashMap<Int, VocabEntry>()
        val renamed = LinkedHashMap<Int, Int>()
        cards.forEach { c ->
            val old = VocabIds.ofCard(c.id)
            val id = wordId(c.id)
            if (old != id) renamed[old] = id
            // cụm chủ đề (kể cả đang bị ẩn) giữ lịch là đủ; chỉ từ tự tạo không còn trong bài nào mới cần dựng lại
            if (VocabIds.ownOf(id.toString()) != null && id !in ownWords)
                words.getOrPut(id) { VocabEntry(id, c.text, c.meaning, c.example) }
            listOfNotNull(schedules[id], c.saved, progress[id], progress[old]).reduceOrNull(::best)?.let { schedules[id] = it }
        }
        val changed = LinkedHashMap<Int, SavedSchedule>()
        schedules.forEach { (id, winner) ->
            val current = progress[id]
            if (current == null) changed[id] = winner
            // lúc ghi phải lớn hơn dòng cũ thì bản mới mới được đẩy lên máy chủ (AC-11)
            else if (current.schedule != winner.schedule) changed[id] = winner.copy(at = maxOf(winner.at, current.at + 1))
        }
        return Moved(changed, words.values.toList().chunked(MyLessonForm.MAX_WORDS), renamed)
    }

    /** Id từ của thẻ [cardId] sau khi chuyển (AC-16). */
    fun wordId(cardId: String): Int {
        val number = VocabIds.ofCard(cardId)
        return if (number >= VocabIds.FIRST) number else VocabIds.asOwn(number)
    }

    /** Lịch thắng khi một từ có hai lịch (AC-10); đổi chỗ [a] và [b] không đổi [SavedSchedule.schedule] được chọn. */
    fun best(a: SavedSchedule, b: SavedSchedule): SavedSchedule = maxOf(a, b, PRIORITY)

    /** Các tiêu chí sau lúc ghi chỉ để đổi chỗ hai bên không đổi kết quả. */
    private val PRIORITY: Comparator<SavedSchedule> = compareBy<SavedSchedule> { rank(it.schedule) }
        .thenBy { it.schedule.lastAnswered }
        .thenBy { it.at }
        .thenByDescending { it.schedule.dueOn }
        .thenBy { it.schedule.lapses }
        .thenByDescending { it.schedule.level }
        .thenBy { !it.schedule.mastered }
        .thenBy { it.schedule.lapsedAt }
        .thenBy { it.schedule.since != null }
        .thenByDescending { it.schedule.since }

    /** Bên đã có kết quả thắng bên còn ở vạch xuất phát. */
    private fun rank(s: SpacedRepetition.Schedule) = if (s.level > 0 || s.mastered || s.lapses > 0) 1 else 0
}

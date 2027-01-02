package com.example.studyheros.domain

import kotlin.random.Random

/** Cách ôn ở tab Ôn tập. AC ở docs/ac/108-on-tap-nhieu-tro.md. */
enum class ReviewStyle {
    /** Ôn tập toàn diện: một nhóm nhỏ từ đi qua mọi trò. */
    FULL,
    MATCH,
    TYPING,
    /** Lật thẻ, tự chấm nhớ hay chưa (ReviewSessionScreen). */
    FLIP;

    /** Số từ tối đa của một lượt. Không áp cho [FLIP]: phiên lật thẻ tự chia như cũ (ReviewSessionViewModel). */
    val batchSize: Int get() = if (this == FULL) ReviewGames.FULL_SIZE else ReviewPlan.SESSION_SIZE

    companion object {
        /** Tên lạ (màn lưu từ bản app trước) là lật thẻ, cách ôn duy nhất của bản đó. */
        fun of(name: String): ReviewStyle = entries.firstOrNull { it.name == name } ?: FLIP
    }
}

/** Trò trong một lượt ôn, khai báo theo thứ tự chơi của Ôn tập toàn diện. [graded] = kết quả có vào lịch ôn không. */
enum class ReviewGame(val graded: Boolean) { MATCH(true), FILL_BLANK(true), TYPING(true), BUILD(true), SPEAK(false) }

/** Một màn chơi của lượt ôn. [fillers] = từ đệm: chỉ để đủ cặp nối hoặc đủ đáp án, không được chấm. */
data class ReviewStage(val game: ReviewGame, val words: List<VocabEntry>, val fillers: List<VocabEntry> = emptyList()) {
    /** Các từ làm đáp án khi hỏi [word] ở Điền cụm: [word], các từ khác của màn và từ đệm, trừ từ trùng nghĩa với [word]. */
    fun options(word: VocabEntry): List<VocabEntry> = (words + fillers).filter { it.id == word.id || !sameMeaning(it, word) }
}

// từ chỉ gồm ký hiệu chuẩn hoá ra rỗng nên phải so y nguyên
private fun textKey(w: VocabEntry) = Vocab.normalize(w.word).ifEmpty { w.word.trim() }

private fun sameMeaning(a: VocabEntry, b: VocabEntry) = Vocab.meaningKey(a) == Vocab.meaningKey(b)

/** [w] đứng cạnh [words] trên cùng màn được: khác id, khác chữ và khác nghĩa với mọi từ. */
private fun fitsBeside(w: VocabEntry, words: List<VocabEntry>) =
    words.none { it.id == w.id || textKey(it) == textKey(w) || sameMeaning(it, w) }

/** Chọn từ và xếp các màn chơi cho một lượt ôn. */
object ReviewGames {
    /** Số từ mỗi lượt Ôn tập toàn diện. */
    const val FULL_SIZE = 5

    /** Số cặp tối đa và tối thiểu của một vòng Nối từ. */
    const val PAIRS = 5
    const val MIN_PAIRS = 3

    /** Số đáp án tối thiểu của Điền cụm. */
    const val MIN_OPTIONS = 4

    /** Các từ của một lượt. [rest] = số từ còn lại sau lượt này; [seen] = id các từ đã gặp, tính cả [items]. */
    data class Batch(val items: List<ReviewItem>, val rest: Int, val seen: Set<Int>)

    /**
     * Chọn tối đa [size] từ cho lượt kế tiếp; [queue] là danh sách của nhánh theo thứ tự ReviewPlan, [seen] = id các từ đã gặp từ lúc
     * vào cách ôn. Từ trùng chữ với từ đã lấy thì để lại.
     * - App gợi ý: từ chưa gặp trước, rồi từ đã gặp; [Batch.rest] tính trên cả [queue].
     * - Từ bạn chọn: chỉ từ chưa gặp và [Batch.rest] chỉ đếm từ chưa gặp; đã gặp hết thì quên [seen] và lấy lại từ đầu.
     */
    fun batch(mode: ReviewMode, queue: List<ReviewItem>, seen: Set<Int>, size: Int): Batch {
        val (met, fresh) = queue.partition { it.word.id in seen }
        val restart = mode == ReviewMode.PICKED && fresh.isEmpty()
        val candidates = when {
            mode == ReviewMode.SMART -> fresh + met
            restart -> queue
            else -> fresh
        }
        val items = candidates.distinctBy { textKey(it.word) }.take(size)
        val total = if (mode == ReviewMode.SMART) queue.size else candidates.size
        val before = if (restart) emptySet() else seen
        return Batch(items, total - items.size, before + items.map { it.word.id })
    }

    /**
     * Từ đệm để [words] đủ [min] từ, lấy lần lượt trong [pool]; bỏ từ trùng id, trùng chữ hoặc trùng nghĩa với từ trong [words] hay
     * từ đệm đã lấy. [words] đã đủ thì rỗng; [pool] không đủ thì trả về ít hơn.
     */
    fun fillers(words: List<VocabEntry>, pool: List<VocabEntry>, min: Int): List<VocabEntry> {
        val taken = words.toMutableList()
        for (w in pool) {
            if (taken.size >= min) break
            if (fitsBeside(w, taken)) taken += w
        }
        return taken.drop(words.size)
    }

    /**
     * Các màn chơi của một lượt, theo thứ tự chơi. [words] rỗng hoặc [style] là [ReviewStyle.FLIP] thì rỗng.
     * Từ đệm lấy từ [words] trước, rồi tới [pool] theo thứ tự cho sẵn. Điền cụm thêm từ đệm tới khi [ReviewStage.options] của mọi từ
     * đều đủ [MIN_OPTIONS]. [rnd] chỉ dùng để xáo thứ tự từ ở Điền cụm, Gõ chữ, Ghép câu,
     * Luyện nói của Ôn tập toàn diện; Nối từ và Gõ chữ riêng giữ thứ tự của [words].
     */
    fun plan(style: ReviewStyle, words: List<VocabEntry>, pool: List<VocabEntry>, rnd: Random = Random.Default): List<ReviewStage> {
        if (words.isEmpty() || style == ReviewStyle.FLIP) return emptyList()
        if (style == ReviewStyle.TYPING) return listOf(ReviewStage(ReviewGame.TYPING, words))
        val spare = words + pool
        val match = Vocab.rounds(words, PAIRS).filter { it.isNotEmpty() }
            .map { ReviewStage(ReviewGame.MATCH, it, fillers(it, spare, MIN_PAIRS)) }
        if (style == ReviewStyle.MATCH) return match

        val usable = words.filter { FullPractice.fits(it.toChunk()) }
        fun stage(game: ReviewGame, list: List<VocabEntry>) = list.takeIf { it.isNotEmpty() }?.let { ReviewStage(game, it.shuffled(rnd)) }
        return match + listOfNotNull(
            stage(ReviewGame.FILL_BLANK, usable)?.let { withOptions(it, spare) },
            stage(ReviewGame.TYPING, words),
            stage(ReviewGame.BUILD, usable),
            stage(ReviewGame.SPEAK, usable),
        )
    }

    /** Thêm từ đệm cho Điền cụm tới khi câu ít đáp án nhất cũng đủ [MIN_OPTIONS] (AC-11). */
    private fun withOptions(stage: ReviewStage, pool: List<VocabEntry>): ReviewStage {
        var result = stage
        for (w in pool) {
            if (result.words.all { result.options(it).size >= MIN_OPTIONS }) break
            if (fitsBeside(w, result.words + result.fillers)) result = result.copy(fillers = result.fillers + w)
        }
        return result
    }
}

/**
 * Diễn biến của một lượt ôn: đang ở màn nào, kết quả từng từ, và lúc nào thì ghi vào lịch ôn. Không tự ghi: mỗi hàm trả về các lần ghi
 * ([Write]) để nơi gọi chuyển cho ReviewRepository.
 *
 * [results] = kết quả xấu nhất của từng từ đã trả lời; [written] = id các từ đã ghi lịch trong lượt này.
 */
data class ReviewRound(
    val style: ReviewStyle, val stages: List<ReviewStage>, val at: Int = 0,
    val results: Map<Int, Recall> = emptyMap(), val written: Set<Int> = emptySet(),
) {
    /** Một lần ghi lịch. [drill] = từ đã được ghi trong lượt này rồi (xem [SpacedRepetition.drill]); false = ôn thật. */
    data class Write(val id: Int, val recall: Recall, val drill: Boolean)

    /** Trạng thái mới và các lần ghi phải thực hiện theo đúng thứ tự. */
    data class Next(val round: ReviewRound, val writes: List<Write> = emptyList())

    /** Màn đang chơi; null = xong lượt. */
    val stage: ReviewStage? get() = stages.getOrNull(at)
    val done: Boolean get() = at >= stages.size

    /** Trò đang chơi là bước thứ mấy (từ 1) trong [steps] trò khác nhau của lượt; nhiều vòng Nối từ tính là một bước. Xong lượt thì bằng [steps]. */
    val step: Int get() = stages.take(at + 1).distinctBy { it.game }.size
    val steps: Int get() = stages.distinctBy { it.game }.size

    /** Còn từ đã trả lời mà chưa ghi lịch: rời màn bây giờ thì mất kết quả đó. */
    val unsaved: Boolean get() = results.keys.any { it !in written }

    /** Trả lời từ [id] ở màn đang chơi. Từ đệm, từ không có ở màn này, trò không chấm hoặc lượt đã xong thì không đổi gì. */
    fun answered(id: Int, recall: Recall): Next {
        val current = stage
        if (current == null || !current.game.graded || current.words.none { it.id == id }) return Next(this)
        val next = copy(results = results + (id to Recall.worst(results[id], recall)))
        val writeNow = when {
            // Nối từ riêng ghi mỗi lần sai như Flash card, còn lại đợi xong vòng
            style == ReviewStyle.MATCH -> recall == Recall.FORGOT
            id in written -> false
            recall == Recall.FORGOT -> true
            // trả lời đúng ở Gõ chữ mà phía sau không còn trò chấm nào thì không có gì làm kết quả xấu đi nữa
            else -> current.game == ReviewGame.TYPING && !gradedLater(id)
        }
        if (!writeNow) return Next(next)
        val write = Write(id, next.results.getValue(id), drill = id in written)
        return Next(next.copy(written = written + id), listOf(write))
    }

    /** Xong hoặc bỏ qua màn đang chơi: ghi các từ không còn màn chấm nào phía sau, rồi sang màn kế tiếp. Lượt đã xong thì không đổi gì. */
    fun finishStage(): Next {
        if (done) return Next(this)
        val writes = results.filterKeys { it !in written && !gradedLater(it) }.map { (id, recall) -> Write(id, recall, drill = false) }
        return Next(copy(at = at + 1, written = written + writes.map { it.id }), writes)
    }

    /** Từ [id] còn được hỏi ở một màn chấm điểm phía sau màn đang chơi không. */
    private fun gradedLater(id: Int) = stages.drop(at + 1).any { s -> s.game.graded && s.words.any { it.id == id } }
}

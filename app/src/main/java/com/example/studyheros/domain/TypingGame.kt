package com.example.studyheros.domain

import java.io.Serializable

/**
 * Một từ trong trò Gõ chữ của Flash card. Mỗi từ chỉ được trả lời một lần: gõ sai là xong từ đó, không gõ lại.
 * [WAITING] đang chờ gõ, [RIGHT] gõ đúng, [WRONG] gõ sai, [REVEALED] người học bấm "Hiện đáp án".
 */
enum class TypingResult {
    WAITING, RIGHT, WRONG, REVEALED;

    /** Đã xong từ này: khoá ô nhập, chỉ còn việc sang từ tiếp theo. */
    val done: Boolean get() = this != WAITING

    /** Gõ sai thì tự sang từ tiếp theo; gõ đúng hoặc xem đáp án thì chờ người học bấm. */
    val movesOn: Boolean get() = this == WRONG

    /** Trả lời với kết quả chấm [correct]; từ đã xong thì giữ nguyên kết quả cũ. */
    fun answer(correct: Boolean): TypingResult = if (done) this else if (correct) RIGHT else WRONG

    /** Bấm "Hiện đáp án"; từ đã xong thì giữ nguyên kết quả cũ. */
    fun reveal(): TypingResult = if (done) this else REVEALED

    /** Kết quả để xếp lịch ôn: gõ đúng là nhớ, đúng nhờ gợi ý là chưa chắc, gõ sai hoặc xem đáp án là sai; null = chưa trả lời. */
    fun recall(hintUsed: Boolean): Recall? = when (this) {
        WAITING -> null
        RIGHT -> if (hintUsed) Recall.SHAKY else Recall.REMEMBERED
        WRONG, REVEALED -> Recall.FORGOT
    }

    /** Có tính là nhớ không: gõ đúng và không dùng gợi ý. */
    fun remembered(hintUsed: Boolean): Boolean = recall(hintUsed) == Recall.REMEMBERED
}

/**
 * Tiến độ màn Gõ chữ, đủ để dựng lại đúng chỗ khi xoay màn hình: từ thứ mấy ([index]), chữ đang gõ, kết quả và mức gợi ý của từ đó,
 * số từ đã nhớ. Serializable để giữ được bằng rememberSaveable.
 */
data class TypingProgress(
    val index: Int = 0, val input: String = "", val result: TypingResult = TypingResult.WAITING,
    val hints: Map<String, Int> = emptyMap(), val remembered: Int = 0,
) : Serializable {
    val hintUsed: Boolean get() = hints.isNotEmpty()

    /** Sang từ kế tiếp với ô nhập trống, cộng vào [remembered] nếu từ vừa xong được nhớ. Từ chưa trả lời thì giữ nguyên. */
    fun next(): TypingProgress =
        if (!result.done) this else TypingProgress(index + 1, remembered = remembered + if (result.remembered(hintUsed)) 1 else 0)

    /**
     * Chỉnh lại sau khi nạp lại phiên mà có từ đã bị xoá: [ids] = các từ lúc trước, [left] = các từ còn lại. Từ đang làm còn thì giữ
     * chữ đang gõ; đã mất thì làm lại từ trống ở từ kế tiếp.
     */
    fun keep(ids: List<Int>, left: Set<Int>): TypingProgress {
        val at = ids.take(index).count { it in left }
        return if (ids.getOrNull(index) in left) copy(index = at) else TypingProgress(at, remembered = remembered)
    }
}

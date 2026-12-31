package com.example.studyheros.domain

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

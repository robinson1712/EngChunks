package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/**
 * Id cụm để chấm khi đang chọn cụm [picked] mà chạm ô nghĩa của [tapped]. Hai cụm trùng nghĩa (không kể hoa/thường, khoảng trắng
 * thừa) thì hai ô nghĩa đọc như nhau nên chạm ô nào cũng tính cho [picked]; còn lại là [tapped].
 */
fun meaningOwner(chunks: List<Chunk>, picked: String, tapped: String): String {
    fun meaning(id: String) = chunks.firstOrNull { it.id == id }?.let { MyLessonForm.clean(it.meaning).lowercase() }
    val mine = meaning(picked)
    return if (mine != null && mine == meaning(tapped)) picked else tapped
}

/**
 * Trò chơi nối cụm với nghĩa. [answer] nhận id cụm bên trái và id cụm mà nghĩa bên phải thuộc về.
 * Có [resetFrom] thì từ lần sai thứ [resetFrom] trở đi, mỗi lần sai đều xoá các cặp đã nối đúng; null = không xoá.
 */
data class MatchState(val total: Int, val matched: Set<String> = emptySet(), val mistakes: Int = 0, val resetFrom: Int? = null) {
    // Xong khi số cặp đúng bằng tổng số cặp
    val done get() = matched.size == total
    // Tên có chữ "Hint" nhưng ở đây chỉ xét số lần sai; gợi ý được màn hình kiểm tra riêng
    val correctWithoutHint get() = mistakes == 0

    // Chấm một cặp: cụm đã nối thì giữ nguyên; đúng thì thêm vào matched;
    // sai thì tăng mistakes, và từ lần sai thứ resetFrom trở đi xoá hết cặp đã nối
    fun answer(chunkId: String, meaningOfChunkId: String) =
        if (chunkId in matched) this
        else if (chunkId == meaningOfChunkId) copy(matched = matched + chunkId)
        else {
            val count = mistakes + 1
            copy(mistakes = count, matched = if (resetFrom != null && count >= resetFrom) emptySet() else matched)
        }

    companion object {
        /** Nối từ trong Flash card: sai 3 lần đầu được bỏ qua, từ lần thứ 4 mỗi lần sai phải nối lại từ đầu. */
        const val RESET_FROM = 4
    }
}

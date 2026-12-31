package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Trò điền từ: câu ví dụ bị khuyết đúng cụm; người học chọn cụm đúng trong danh sách đáp án. */
data class FillBlankState(val chunks: List<Chunk>, val index: Int = 0, val mistakes: Int = 0, val solved: Boolean = false) {
    val current get() = chunks[index]
    val finished get() = index >= chunks.size
    val correctWithoutHint get() = mistakes == 0

    /** Câu ví dụ với cụm được thay bằng ____ (khớp theo biến thể, không phân biệt hoa thường). */
    val sentence: String get() = blank(current)

    fun pick(chunkId: String) =
        if (solved) this
        else if (chunkId == current.id) copy(solved = true)
        else copy(mistakes = mistakes + 1)

    fun next() = copy(index = index + 1, solved = false)

    companion object {
        fun blank(c: Chunk): String {
            // ChunkMatcher chỉ giữ a-z, 0-9: cụm có ký hiệu hay chữ khác (C++, café) mà chia dạng thì ra "c", "caf"
            val plain = c.text.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it in " '’-" }
            val forms = (if (plain) ChunkMatcher.variantsOf(c) else c.variants.toSet()) + c.text.trim()
            val alternatives = forms.filter { it.isNotBlank() }.sortedByDescending { it.length }.joinToString("|", transform = ::pattern)
            if (alternatives.isEmpty()) return c.example
            // không dùng \b vì cụm có thể kết thúc bằng ký hiệu
            val r = Regex("(?<![\\p{L}\\p{N}])(?:$alternatives)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
            return r.replace(c.example, "____")
        }

        // thoát đủ mọi ký tự vì regex của Android (ICU) hiểu {} trong lớp ký tự khác máy ảo Java
        private val SPECIAL = Regex("[\\\\\\^\$.|?*+()\\[\\]\\{\\}]")

        /** [form] thành mẫu regex: nháy thẳng và nháy cong coi như nhau, khoảng trắng dài ngắn đều khớp. */
        private fun pattern(form: String) = form.replace(SPECIAL) { "\\" + it.value }
            .replace(Regex("['’]"), "['’]").replace(Regex(" +"), "\\\\s+")
    }
}

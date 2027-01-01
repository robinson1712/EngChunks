package com.example.studyheros.domain

/**
 * Luật cho danh sách bài học tự tạo: gộp bài trên máy chủ với bài chờ, chọn bài cần gửi, điền câu, tìm từ bị bỏ.
 *
 * "Bài chờ" là bài còn trong Room của bản cũ hoặc dựng từ thẻ Sổ tay cũ, chưa có trên máy chủ. AC ở
 * docs/ac/102-bai-tu-tao-len-firestore.md.
 */
object MyLessons {
    /**
     * Danh sách để hiện: mọi bài [server], thêm bài [waiting] có id chưa có trên máy chủ. Xếp theo [MyLesson.updatedAt] giảm dần,
     * bằng nhau thì theo id tăng dần (AC-4, AC-13).
     */
    fun merge(server: List<MyLesson>, waiting: List<MyLesson>): List<MyLesson> {
        val ids = server.mapTo(HashSet()) { it.id }
        return (server + waiting.filterNot { it.id in ids }).sortedWith(compareByDescending<MyLesson> { it.updatedAt }.thenBy { it.id })
    }

    /** Các từ của mọi bài, theo thứ tự bài rồi thứ tự từ; id đã gặp thì bỏ (AC-6). */
    fun words(lessons: List<MyLesson>): List<VocabEntry> = lessons.flatMap { it.words }.distinctBy { it.id }

    /**
     * Phần của [waiting] cần gửi khi máy chủ đang có [server] (AC-15): bỏ bài có id đã có; bỏ từ có id đã nằm trong một bài của
     * [server], hoặc trong bài đứng trước ở [waiting]; bài không còn từ nào thì bỏ. Giữ thứ tự bài, thứ tự từ, tên và updatedAt.
     */
    fun toSend(waiting: List<MyLesson>, server: List<MyLesson>): List<MyLesson> {
        val ids = server.mapTo(HashSet()) { it.id }
        val seen = server.flatMapTo(HashSet()) { l -> l.words.map { it.id } }
        return waiting.filterNot { it.id in ids }.mapNotNull { l ->
            val words = l.words.filter { seen.add(it.id) }
            if (words.isEmpty()) null else l.copy(words = words)
        }
    }

    /**
     * Điền câu [found] (khoá là id từ) vào [lessons]; chỉ trả về các bài có thay đổi (AC-22). Chỉ điền khi từ còn trong bài, chữ
     * vẫn đúng bằng [Phrase.text], chưa có câu, và [Phrase.example] khác rỗng. Không đổi updatedAt.
     */
    fun withExamples(lessons: List<MyLesson>, found: Map<Int, Phrase>): List<MyLesson> = lessons.mapNotNull { l ->
        val words = l.words.map { w ->
            val p = found[w.id]
            if (p == null || p.text != w.word || w.example.isNotEmpty() || p.example.isEmpty()) w
            else w.copy(example = p.example, exampleVi = p.exampleVi)
        }
        if (words == l.words) null else l.copy(words = words)
    }

    /** Id các từ có trong [before] mà không còn trong [after]; [after] = null là xoá cả bài, [before] = null là bài mới (AC-21). */
    fun dropped(before: MyLesson?, after: MyLesson?): List<Int> {
        val kept = after?.words.orEmpty().mapTo(HashSet()) { it.id }
        return before?.words.orEmpty().map { it.id }.filterNot { it in kept }
    }
}

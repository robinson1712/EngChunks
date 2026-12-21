package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk

enum class Pick { MEANING, LISTEN, PHRASE, WORD }

sealed interface Exercise {
    data class Intro(val item: Chunk) : Exercise

    /** Chọn 1 trong các [options]; [sentence] là câu có chỗ trống (PHRASE, WORD). */
    data class Choose(
        val pick: Pick, val item: Chunk, val options: List<String>, val answer: String,
        val sentence: String = "", val again: Boolean = false,
    ) : Exercise

    data class Match(val pairs: List<Chunk>, val meanings: List<String>) : Exercise

    /** Xếp các mảnh [tiles] (có thể thừa từ sai) thành câu [answer]. */
    data class Order(val item: Chunk, val answer: List<String>, val tiles: List<String>, val again: Boolean = false) : Exercise

    data class Write(val items: List<Chunk>) : Exercise
}

/**
 * Luyện cụm: gặp → nhận ra → phân biệt → điền vào câu → ghép câu → tự đặt câu.
 * Thứ tự xáo trộn cố định theo cụm nên mở lại không đổi bố cục.
 */
object Drill {
    fun build(picked: List<Chunk>, pool: List<Chunk>): List<Exercise> {
        val items = picked.take(ChunkSelection.MAX)
        if (items.isEmpty()) return emptyList()
        return buildList {
            items.forEach {
                add(Exercise.Intro(it))
                add(choosePhrase(Pick.MEANING, it, items, pool))
            }
            if (items.size >= 2) add(match(items, pool))
            add(choosePhrase(Pick.LISTEN, items.last(), items, pool))
            items.forEach {
                val sentence = ChunkMatcher.blank(it)
                if (sentence != it.example) add(choosePhrase(Pick.PHRASE, it, items, pool, sentence))
            }
            // Ba cụm mà thêm bước điền từ thì lượt quá dài.
            if (items.size <= 2) items.forEach { gap(it)?.let(::add) }
            items.take(2).forEach { add(order(it)) }
            add(Exercise.Write(items))
        }
    }

    /** Câu làm sai quay lại đúng một lần ở cuối, với lựa chọn đã đảo chỗ. */
    fun withRetry(run: List<Exercise>, index: Int): List<Exercise> = when (val e = run[index]) {
        is Exercise.Choose -> if (e.again) run else run + e.copy(options = mix(e.options, "again:${e.item.id}"), again = true)
        is Exercise.Order -> if (e.again) run else run + e.copy(tiles = mix(e.tiles, "again:${e.item.id}"), again = true)
        else -> run
    }

    fun sameWords(placed: List<String>, answer: List<String>) =
        placed.joinToString(" ").equals(answer.joinToString(" "), ignoreCase = true)

    /** Cụm người học đã dùng trong câu tự đặt, nếu câu có ít nhất 4 từ. */
    fun ownSentence(text: String, items: List<Chunk>): Chunk? =
        if (ChunkMatcher.wordCount(text) < 4) null else ChunkMatcher.usedChunks(text, items).firstOrNull()

    private fun choosePhrase(pick: Pick, item: Chunk, items: List<Chunk>, pool: List<Chunk>, sentence: String = ""): Exercise.Choose {
        val seed = "$pick:${item.id}"
        // Phương án sai là các cụm đúng khác, không bao giờ là cụm viết sai.
        val others = items.filter { it.id != item.id } + shuffled(pool.filter { p -> items.none { it.id == p.id } }, seed)
        val options = (listOf(item.text) + others.map { it.text }.filter { it != item.text }.distinct().take(2))
        return Exercise.Choose(pick, item, shuffled(options, seed), item.text, sentence)
    }

    private fun match(items: List<Chunk>, pool: List<Chunk>): Exercise.Match {
        val want = (items.size + 1).coerceIn(3, 4)
        val pairs = items.toMutableList()
        shuffled(pool, "match").forEach { p ->
            if (pairs.size < want && pairs.none { it.text == p.text || it.meaning == p.meaning }) pairs += p
        }
        return Exercise.Match(pairs, mix(pairs.map { it.meaning }, "match"))
    }

    private fun gap(item: Chunk): Exercise.Choose? {
        if (item.blankWord.isEmpty()) return null
        val word = Regex("(?<![A-Za-z-])${Regex.escape(item.blankWord)}(?![A-Za-z-])", RegexOption.IGNORE_CASE)
        if (!word.containsMatchIn(item.example)) return null
        val options = shuffled(listOf(item.blankWord) + item.blankWrong, "gap:${item.id}")
        return Exercise.Choose(Pick.WORD, item, options, item.blankWord, word.replaceFirst(item.example, "____"))
    }

    private fun order(item: Chunk): Exercise.Order {
        val answer = item.example.trim().trimEnd('.', '!', '?').split(Regex("\\s+"))
        val extra = item.blankWrong.filter { w -> answer.none { it.equals(w, ignoreCase = true) } }
        // Câu dài chỉ thêm một từ sai để khay mảnh vừa một màn.
        val tiles = mix(answer + extra.take(if (answer.size > 8) 1 else 2), "order:${item.id}")
        return Exercise.Order(item, answer, tiles)
    }

    private fun <T> shuffled(list: List<T>, seed: String) = list.shuffled(java.util.Random(seed.hashCode().toLong()))

    /** Xáo trộn nhưng không trả lại đúng thứ tự cũ (kẻo lộ đáp án). */
    private fun <T> mix(list: List<T>, seed: String): List<T> {
        val out = shuffled(list, seed)
        return if (out == list && list.size > 1) out.drop(1) + out.first() else out
    }
}

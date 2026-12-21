package com.example.englishstudyapp.domain

data class RepeatWord(val text: String, val ok: Boolean)

/** [missing]: đoạn đầu tiên chưa nhắc được, rỗng khi đã trọn câu. */
data class RepeatResult(val words: List<RepeatWord>, val missing: String) {
    val complete get() = words.all { it.ok }
}

/** So câu người học nhắc lại với câu mẫu theo từng từ (dãy con chung dài nhất). */
object RepeatCheck {
    private val EXPANSIONS = mapOf(
        "i'm" to "i am", "it's" to "it is", "that's" to "that is", "there's" to "there is", "he's" to "he is", "she's" to "she is",
        "i've" to "i have", "we've" to "we have", "they've" to "they have", "i'd" to "i would", "i'll" to "i will",
        "we're" to "we are", "they're" to "they are", "you're" to "you are", "don't" to "do not", "doesn't" to "does not",
        "didn't" to "did not", "isn't" to "is not", "aren't" to "are not", "can't" to "can not", "cannot" to "can not",
    )

    private fun tokens(word: String): List<String> = word.lowercase()
        .replace('’', '\'').replace('-', ' ').replace(Regex("[^a-z0-9' ]"), "")
        .split(' ').filter { it.isNotEmpty() }
        .flatMap { (EXPANSIONS[it] ?: it).split(' ') }
        // Nghe lại hay lẫn a / an / the nên coi như nhau.
        .map { if (it == "an" || it == "the") "a" else it }

    fun compare(target: String, said: String): RepeatResult {
        val words = target.split(' ').filter { it.isNotEmpty() }
        val wanted = words.map(::tokens)
        val flat = wanted.flatten()
        val spoken = said.split(' ').flatMap(::tokens)
        val best = Array(flat.size + 1) { IntArray(spoken.size + 1) }
        for (i in flat.indices.reversed()) for (j in spoken.indices.reversed()) {
            best[i][j] = if (flat[i] == spoken[j]) best[i + 1][j + 1] + 1 else maxOf(best[i + 1][j], best[i][j + 1])
        }
        val hit = BooleanArray(flat.size)
        var i = 0
        var j = 0
        while (i < flat.size && j < spoken.size) {
            when {
                flat[i] == spoken[j] -> { hit[i] = true; i++; j++ }
                best[i + 1][j] >= best[i][j + 1] -> i++
                else -> j++
            }
        }
        var offset = 0
        val result = words.mapIndexed { n, word ->
            val ok = wanted[n].indices.all { hit[offset + it] }
            offset += wanted[n].size
            RepeatWord(word, ok)
        }
        val missing = result.dropWhile { it.ok }.takeWhile { !it.ok }.joinToString(" ") { it.text.trim('.', ',', '!', '?') }
        return RepeatResult(result, missing)
    }
}

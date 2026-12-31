package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.GeminiKeyStore
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.GeminiApi
import com.example.studyheros.domain.ExampleSuggest
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab

/** Gợi ý cụm từ khi thêm từ vào bài học tự tạo hoặc thêm thẻ Sổ tay, hỏi Gemini bằng khoá trong cài đặt. */
object PhraseRepository {
    sealed interface Result {
        data class Found(val phrases: List<Phrase>) : Result
        data object NoKey : Result
        /** Không khoá nào dùng được. */
        data object BadKeys : Result
        data object NoQuota : Result
        data object Offline : Result
        data object Failed : Result
    }

    private const val CACHE = 200

    // từ đã hỏi thì dùng lại kết quả tới khi app tắt, đỡ tốn lượt gọi
    private val cache = object : LinkedHashMap<String, List<Phrase>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Phrase>>?) = size > CACHE
    }

    /** Khoá chạy được gần nhất: lần sau dùng luôn, khỏi thử lại các khoá hỏng đứng trước. */
    @Volatile private var lastGood: String? = null

    fun cached(query: String): List<Phrase>? = synchronized(cache) { cache[Vocab.normalize(query)] }

    internal fun remember(query: String, phrases: List<Phrase>) = synchronized(cache) { cache[Vocab.normalize(query)] = phrases }

    suspend fun suggest(context: Context, query: String): Result {
        cached(query)?.let { return Result.Found(it) }
        val result = ask(context, { GeminiApi.phrases(it, query) }, PhraseSuggest::parse)
        if (result is Result.Found) remember(query, result.phrases)
        return result
    }

    /** Hỏi lần lượt các khoá trong cài đặt; [read] đọc câu trả lời, null = không đọc được. */
    private suspend fun ask(context: Context, call: suspend (key: String) -> GeminiReply, read: (String) -> List<Phrase>?): Result {
        val keys = GeminiKeyStore(context).current().sortedByDescending { it == lastGood }
        if (keys.isEmpty()) return Result.NoKey
        if (!Cloud.online(context)) return Result.Offline
        for (key in keys) when (val r = call(key)) {
            is GeminiReply.Ok -> {
                lastGood = key
                return read(r.text)?.let(Result::Found) ?: Result.Failed
            }
            GeminiReply.BadKey, GeminiReply.NoFreeTier -> continue // khoá hỏng: sang khoá kế tiếp
            GeminiReply.NoQuota -> return Result.NoQuota // hạn mức tính theo project nên không nhảy khoá để lách
            GeminiReply.Failed -> return Result.Failed
        }
        return Result.BadKeys
    }

    /**
     * Viết câu ví dụ cho [words] (tối đa [com.example.studyheros.domain.ExampleSuggest.BATCH] từ mỗi lượt). [Result.Found] chỉ gồm
     * các từ có câu dùng được, cùng [Phrase.text] và [Phrase.meaning] với lúc hỏi. Cách chọn khoá và báo lỗi như [suggest].
     */
    suspend fun examples(context: Context, words: List<Phrase>): Result =
        ask(context, { GeminiApi.examples(it, words) }) { ExampleSuggest.parse(it, words) }

    /** Gọi thử một khoá (tốn một lượt); null khi máy đang ngoại tuyến. */
    suspend fun check(context: Context, key: String): GeminiReply? = if (Cloud.online(context)) GeminiApi.phrases(key, "dog") else null

    /** Các cụm app đã dạy trong các chủ đề đang hiện, không gợi ý lại: bài học tự tạo là để thêm từ ngoài app, còn sổ tay tự thêm thẻ khi học xong bài. */
    fun taught(): List<String> = ContentRepository.snapshot.value.flashcardChunks().map { it.text }
}

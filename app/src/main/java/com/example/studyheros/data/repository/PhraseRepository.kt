package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.GeminiKeyStore
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.GeminiApi
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab

/** Gợi ý cụm từ khi thêm từ mới vào bài học tự tạo, hỏi Gemini bằng khoá trong cài đặt. */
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
        val keys = GeminiKeyStore(context).current().sortedByDescending { it == lastGood }
        if (keys.isEmpty()) return Result.NoKey
        if (!Cloud.online(context)) return Result.Offline
        for (key in keys) when (val r = GeminiApi.phrases(key, query)) {
            is GeminiReply.Ok -> {
                lastGood = key
                val found = PhraseSuggest.parse(r.text) ?: return Result.Failed
                remember(query, found)
                return Result.Found(found)
            }
            GeminiReply.BadKey, GeminiReply.NoFreeTier -> continue // khoá hỏng: sang khoá kế tiếp
            GeminiReply.NoQuota -> return Result.NoQuota // hạn mức tính theo project nên không nhảy khoá để lách
            GeminiReply.Failed -> return Result.Failed
        }
        return Result.BadKeys
    }

    /** Gọi thử một khoá (tốn một lượt); null khi máy đang ngoại tuyến. */
    suspend fun check(context: Context, key: String): GeminiReply? = if (Cloud.online(context)) GeminiApi.phrases(key, "dog") else null

    /** Các cụm app đã dạy trong 10 chủ đề: bài học tự tạo là để thêm từ ngoài app nên không gợi ý lại. */
    fun taught(): List<String> = ContentRepository.snapshot.value.flashcardChunks().map { it.text }
}

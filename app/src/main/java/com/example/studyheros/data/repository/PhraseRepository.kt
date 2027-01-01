package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.AiStore
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.remote.CloudAiUsage
import com.example.studyheros.data.remote.GeminiApi
import com.example.studyheros.domain.ExampleSuggest
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.LessonQuery
import com.example.studyheros.domain.LessonSuggest
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseCache
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDate

/**
 * Gợi ý cụm từ, câu ví dụ cho bài học tự tạo và bài admin soạn (thêm gợi ý cả bài), hỏi Gemini. Mọi lượt hỏi đi qua đây theo thứ tự:
 * gợi ý đã lưu, mạng, đồng ý, số lượt trong ngày, rồi mới gửi (AC-6 việc 93); nơi gọi chỉ việc hiện [Result].
 */
// SƠ ĐỒ CẢ LUỒNG: docs/luong/goi-y-gemini.md
// AI GỌI: MyLessonEditViewModel, AdminLessonEditViewModel, FullPracticeViewModel; ProfileViewModel chỉ gọi available
// ĐỌC/GHI: tệp phrases.json trong cacheDir (gợi ý đã lưu), AiStore, số lượt của tài khoản trên Firestore (CloudAiUsage);
//          gửi chữ qua GeminiApi; không dùng Room
// LUẬT DÙNG (domain): PhraseCache, PhraseSuggest, ExampleSuggest, LessonSuggest, AiUsage (qua AiStore hoặc CloudAiUsage)
object PhraseRepository {
    sealed interface Result {
        /** [title] là tên bài Gemini đặt, chỉ [lesson] mới có. */
        data class Found(val phrases: List<Phrase>, val title: String = "") : Result
        /** Người học chưa đồng ý gửi chữ cho Google; chưa gửi gì. */
        data object NoConsent : Result
        /** Tài khoản (hoặc máy này khi là khách) đã dùng hết lượt hôm nay. */
        data object DailyLimit : Result
        /** App Check không xác nhận được máy này. */
        data object NotVerified : Result
        /** Hết hạn mức của Google, dùng chung cho cả app. */
        data object NoQuota : Result
        data object Offline : Result
        data object Failed : Result
    }

    private const val FILE = "phrases.json"

    private val lock = Any()
    private var cache = PhraseCache()
    /** Những gì nhớ trước khi đọc xong tệp, để tệp không đè mất. */
    private val early = LinkedHashMap<String, List<Phrase>>()
    private var loaded = false
    private val file = Mutex()

    /** App có cấu hình Firebase không; không có thì ẩn mọi nút hỏi Gemini (AC-4). */
    fun available(context: Context): Boolean = Cloud.available(context)

    /** Đọc các gợi ý đã lưu ở lần mở app trước vào bộ nhớ, chỉ đọc tệp một lần. Tệp nằm ở cacheDir nên không vào bản sao lưu. */
    suspend fun load(context: Context): Unit = file.withLock {
        if (synchronized(lock) { loaded }) return@withLock
        val stored = withContext(Dispatchers.IO) {
            PhraseCache.decode(try { cacheFile(context).takeIf { it.exists() }?.readText() } catch (e: IOException) { null })
        }
        synchronized(lock) {
            early.forEach { (query, phrases) -> stored[query] = phrases }
            early.clear()
            cache = stored
            loaded = true
        }
    }

    fun cached(query: String): List<Phrase>? = synchronized(lock) { cache[query] }

    /** Chỉ nhớ trong bộ nhớ, không ghi tệp. */
    internal fun remember(query: String, phrases: List<Phrase>): Unit = synchronized(lock) {
        cache[query] = phrases
        if (!loaded) early[Vocab.normalize(query)] = phrases
    }

    suspend fun suggest(context: Context, query: String): Result {
        load(context)
        cached(query)?.let { return Result.Found(it) }
        val result = ask(context, { GeminiApi.phrases(query) }) { json -> PhraseSuggest.parse(json)?.let { Result.Found(it) } }
        if (result is Result.Found) {
            remember(query, result.phrases)
            save(context)
        }
        return result
    }

    /**
     * Viết câu ví dụ cho [words] (tối đa [ExampleSuggest.BATCH] từ mỗi lượt). [Result.Found] chỉ gồm các từ có câu dùng được,
     * cùng [Phrase.text] và [Phrase.meaning] với lúc hỏi. Các bước kiểm tra và báo lỗi như [suggest].
     */
    suspend fun examples(context: Context, words: List<Phrase>): Result =
        ask(context, { GeminiApi.examples(words) }) { json -> ExampleSuggest.parse(json, words)?.let { Result.Found(it) } }

    /** Soạn tên bài và các cụm cho [q] (form soạn bài của admin). Không lưu kết quả; các bước kiểm tra và báo lỗi như [suggest]. */
    suspend fun lesson(context: Context, q: LessonQuery): Result =
        ask(context, { GeminiApi.lesson(q) }) { json -> LessonSuggest.parse(json)?.let { Result.Found(it.phrases, it.title) } }

    /** Xét mạng, đồng ý, số lượt rồi mới gửi; [read] đọc câu trả lời, null = không đọc được. */
    private suspend fun ask(context: Context, call: suspend () -> GeminiReply, read: (String) -> Result.Found?): Result {
        if (!available(context)) return Result.Failed
        if (!Cloud.online(context)) return Result.Offline
        val store = AiStore(context)
        try {
            if (!store.consent.first()) return Result.NoConsent
            // trừ trước khi gửi: lượt bị huỷ hay lỗi giữa chừng vẫn tốn hạn mức chung
            if (!takeTurn(context, store)) return Result.DailyLimit
        } catch (e: IOException) {
            return Result.Failed
        }
        return when (val reply = call()) {
            is GeminiReply.Ok -> read(reply.text) ?: Result.Failed
            GeminiReply.NoQuota -> Result.NoQuota
            GeminiReply.NotVerified -> Result.NotVerified
            GeminiReply.Failed -> Result.Failed
        }
    }

    /** Trừ một lượt hôm nay: của tài khoản trên Firestore nếu đã đăng nhập, của máy nếu là khách; false nếu đã hết. */
    private suspend fun takeTurn(context: Context, store: AiStore): Boolean {
        val today = LocalDate.now(XpStreak.VN)
        AuthRepository.ensureInit(context)
        val uid = AuthRepository.account.uid ?: return store.takeTurn(today)
        // không lùi về đếm theo máy: đã đăng nhập mà không có Firestore thì coi như không trừ được
        val db = Cloud.firestore(context) ?: throw IOException("Chưa có Firestore")
        return CloudAiUsage.of(db, uid).takeTurn(today)
    }

    private suspend fun save(context: Context) = file.withLock {
        // lấy nội dung trong khoá tệp để lượt ghi sau cùng luôn là bản mới nhất
        val json = synchronized(lock) { cache.encode() }
        withContext(Dispatchers.IO) {
            try { cacheFile(context).writeText(json) } catch (e: IOException) { /* mất bản lưu thì lần sau hỏi lại */ }
        }
    }

    private fun cacheFile(context: Context) = File(context.applicationContext.cacheDir, FILE)

    /** Các cụm app đã dạy trong các chủ đề đang hiện, không gợi ý lại: bài học tự tạo là để thêm từ ngoài app. */
    fun taught(): List<String> = ContentRepository.snapshot.value.flashcardChunks().map { it.text }
}

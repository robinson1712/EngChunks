package com.example.studyheros.data.remote

import android.util.Log
import com.example.studyheros.domain.ExampleSuggest
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.LessonQuery
import com.example.studyheros.domain.LessonSuggest
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Gọi Gemini qua Firebase AI Logic: app gửi tới Firebase kèm mã App Check, Firebase gọi Gemini, nên app không giữ khoá nào.
 * Project dùng để gọi là [Cloud.aiApp]. Cần bật AI Logic trong Firebase Console của project đó và đăng ký App Check (xem README). Chỉ gọi khi [Cloud.available].
 */
// AI GỌI: chỉ PhraseRepository (nơi đã kiểm tra mạng, đồng ý và số lượt)
object GeminiApi {
    private const val TAG = "GeminiApi"
    private const val MODEL = "gemini-3.5-flash-lite"
    private const val TIMEOUT_MS = 30_000L

    /** Hỏi các cụm chứa [query]; câu trả lời là JSON cho [PhraseSuggest.parse]. */
    suspend fun phrases(query: String): GeminiReply = generate(PhraseSuggest.INSTRUCTION, PhraseSuggest.prompt(query), phraseList())

    /** Hỏi tên bài và các cụm cho [q]; câu trả lời là JSON cho [LessonSuggest.parse]. */
    suspend fun lesson(q: LessonQuery): GeminiReply = generate(
        LessonSuggest.INSTRUCTION, LessonSuggest.prompt(q), Schema.obj(mapOf("title" to Schema.string(), "phrases" to phraseList())),
    )

    /** Hỏi câu ví dụ cho [words]; câu trả lời là JSON cho [ExampleSuggest.parse]. */
    suspend fun examples(words: List<Phrase>): GeminiReply = generate(
        ExampleSuggest.INSTRUCTION, ExampleSuggest.prompt(words),
        Schema.array(Schema.obj(mapOf("n" to Schema.integer(), "example" to Schema.string(), "exampleVi" to Schema.string()))),
    )

    private fun phraseList() = Schema.array(
        Schema.obj(mapOf("phrase" to Schema.string(), "meaning" to Schema.string(), "example" to Schema.string(), "exampleVi" to Schema.string())),
    )

    /** Gọi Gemini, yêu cầu trả về JSON đúng [schema]. */
    private suspend fun generate(instruction: String, prompt: String, schema: Schema): GeminiReply = try {
        val model = Firebase.ai(app = Cloud.aiApp(), backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL,
            generationConfig = generationConfig {
                temperature = 0.3f
                maxOutputTokens = 4096 // JSON bị cắt giữa chừng thì không đọc được cả câu trả lời nên chừa rộng
                responseMimeType = "application/json"
                responseSchema = schema
            },
            systemInstruction = content { text(instruction) },
            requestOptions = RequestOptions(timeoutInMillis = TIMEOUT_MS),
        )
        val text = model.generateContent(prompt).text
        if (text.isNullOrBlank()) GeminiReply.Failed else GeminiReply.Ok(text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive() // SDK bọc cả việc huỷ thành lỗi của nó
        // chỉ lời máy chủ mới được ghi: thông điệp của các lỗi khác có thể kèm nội dung đã gửi hoặc nhận
        val server = e is ServerException || e is QuotaExceededException || e is ServiceDisabledException || e is APINotConfiguredException
        Log.w(TAG, "Gemini lỗi ${e::class.simpleName}" + if (server) ": ${e.message?.take(300)}" else "")
        if (e is QuotaExceededException) GeminiReply.NoQuota else GeminiReply.ofServerError(e.message)
    }
}

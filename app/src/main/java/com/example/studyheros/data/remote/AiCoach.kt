package com.example.studyheros.data.remote

import android.content.Context
import android.util.Log
import com.example.studyheros.domain.AiFeedback
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import com.example.studyheros.domain.model.Chunk

/** Kết quả nhận xét; [notice] giải thích vì sao đang dùng phần chấm trên máy (null nếu là của AI hoặc không cần nói). */
data class AiReviewResult(val feedback: AiFeedback, val notice: String?)

/**
 * Nhận xét câu trả lời bằng Gemini qua Firebase AI Logic (JSON theo schema, App Check, tối đa 8 giây).
 * Chưa đồng ý gửi, mất mạng, chưa cấu hình Firebase hoặc AI lỗi/quá giờ thì trả nhận xét chấm cụm trên máy.
 */
object AiCoach {
    private const val TAG = "AiCoach"
    const val MODEL = "gemini-3.5-flash-lite"
    const val TIMEOUT_MS = 8_000L

    fun available(context: Context) = FirebaseApp.getApps(context).isNotEmpty()

    private var appCheck = false

    /** Gọi một lần khi app mở (App Check phải cài trước lần gọi Firebase đầu tiên). */
    @Synchronized
    fun installAppCheckOnce(context: Context) {
        if (appCheck || !available(context)) return
        runCatching { installAppCheck() }.onFailure { Log.w(TAG, "Không cài được App Check", it) }
        appCheck = true
    }

    private val model by lazy {
        val text = Schema.string()
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL,
            generationConfig = generationConfig {
                temperature = 0.4f
                maxOutputTokens = 1024
                responseMimeType = "application/json"
                responseSchema = Schema.obj(
                    mapOf(
                        "natural" to text,
                        "fixes" to Schema.array(Schema.obj(mapOf("wrong" to text, "right" to text, "why" to text))),
                        "chunks" to Schema.array(Schema.obj(mapOf("chunk" to text, "used" to Schema.boolean(), "note" to text))),
                        "next" to text,
                    ),
                )
            },
            systemInstruction = content { text(AiFeedback.INSTRUCTION) },
        )
    }

    suspend fun review(context: Context, question: String, answer: String, chunks: List<Chunk>, consent: Boolean): AiReviewResult {
        val local = AiFeedback.local(answer, chunks)
        val reason = when {
            answer.isBlank() -> return AiReviewResult(local, null)
            !consent -> return AiReviewResult(local, null)
            !available(context) -> "App chưa cấu hình Firebase nên chỉ có phần chấm trên máy."
            !Cloud.online(context) -> "Đang ngoại tuyến: đây là phần chấm cụm trên máy."
            else -> null
        }
        if (reason != null) return AiReviewResult(local, reason)
        installAppCheckOnce(context)
        val ai = try {
            withTimeoutOrNull(TIMEOUT_MS) {
                model.generateContent(AiFeedback.prompt(question, answer, chunks)).text?.let { AiFeedback.parse(it, chunks) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Không lấy được nhận xét", e)
            null
        }
        return if (ai != null) AiReviewResult(ai, null)
        else AiReviewResult(local, "Chưa lấy được nhận xét AI (mạng chậm hoặc dịch vụ lỗi), đang hiện phần chấm trên máy.")
    }
}

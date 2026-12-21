package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.AiFeedback
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** Gọi Gemini qua Firebase AI Logic. Mọi lỗi đều trả null để app dùng phần chấm trên máy. */
object AiCoach {
    private const val MODEL = "gemini-3.5-flash-lite"
    private const val TIMEOUT_MS = 8_000L

    fun available(context: Context) = FirebaseApp.getApps(context).isNotEmpty()

    private val model by lazy {
        installAppCheck()
        val text = Schema.string()
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = Schema.obj(
                    mapOf(
                        "natural" to text,
                        "fixes" to Schema.array(Schema.obj(mapOf("wrong" to text, "right" to text, "why" to text))),
                        "next" to text,
                    ),
                )
            },
            systemInstruction = content { text(AiFeedback.INSTRUCTION) },
        )
    }

    suspend fun review(prompt: String): AiFeedback? = try {
        withTimeoutOrNull(TIMEOUT_MS) { model.generateContent(prompt).text?.let(AiFeedback::parse) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("AiCoach", "Không lấy được nhận xét", e)
        null
    }
}

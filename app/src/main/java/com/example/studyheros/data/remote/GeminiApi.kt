package com.example.studyheros.data.remote

import android.util.Log
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.PhraseSuggest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Gọi thẳng Gemini API bằng khoá người dùng dán trong cài đặt (không qua Firebase). */
object GeminiApi {
    private const val TAG = "GeminiApi"
    private const val MODEL = "gemini-3.5-flash-lite"
    private const val URL_GENERATE = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
    private const val CONNECT_MS = 5_000
    private const val READ_MS = 12_000

    /** Hỏi các cụm chứa [query]; câu trả lời là JSON cho [PhraseSuggest.parse]. */
    suspend fun phrases(key: String, query: String): GeminiReply = withContext(Dispatchers.IO) {
        val c = URL(URL_GENERATE).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = CONNECT_MS
            c.readTimeout = READ_MS
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.setRequestProperty("x-goog-api-key", key) // để ở header chứ không ở URL, tránh lộ trong log
            c.outputStream.use { it.write(body(query).toString().toByteArray()) }
            val code = c.responseCode
            val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            GeminiReply.of(code, text).also { if (it !is GeminiReply.Ok) Log.w(TAG, "Gemini trả về $code: ${it::class.simpleName}") }
        } catch (e: IOException) {
            Log.w(TAG, "Không gọi được Gemini: ${e::class.simpleName}")
            GeminiReply.Failed
        } finally {
            c.disconnect()
        }
    }

    private fun body(query: String): JSONObject {
        fun content(text: String) = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))
        val string = JSONObject().put("type", "STRING")
        val phrase = JSONObject().put("type", "OBJECT")
            .put("properties", JSONObject().put("phrase", string).put("meaning", string))
            .put("required", JSONArray().put("phrase").put("meaning"))
        return JSONObject()
            .put("systemInstruction", content(PhraseSuggest.INSTRUCTION))
            .put("contents", JSONArray().put(content(PhraseSuggest.prompt(query)).put("role", "user")))
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.3).put("maxOutputTokens", 1024).put("responseMimeType", "application/json")
                    .put("responseSchema", JSONObject().put("type", "ARRAY").put("items", phrase)),
            )
    }
}

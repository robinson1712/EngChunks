package com.example.studyheros.data.remote

import android.util.Log
import com.example.studyheros.domain.ExampleSuggest
import com.example.studyheros.domain.GeminiReply
import com.example.studyheros.domain.Phrase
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
    private const val READ_MS = 30_000

    /** Hỏi các cụm chứa [query]; câu trả lời là JSON cho [PhraseSuggest.parse]. */
    suspend fun phrases(key: String, query: String): GeminiReply =
        generate(key, PhraseSuggest.INSTRUCTION, PhraseSuggest.prompt(query), listOf("phrase", "meaning", "example", "exampleVi").map { it to "STRING" })

    /** Hỏi câu ví dụ cho [words]; câu trả lời là JSON cho [ExampleSuggest.parse]. */
    suspend fun examples(key: String, words: List<Phrase>): GeminiReply =
        generate(key, ExampleSuggest.INSTRUCTION, ExampleSuggest.prompt(words), listOf("n" to "INTEGER", "example" to "STRING", "exampleVi" to "STRING"))

    /** Gọi Gemini, yêu cầu trả về mảng JSON các đối tượng có [fields] (tên và kiểu). */
    private suspend fun generate(key: String, instruction: String, prompt: String, fields: List<Pair<String, String>>): GeminiReply = withContext(Dispatchers.IO) {
        val c = URL(URL_GENERATE).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = CONNECT_MS
            c.readTimeout = READ_MS
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.setRequestProperty("x-goog-api-key", key) // để ở header chứ không ở URL, tránh lộ trong log
            c.outputStream.use { it.write(body(instruction, prompt, fields).toString().toByteArray()) }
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

    private fun body(instruction: String, prompt: String, fields: List<Pair<String, String>>): JSONObject {
        fun content(text: String) = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))
        val properties = JSONObject()
        fields.forEach { (name, type) -> properties.put(name, JSONObject().put("type", type)) }
        val item = JSONObject().put("type", "OBJECT").put("properties", properties).put("required", JSONArray(fields.map { it.first }))
        return JSONObject()
            .put("systemInstruction", content(instruction))
            .put("contents", JSONArray().put(content(prompt).put("role", "user")))
            .put(
                "generationConfig",
                // mảng JSON bị cắt giữa chừng thì không đọc được cả câu trả lời nên chừa rộng
                JSONObject().put("temperature", 0.3).put("maxOutputTokens", 4096).put("responseMimeType", "application/json")
                    .put("responseSchema", JSONObject().put("type", "ARRAY").put("items", item)),
            )
    }
}

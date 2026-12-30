package com.example.studyheros.domain

import org.json.JSONObject

/** Kết quả một lần gọi Gemini bằng một khoá. */
sealed interface GeminiReply {
    data class Ok(val text: String) : GeminiReply
    /** Khoá sai, đã xoá, hết hạn hoặc bị khoá. */
    data object BadKey : GeminiReply
    /** Project của khoá không được Google cho dùng miễn phí. */
    data object NoFreeTier : GeminiReply
    data object NoQuota : GeminiReply
    data object Failed : GeminiReply

    companion object {
        /** Đọc mã HTTP và nội dung máy chủ trả về. */
        fun of(code: Int, body: String): GeminiReply = when {
            code == 200 -> answer(body)?.let(::Ok) ?: Failed
            "free tier is not available" in body.lowercase() -> NoFreeTier
            code == 401 || code == 403 || code == 400 && ("API_KEY_INVALID" in body || "API key" in body) -> BadKey
            code == 429 -> NoQuota
            else -> Failed
        }

        private fun answer(body: String): String? = runCatching {
            val parts = JSONObject(body).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
            (0 until parts.length()).map { parts.getJSONObject(it) }
                .filterNot { it.optBoolean("thought") }.joinToString("") { it.optString("text") }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}

/** Danh sách khoá Gemini người dùng tự dán trong cài đặt; khoá đứng trước được dùng trước. */
object GeminiKeys {
    const val MAX = 10
    private val SEPARATOR = Regex("[\\s,;]+")
    private val SHAPE = Regex("[A-Za-z0-9._-]{20,200}")

    /** Các khoá trong đoạn vừa dán (mỗi dòng một khoá, hoặc cách nhau bằng dấu phẩy); null nếu có đoạn không giống khoá. */
    fun parse(pasted: String): List<String>? =
        pasted.split(SEPARATOR).filter { it.isNotEmpty() }.distinct().takeIf { l -> l.isNotEmpty() && l.all(SHAPE::matches) }

    fun add(keys: List<String>, new: List<String>): List<String> = (keys + new).distinct().take(MAX)

    /** Chỉ để lộ 4 ký tự cuối, giống trang quản lý khoá của Google. */
    fun mask(key: String) = "…" + key.takeLast(4)
}

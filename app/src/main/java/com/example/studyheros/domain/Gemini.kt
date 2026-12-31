package com.example.studyheros.domain

/** Kết quả một lần gọi Gemini qua Firebase AI Logic. */
sealed interface GeminiReply {
    data class Ok(val text: String) : GeminiReply
    /** Hết hạn mức của Google, dùng chung cho cả app. */
    data object NoQuota : GeminiReply
    /** App Check không xác nhận được máy hoặc bản app này. */
    data object NotVerified : GeminiReply
    data object Failed : GeminiReply

    companion object {
        /** Đọc thông điệp lỗi máy chủ trả về (AC-21, AC-22 việc 93); [message] null hoặc lạ thì là [Failed]. */
        fun ofServerError(message: String?): GeminiReply {
            fun has(word: String) = message.orEmpty().contains(word, ignoreCase = true)
            return when {
                has("app check") -> NotVerified // xét trước: lỗi App Check có thể nhắc cả hạn mức của chính App Check
                has("quota") || has("exhausted") -> NoQuota
                else -> Failed
            }
        }
    }
}
